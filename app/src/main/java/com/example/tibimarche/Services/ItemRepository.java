package com.example.tibimarche.Services;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.tibimarche.models.Status;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.MutableData;
import com.google.firebase.database.Transaction;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Admin reads and changes of items/{id} in the Realtime Database.
 *
 * Every change is a transaction: Firebase hands us the item as it is right now, we check its status
 * and change it; if someone else changed it at the same moment, Firebase runs the check again.
 * This is the Android version of the website's ETag check, and stops an item from being edited or
 * deleted in the instant a buyer puts it in a cart.
 * TODO(J): J's Catalog/Cart code must also change status in a transaction for this to work both ways.
 */
public final class ItemRepository {

    public interface ItemsListener {
        void onItems(@NonNull List<AdminItem> items);
        void onError(@NonNull String message);
    }

    public interface ItemListener {
        void onItem(@Nullable AdminItem item);
        void onError(@NonNull String message);
    }

    /** Runs inside the transaction on the item as it is now. Return an error message, or null after changing it. */
    public interface Change {
        @Nullable String apply(@NonNull MutableData item, @Nullable Status current);
    }

    public interface ResultCallback {
        void onDone(boolean ok, @NonNull String message);
    }

    private static final String NETWORK_ERROR = "Could not reach the database. Nothing was changed.";

    private final DatabaseReference root = FirebaseDatabase.getInstance().getReference("items");

    /** Live list of every item. Call {@link #stopListening} in onStop/onDestroy. */
    @NonNull
    public ValueEventListener listenAll(@NonNull ItemsListener listener) {
        ValueEventListener valueListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<AdminItem> items = new ArrayList<>();
                for (DataSnapshot child : snapshot.getChildren()) {
                    AdminItem item = AdminItem.from(child);
                    if (item != null) {
                        items.add(item);
                    }
                }
                listener.onItems(items);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                listener.onError("Could not load the items. Check your connection.");
            }
        };
        root.addValueEventListener(valueListener);
        return valueListener;
    }

    public void stopListening(@Nullable ValueEventListener listener) {
        if (listener != null) {
            root.removeEventListener(listener);
        }
    }

    public void getOnce(@NonNull String key, @NonNull ItemListener listener) {
        root.child(key).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                listener.onItem(AdminItem.from(snapshot));
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                listener.onError("Could not load the item. Check your connection.");
            }
        });
    }

    /** Changes one item in a transaction (see the class comment). */
    public void update(@NonNull String key, @NonNull Change change, @NonNull String okMessage,
                       @NonNull ResultCallback callback) {
        run(key, change, okMessage, callback);
    }

    /** Deletes one item if it is not locked. */
    public void delete(@NonNull String key, @NonNull ResultCallback callback) {
        run(key, (item, current) -> {
            if (ItemRules.isLocked(current)) {
                return ItemRules.lockReason(current);
            }
            item.setValue(null);
            return null;
        }, "Item deleted.", callback);
    }

    /** Price in CAD, rounded to cents. */
    public void setPrice(@NonNull String key, double price, @NonNull ResultCallback callback) {
        double rounded = Math.round(price * 100.0) / 100.0;
        update(key, (item, current) -> {
            if (ItemRules.isLocked(current)) {
                return ItemRules.lockReason(current);
            }
            item.child("price").setValue(rounded);
            return null;
        }, "Price updated.", callback);
    }

    /** Edit form: Level and Price only (gold paid is read-only, decided 2026-12-02). */
    public void saveEdit(@NonNull String key, int level, double price, @NonNull ResultCallback callback) {
        double rounded = Math.round(price * 100.0) / 100.0;
        update(key, (item, current) -> {
            if (ItemRules.isLocked(current)) {
                return ItemRules.lockReason(current);
            }
            item.child("level").setValue(level);
            item.child("price").setValue(rounded);
            return null;
        }, "Item saved.", callback);
    }

    /** Available -> On Hold. Never from In Cart. */
    public void hold(@NonNull String key, @NonNull ResultCallback callback) {
        update(key, (item, current) -> {
            if (current != Status.Available) {
                return current == Status.In_Cart
                        ? "That item is in a cart right now, so it cannot be put on hold."
                        : "Only an Available item can be put on hold (this one is " + current + ").";
            }
            item.child("status").setValue(Status.On_Hold.name());
            return null;
        }, "Item put on hold.", callback);
    }

    /**
     * On Hold -> Available.
     * TODO(J - S8 "Maintenance mode"): if daily maintenance is active, release to Maintenance instead.
     */
    public void release(@NonNull String key, @NonNull ResultCallback callback) {
        update(key, (item, current) -> {
            if (current != Status.On_Hold) {
                return "Only an item on hold can be released (this one is " + current + ").";
            }
            item.child("status").setValue(Status.Available.name());
            return null;
        }, "Item released.", callback);
    }

    private void run(@NonNull String key, @NonNull Change change, @NonNull String okMessage,
                     @NonNull ResultCallback callback) {
        AtomicReference<String> refusal = new AtomicReference<>();
        AtomicBoolean missing = new AtomicBoolean(false);

        root.child(key).runTransaction(new Transaction.Handler() {
            @NonNull
            @Override
            public Transaction.Result doTransaction(@NonNull MutableData item) {
                refusal.set(null);
                // On the first try Firebase may pass null because nothing is cached yet. Saying "success"
                // without changing anything makes it fetch the real item and run this again.
                if (item.getValue() == null) {
                    missing.set(true);
                    return Transaction.success(item);
                }
                missing.set(false);
                Status current = ItemRules.parseStatus(item.child("status").getValue(String.class));
                String error = change.apply(item, current);
                if (error != null) {
                    refusal.set(error);
                    return Transaction.abort();
                }
                return Transaction.success(item);
            }

            @Override
            public void onComplete(@Nullable DatabaseError error, boolean committed,
                                   @Nullable DataSnapshot snapshot) {
                if (error != null) {
                    callback.onDone(false, NETWORK_ERROR);
                } else if (!committed) {
                    String reason = refusal.get();
                    callback.onDone(false, reason != null ? reason : "Nothing was changed.");
                } else if (missing.get()) {
                    callback.onDone(false, "That item no longer exists.");
                } else {
                    callback.onDone(true, okMessage);
                }
            }
        });
    }
}
