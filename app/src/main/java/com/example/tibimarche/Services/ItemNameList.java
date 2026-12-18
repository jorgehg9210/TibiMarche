package com.example.tibimarche.Services;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.tibimarche.data.ItemCatalog;
import com.example.tibimarche.models.Item;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The item names buyers may request and admins may add: the names of every item in the catalog
 * (assets/items.json, read by {@link ItemCatalog}), in alphabetical order.
 * The website has its own list in Services/Data/ItemNameList.cs: keep the two in step.
 */
public final class ItemNameList {

    /** Built from the catalog the first time it is needed, then reused. */
    private static List<String> names;

    private ItemNameList() {
    }

    /** The list's own spelling of name, or null when it is not on the list (ignores case and extra spaces). */
    @Nullable
    public static String find(@Nullable String name) {
        String wanted = TextNormaliser.normalise(name);
        for (String listed : all()) {
            if (TextNormaliser.normalise(listed).equals(wanted)) {
                return listed;
            }
        }
        return null;
    }

    /** Every catalog item name, sorted. */
    @NonNull
    public static List<String> all() {
        if (names == null) {
            List<String> list = new ArrayList<>();
            for (Item item : ItemCatalog.getAll()) {   // already sorted by name
                list.add(item.getName());
            }
            names = Collections.unmodifiableList(list);
        }
        return names;
    }
}
