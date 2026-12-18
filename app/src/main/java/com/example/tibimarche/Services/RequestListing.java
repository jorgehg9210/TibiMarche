package com.example.tibimarche.Services;

import androidx.annotation.NonNull;

/** One item in the store that matches a request, as shown to a buyer (price in CAD). */
public final class RequestListing {

    @NonNull public final String itemKey;
    @NonNull public final String name;
    @NonNull public final String server;
    public final int level;
    public final double price;

    RequestListing(@NonNull AdminItem item) {
        this.itemKey = item.key;
        this.name = item.name;
        this.server = item.server;
        this.level = item.level;
        this.price = item.price;
    }
}
