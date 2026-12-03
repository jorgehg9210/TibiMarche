package com.example.tibimarche.Services;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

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

/** Buyer item requests at requests/{pushKey}; shared with the website (same fields). */
public final class RequestRepository {

    public interface RequestsListener {
        void onRequests(@NonNull List<RequestRecord> requests);
        void onError(@NonNull String message);
    }

    public interface ResultCallback {
        void onDone(boolean ok, @NonNull String message);
    }

    private final DatabaseReference root = FirebaseDatabase.getInstance().getReference("requests");

    /**
     * Saves a new OPEN request. The item must be on {@link ItemNameList} and the server on
     * {@link ServerList}; both are checked here, not only by the dropdowns.
     */
    public void add(@NonNull String itemName, @NonNull String serverName, @NonNull String buyerId,
                    @NonNull String notifyEmail, @NonNull ResultCallback callback) {
        String listed = ItemNameList.find(itemName);
        if (listed == null) {
            callback.onDone(false, "That item can't be requested. Choose an item from the list.");
            return;
        }
        if (!ServerList.exists(serverName)) {
            callback.onDone(false, "Choose a server from the list.");
            return;
        }

        Map<String, Object> request = new HashMap<>();
        request.put("itemName", listed);
        request.put("serverName", serverName);
        request.put("buyerId", buyerId);
        request.put("notifyEmail", notifyEmail);
        request.put("createdAt", ServerValue.TIMESTAMP);
        request.put("status", RequestRecord.OPEN);

        root.push().setValue(request)
                .addOnSuccessListener(v -> callback.onDone(true,
                        "Thanks! Your request was sent. We'll email you if the item comes back."))
                .addOnFailureListener(e -> callback.onDone(false,
                        "We couldn't save your request. Please try again in a moment."));
    }

    /** Live list of OPEN requests, newest first. */
    @NonNull
    public ValueEventListener listenOpen(@NonNull RequestsListener listener) {
        ValueEventListener valueListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<RequestRecord> open = new ArrayList<>();
                for (DataSnapshot child : snapshot.getChildren()) {
                    RequestRecord request = RequestRecord.from(child);
                    if (request != null && RequestRecord.OPEN.equals(request.status)) {
                        open.add(request);
                    }
                }
                Collections.sort(open, (a, b) -> Long.compare(b.createdAt, a.createdAt));
                listener.onRequests(open);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                listener.onError("Could not load the requests. Check your connection.");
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

    public void markFulfilled(@NonNull String key, @NonNull ResultCallback callback) {
        setStatus(key, RequestRecord.FULFILLED, "Request marked fulfilled.", callback);
    }

    public void dismiss(@NonNull String key, @NonNull ResultCallback callback) {
        setStatus(key, RequestRecord.CLOSED, "Request dismissed.", callback);
    }

    private void setStatus(@NonNull String key, @NonNull String status, @NonNull String okMessage,
                           @NonNull ResultCallback callback) {
        root.child(key).child("status").setValue(status)
                .addOnSuccessListener(v -> callback.onDone(true, okMessage))
                .addOnFailureListener(e -> callback.onDone(false, "Could not update the request. Check your connection."));
    }
}
