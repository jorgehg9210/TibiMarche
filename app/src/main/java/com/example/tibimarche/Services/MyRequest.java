package com.example.tibimarche.Services;

import androidx.annotation.NonNull;

import java.util.List;

/** A buyer's own OPEN request with what the store has for it right now (W31). */
public final class MyRequest {

    @NonNull public final String key;
    @NonNull public final String itemName;
    @NonNull public final String serverName;
    public final int level;
    public final long createdAt;
    /** True while any matching item is not Sold or Delivered. */
    public final boolean fulfilled;
    /** The matching items that can be bought right now (Available only). */
    @NonNull public final List<RequestListing> available;

    MyRequest(@NonNull String key, @NonNull String itemName, @NonNull String serverName, int level,
              long createdAt, boolean fulfilled, @NonNull List<RequestListing> available) {
        this.key = key;
        this.itemName = itemName;
        this.serverName = serverName;
        this.level = level;
        this.createdAt = createdAt;
        this.fulfilled = fulfilled;
        this.available = available;
    }
}
