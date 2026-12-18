package com.example.tibimarche.Services;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.tibimarche.models.Status;
import com.example.tibimarche.models.Vocation;
import com.google.firebase.database.DataSnapshot;

import java.util.ArrayList;
import java.util.List;

/**
 * One Item as stored at items/{id}, read for the admin screens. Same field names as the website
 * (camelCase JSON): id, name, img, price (CAD), server, description, level, goldPaid, status.
 * Status is stored by enum name ("Available", "In_Cart", "On_Hold", ...), same as the website.
 * Read-only snapshot: every change goes through {@link ItemRepository}.
 */
public final class AdminItem {

    @NonNull public final String key;
    @NonNull public final String name;
    @NonNull public final String img;
    @NonNull public final String server;
    public final double price;
    public final int level;
    public final long goldPaid;
    /** Null when the stored value is not a known Status. */
    @Nullable public final Status status;
    @NonNull public final String statusText;
    /**
     * Uid of the buyer whose order reserved this item (status In_Cart, waiting for payment),
     * or empty when nobody reserved it. Written by the website's checkout.
     */
    @NonNull public final String reservedBy;
    /** Who can use the item (used by the Market filter). [ANY] when the item is for every vocation. */
    @NonNull public final List<Vocation> vocations;

    private AdminItem(@NonNull String key, @NonNull String name, @NonNull String img, @NonNull String server,
                      double price, int level, long goldPaid, @Nullable Status status, @NonNull String statusText,
                      @NonNull String reservedBy, @NonNull List<Vocation> vocations) {
        this.key = key;
        this.name = name;
        this.img = img;
        this.server = server;
        this.price = price;
        this.level = level;
        this.goldPaid = goldPaid;
        this.status = status;
        this.statusText = statusText;
        this.reservedBy = reservedBy;
        this.vocations = vocations;
    }

    @Nullable
    static AdminItem from(@NonNull DataSnapshot snapshot) {
        if (snapshot.getKey() == null || !snapshot.hasChildren()) {
            return null;
        }
        String rawStatus = text(snapshot.child("status"));
        Status status = ItemRules.parseStatus(rawStatus);
        return new AdminItem(
                snapshot.getKey(),
                text(snapshot.child("name")),
                text(snapshot.child("img")),
                text(snapshot.child("server")),
                number(snapshot.child("price")).doubleValue(),
                number(snapshot.child("level")).intValue(),
                number(snapshot.child("goldPaid")).longValue(),
                status,
                status == null ? rawStatus : status.toString(),
                text(snapshot.child("reservedBy")),
                readVocations(snapshot));
    }

    /**
     * Reads the "vocations" list (["KNIGHT", "PALADIN"]). Older items only have the single "vocation" field.
     * If nothing is stored, the item is for everyone: [ANY].
     */
    @NonNull
    private static List<Vocation> readVocations(@NonNull DataSnapshot snapshot) {
        List<Vocation> vocations = new ArrayList<>();
        for (DataSnapshot child : snapshot.child("vocations").getChildren()) {
            Vocation vocation = parseVocation(text(child));
            if (vocation != null && !vocations.contains(vocation)) {
                vocations.add(vocation);
            }
        }
        if (vocations.isEmpty()) {
            Vocation single = parseVocation(text(snapshot.child("vocation")));
            vocations.add(single == null ? Vocation.ANY : single);
        }
        return vocations;
    }

    /** "KNIGHT" or "Knight" -> Vocation.KNIGHT; null when it is not a known vocation. */
    @Nullable
    private static Vocation parseVocation(@NonNull String raw) {
        for (Vocation vocation : Vocation.values()) {
            if (vocation.name().equalsIgnoreCase(raw.trim()) || vocation.toString().equalsIgnoreCase(raw.trim())) {
                return vocation;
            }
        }
        return null;
    }

    @NonNull
    private static String text(@NonNull DataSnapshot child) {
        Object value = child.getValue();
        return value == null ? "" : value.toString();
    }

    @NonNull
    private static Number number(@NonNull DataSnapshot child) {
        Object value = child.getValue();
        return value instanceof Number ? (Number) value : 0;
    }
}
