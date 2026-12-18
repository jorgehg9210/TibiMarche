package com.example.tibimarche.Services;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.tibimarche.models.Status;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ServerValue;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Buyer item requests (W31), shared with the website (same fields and the same key).
 *
 *  - requestedItems/{key}: what buyers are waiting for, one per item name + server + level.
 *  - requests/{pushKey}: one buyer's request; it points to a requestedItems key.
 *
 * Buyers no longer choose a level: new requests are saved with level ANY_LEVEL (0), which matches an item of any
 * level. Older requests that still have a level only match that level. Same rule as the website (RequestMatching).
 *
 * There is no Fulfil step. A request counts as fulfilled while any matching item (same name and server, and level) is in
 * the store and is not Sold or Delivered; the buyer is only offered the Available ones. The web server sends the
 * "your item is listed" email when an item is added (the admin app asks it to, see WebApiClient).
 */
public final class RequestRepository {

    /** Level saved on new requests: "any level" (buyers don't choose a level any more). */
    public static final int ANY_LEVEL = 0;

    public interface ResultCallback {
        void onDone(boolean ok, @NonNull String message);
    }

    /** Result of {@link #add}. */
    public interface AddCallback {
        void onCreated(@NonNull String message);
        /** The item is already in the store, so no request was made. buyable can be empty (in a cart or on hold). */
        void onAlreadyInStore(@NonNull List<RequestListing> buyable);
        void onError(@NonNull String message);
    }

    public interface MineCallback {
        void onLoaded(@NonNull List<MyRequest> requests);
        void onError(@NonNull String message);
    }

    /** Admin list. */
    public interface RowsListener {
        void onRows(@NonNull List<RequestedItemRow> rows);
        void onError(@NonNull String message);
    }

    private static final String NETWORK_ERROR = "Could not reach the database. Check your connection.";

    private final DatabaseReference requests = FirebaseDatabase.getInstance().getReference("requests");
    private final DatabaseReference requestedItems = FirebaseDatabase.getInstance().getReference("requestedItems");
    private final DatabaseReference items = FirebaseDatabase.getInstance().getReference("items");

    /**
     * Key of a requestedItems record: name and server are each lower-cased, have their spaces collapsed and every
     * character that is not a-z or 0-9 becomes "_"; the parts are joined with "__".
     * "Magic Plate Armor", "Antica", 100 -> "magic_plate_armor__antica__100". Same as the website's BuildKey.
     */
    @NonNull
    public static String buildKey(@NonNull String itemName, @NonNull String serverName, int level) {
        return keyPart(itemName) + "__" + keyPart(serverName) + "__" + level;
    }

    @NonNull
    private static String keyPart(@Nullable String text) {
        return TextNormaliser.normalise(text).replaceAll("[^a-z0-9]", "_");
    }

    /** Same name and server, and the same level (a request with ANY_LEVEL matches every level). */
    private static boolean matches(@NonNull AdminItem item, @NonNull String itemName, @NonNull String serverName, int level) {
        return (level == ANY_LEVEL || item.level == level)
                && TextNormaliser.normalise(item.name).equals(TextNormaliser.normalise(itemName))
                && TextNormaliser.normalise(item.server).equals(TextNormaliser.normalise(serverName));
    }

    /** In the store = anything except Sold and Delivered. */
    private static boolean inStore(@NonNull AdminItem item) {
        return item.status != null && item.status != Status.Sold && item.status != Status.Delivered;
    }

    private static boolean buyable(@NonNull AdminItem item) {
        return item.status == Status.Available;
    }

    // ===================== Buyer: make a request =====================

