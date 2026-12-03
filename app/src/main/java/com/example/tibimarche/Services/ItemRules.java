package com.example.tibimarche.Services;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.tibimarche.models.Status;

/**
 * Admin item rules, the same as the website (AdminController):
 *  - In Cart, Sold and Delivered items cannot be edited, re-priced, held or deleted.
 *  - Hold only from Available; Release only from On Hold.
 *  - Editable fields (decided 2026-12-02): Level and Price. Gold paid is read-only.
 */
public final class ItemRules {

    private ItemRules() {
    }

    public static boolean isLocked(@Nullable Status status) {
        return status == Status.In_Cart || status == Status.Sold || status == Status.Delivered;
    }

    /** Message for a locked item, or "" when it is not locked. */
    @NonNull
    public static String lockReason(@Nullable Status status) {
        if (status == Status.In_Cart) {
            return "This item is in a buyer's cart, so it cannot be changed or deleted right now.";
        }
        if (status == Status.Sold) {
            return "This item is sold and waiting for delivery, so it cannot be changed or deleted.";
        }
        if (status == Status.Delivered) {
            return "This item has been delivered, so it cannot be changed or deleted.";
        }
        return "";
    }

    @Nullable
    public static Status parseStatus(@Nullable String raw) {
        if (raw == null) {
            return null;
        }
        for (Status status : Status.values()) {
            if (status.name().equalsIgnoreCase(raw.trim())) {
                return status;
            }
        }
        return null;
    }
}
