package com.example.tibimarche.Services;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.firebase.database.DataSnapshot;

/**
 * One buyer request at requests/{pushKey} (W31). Same fields as the website's RequestRecord:
 * requestedItemKey (points to requestedItems/{key}), buyerId, notifyEmail, createdAt (Unix ms UTC),
 * status (OPEN or CLOSED; CLOSED = the buyer cancelled). Whether a request is "fulfilled" is worked out from
 * the items in the store, never stored. lastEmailSent / lastEmailItemId are written only by the web server.
 */
public final class RequestRecord {

    public static final String OPEN = "OPEN";
    /** The buyer cancelled the request. */
    public static final String CLOSED = "CLOSED";

    @NonNull public final String key;
    @NonNull public final String requestedItemKey;
    @Nullable public final String buyerId;
    @Nullable public final String notifyEmail;
    public final long createdAt;
    @NonNull public final String status;

    private RequestRecord(@NonNull String key, @NonNull String requestedItemKey, @Nullable String buyerId,
                          @Nullable String notifyEmail, long createdAt, @NonNull String status) {
        this.key = key;
        this.requestedItemKey = requestedItemKey;
        this.buyerId = buyerId;
        this.notifyEmail = notifyEmail;
        this.createdAt = createdAt;
        this.status = status;
    }

    @Nullable
    static RequestRecord from(@NonNull DataSnapshot snapshot) {
        if (snapshot.getKey() == null || !snapshot.hasChildren()) {
            return null;
        }
        String requestedItemKey = snapshot.child("requestedItemKey").getValue(String.class);
        if (requestedItemKey == null || requestedItemKey.isEmpty()) {
            return null;   // an old request from before W31: ignored
        }
        Object created = snapshot.child("createdAt").getValue();
        String status = snapshot.child("status").getValue(String.class);
        return new RequestRecord(
                snapshot.getKey(),
                requestedItemKey,
                snapshot.child("buyerId").getValue(String.class),
                snapshot.child("notifyEmail").getValue(String.class),
                created instanceof Number ? ((Number) created).longValue() : 0L,
                status == null ? OPEN : status);
    }
}
