package com.example.tibimarche.Services;

import androidx.annotation.NonNull;

/** Admin list row (W31): one requested item (item + server + level) and how many OPEN requests point to it. */
public final class RequestedItemRow {

    @NonNull public final String itemName;
    @NonNull public final String serverName;
    public final int level;
    public final int count;
    public final long latest;

    RequestedItemRow(@NonNull String itemName, @NonNull String serverName, int level, int count, long latest) {
        this.itemName = itemName;
        this.serverName = serverName;
        this.level = level;
        this.count = count;
        this.latest = latest;
    }
}