    /**
     * Makes a request. If a matching item is already in the store nothing is saved and
     * {@link AddCallback#onAlreadyInStore} gets the items to show. One OPEN request per buyer for each
     * item + server. The item must be on {@link ItemNameList} and the server on {@link ServerList}.
     * The request is for the item at any level (ANY_LEVEL).
     */
    public void add(@NonNull String itemName, @NonNull String serverName, @NonNull String buyerId,
                    @NonNull String notifyEmail, @NonNull AddCallback callback) {
        String listed = ItemNameList.find(itemName);
        if (listed == null) {
            callback.onError("That item can't be requested. Choose an item from the list.");
            return;
        }
        if (!ServerList.exists(serverName)) {
            callback.onError("Choose a server from the list.");
            return;
        }
        int level = ANY_LEVEL;

        String key = buildKey(listed, serverName, level);
        items.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                boolean any = false;
                List<RequestListing> buyableNow = new ArrayList<>();
                for (DataSnapshot child : snapshot.getChildren()) {
                    AdminItem item = AdminItem.from(child);
                    if (item != null && matches(item, listed, serverName, level) && inStore(item)) {
                        any = true;
                        if (buyable(item)) {
                            buyableNow.add(new RequestListing(item));
                        }
                    }
                }
                if (any) {
                    callback.onAlreadyInStore(buyableNow);
                } else {
                    checkNotDuplicate(key, listed, serverName, level, buyerId, notifyEmail, callback);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onError(NETWORK_ERROR);
            }
        });
    }

    private void checkNotDuplicate(@NonNull String key, @NonNull String itemName, @NonNull String serverName, int level,
                                   @NonNull String buyerId, @NonNull String notifyEmail, @NonNull AddCallback callback) {
        // Rules only let a buyer read requests through a query on their own buyerId.
        requests.orderByChild("buyerId").equalTo(buyerId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                for (DataSnapshot child : snapshot.getChildren()) {
                    RequestRecord record = RequestRecord.from(child);
                    if (record != null && RequestRecord.OPEN.equals(record.status) && key.equals(record.requestedItemKey)) {
                        callback.onError("You already have an open request for this item and server.");
                        return;
                    }
                }
                ensureRequestedItem(key, itemName, serverName, level, buyerId, notifyEmail, callback);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onError(NETWORK_ERROR);
            }
        });
    }

    private void ensureRequestedItem(@NonNull String key, @NonNull String itemName, @NonNull String serverName, int level,
                                     @NonNull String buyerId, @NonNull String notifyEmail, @NonNull AddCallback callback) {
        requestedItems.child(key).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    push(key, buyerId, notifyEmail, callback);
                    return;
                }
                Map<String, Object> wanted = new HashMap<>();
                wanted.put("itemName", itemName);
                wanted.put("serverName", serverName);
                wanted.put("level", level);
                requestedItems.child(key).setValue(wanted)
                        .addOnSuccessListener(v -> push(key, buyerId, notifyEmail, callback))
                        .addOnFailureListener(e -> callback.onError("We couldn't save your request. Please try again in a moment."));
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onError(NETWORK_ERROR);
            }
        });
    }

    private void push(@NonNull String key, @NonNull String buyerId, @NonNull String notifyEmail,
                      @NonNull AddCallback callback) {
        Map<String, Object> request = new HashMap<>();
        request.put("requestedItemKey", key);
        request.put("buyerId", buyerId);
        request.put("notifyEmail", notifyEmail);
        request.put("createdAt", ServerValue.TIMESTAMP);
        request.put("status", RequestRecord.OPEN);
        requests.push().setValue(request)
                .addOnSuccessListener(v -> callback.onCreated(
                        "Thanks! Your request was sent. We'll email you when a matching item is listed."))
                .addOnFailureListener(e -> callback.onError("We couldn't save your request. Please try again in a moment."));
    }

    // ===================== Buyer: my requests =====================

    /** Loads the buyer's OPEN requests with what the store has for each (one-time read). */
    public void loadMine(@NonNull String buyerId, @NonNull MineCallback callback) {
        requests.orderByChild("buyerId").equalTo(buyerId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot requestSnapshot) {
                List<RequestRecord> mine = new ArrayList<>();
                for (DataSnapshot child : requestSnapshot.getChildren()) {
                    RequestRecord record = RequestRecord.from(child);
                    if (record != null && RequestRecord.OPEN.equals(record.status)) {
                        mine.add(record);
                    }
                }
                Collections.sort(mine, (a, b) -> Long.compare(b.createdAt, a.createdAt));
                if (mine.isEmpty()) {
                    callback.onLoaded(new ArrayList<>());
                    return;
                }
                loadStore(mine, callback);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onError(NETWORK_ERROR);
            }
        });
    }

    private void loadStore(@NonNull List<RequestRecord> mine, @NonNull MineCallback callback) {
        requestedItems.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot wantedSnapshot) {
                items.addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot itemSnapshot) {
                        List<AdminItem> store = new ArrayList<>();
                        for (DataSnapshot child : itemSnapshot.getChildren()) {
                            AdminItem item = AdminItem.from(child);
                            if (item != null) {
                                store.add(item);
                            }
                        }
                        List<MyRequest> result = new ArrayList<>();
                        for (RequestRecord record : mine) {
                            DataSnapshot wanted = wantedSnapshot.child(record.requestedItemKey);
                            String name = wanted.child("itemName").getValue(String.class);
                            String server = wanted.child("serverName").getValue(String.class);
                            Long level = wanted.child("level").getValue(Long.class);
                            if (name == null || server == null || level == null) {
                                continue;
                            }
                            boolean fulfilled = false;
                            List<RequestListing> available = new ArrayList<>();
                            for (AdminItem item : store) {
                                if (matches(item, name, server, level.intValue()) && inStore(item)) {
                                    fulfilled = true;
                                    if (buyable(item)) {
                                        available.add(new RequestListing(item));
                                    }
                                }
                            }
                            result.add(new MyRequest(record.key, name, server, level.intValue(), record.createdAt,
                                    fulfilled, available));
                        }
                        callback.onLoaded(result);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        callback.onError(NETWORK_ERROR);
                    }
                });
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onError(NETWORK_ERROR);
            }
        });
    }

    /** The buyer cancels their own request: status becomes CLOSED (the rules allow nothing else). */
    public void cancel(@NonNull String requestKey, @NonNull ResultCallback callback) {
        requests.child(requestKey).child("status").setValue(RequestRecord.CLOSED)
                .addOnSuccessListener(v -> callback.onDone(true, "Request cancelled."))
                .addOnFailureListener(e -> callback.onDone(false, "Could not cancel the request. Check your connection."));
    }

    // ===================== Admin: list of requested items =====================

    /** Live list: one row per requested item with the number of OPEN requests, most requested first. */
    @NonNull
    public ValueEventListener listenRows(@NonNull RowsListener listener) {
        ValueEventListener valueListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Map<String, Integer> counts = new HashMap<>();
                Map<String, Long> latest = new HashMap<>();
                for (DataSnapshot child : snapshot.getChildren()) {
                    RequestRecord record = RequestRecord.from(child);
                    if (record == null || !RequestRecord.OPEN.equals(record.status)) {
                        continue;
                    }
                    Integer count = counts.get(record.requestedItemKey);
                    counts.put(record.requestedItemKey, count == null ? 1 : count + 1);
                    Long last = latest.get(record.requestedItemKey);
                    latest.put(record.requestedItemKey, last == null ? record.createdAt : Math.max(last, record.createdAt));
                }
                if (counts.isEmpty()) {
                    listener.onRows(new ArrayList<>());
                    return;
                }
                requestedItems.addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot wantedSnapshot) {
                        List<RequestedItemRow> rows = new ArrayList<>();
                        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
                            DataSnapshot wanted = wantedSnapshot.child(entry.getKey());
                            String name = wanted.child("itemName").getValue(String.class);
                            String server = wanted.child("serverName").getValue(String.class);
                            Long level = wanted.child("level").getValue(Long.class);
                            if (name == null || server == null || level == null) {
                                continue;
                            }
                            Long last = latest.get(entry.getKey());
                            rows.add(new RequestedItemRow(name, server, level.intValue(), entry.getValue(),
                                    last == null ? 0L : last));
                        }
                        Collections.sort(rows, (a, b) -> a.count != b.count
                                ? Integer.compare(b.count, a.count)
                                : a.itemName.compareToIgnoreCase(b.itemName));
                        listener.onRows(rows);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        // Show Firebase's reason (e.g. "Permission denied") so the problem can be found.
                        listener.onError("Could not load the requested items: " + error.getMessage());
                    }
                });
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                // Show Firebase's reason (e.g. "Permission denied") so the problem can be found.
                listener.onError("Could not load the requests: " + error.getMessage());
            }
        };
        requests.addValueEventListener(valueListener);
        return valueListener;
    }

    public void stopListening(@Nullable ValueEventListener listener) {
        if (listener != null) {
            requests.removeEventListener(listener);
        }
    }
}
