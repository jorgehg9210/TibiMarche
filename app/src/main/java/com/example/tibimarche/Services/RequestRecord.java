package com.example.tibimarche.Services;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.firebase.database.DataSnapshot;

/**
 * One buyer request at requests/{pushKey}. Same fields as the website's RequestRecord:
 * itemName, serverName, buyerId, notifyEmail, createdAt (Unix ms UTC), status (OPEN, CLOSED, FULFILLED).
 */
public final class RequestRecord {

    public static final String OPEN = "OPEN";
    public static final String FULFILLED = "FULFILLED";
    /** "Dismiss" on Android sets CLOSED (decided 2026-12-02). */
    public static final String CLOSED = "CLOSED";

    @NonNull public final String key;
    @NonNull public final String itemName;
    @NonNull public final String serverName;
    @Nullable public final String buyerId;
    @Nullable public final String notifyEmail;
    public final long createdAt;
    @NonNull public final String status;

    private RequestRecord(@NonNull String key, @NonNull String itemName, @NonNull String serverName,
                          @Nullable String buyerId, @Nullable String notifyEmail, long createdAt,
                          @NonNull String status) {
        this.key = key;
        this.itemName = itemName;
        this.serverName = serverName;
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
        Object created = snapshot.child("createdAt").getValue();
        String status = snapshot.child("status").getValue(String.class);
        return new RequestRecord(
                snapshot.getKey(),
                orEmpty(snapshot.child("itemName").getValue(String.class)),
                orEmpty(snapshot.child("serverName").getValue(String.class)),
                snapshot.child("buyerId").getValue(String.class),
                snapshot.child("notifyEmail").getValue(String.class),
                created instanceof Number ? ((Number) created).longValue() : 0L,
                status == null ? OPEN : status);
    }

    @NonNull
    private static String orEmpty(@Nullable String value) {
        return value == null ? "" : value;
    }
}
