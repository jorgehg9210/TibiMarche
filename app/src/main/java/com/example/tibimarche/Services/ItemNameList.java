package com.example.tibimarche.Services;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * The items buyers may request (decided 2026-12-02): a hardcoded list, updated by hand in the code
 * when needed. The website has the same list in Services/Data/ItemNameList.cs: keep the two in step.
 *
 * TODO(B): the names below are PLACEHOLDERS until the real list is provided. Replace them here and
 * in the website's ItemNameList.cs.
 */
public final class ItemNameList {

    public static final List<String> ALL = Collections.unmodifiableList(Arrays.asList(
            "Magic Plate Armor",
            "Golden Legs",
            "Demon Helmet"
    ));

    private ItemNameList() {
    }

    /** The list's own spelling of name, or null when it is not on the list (ignores case and extra spaces). */
    @Nullable
    public static String find(@Nullable String name) {
        String wanted = TextNormaliser.normalise(name);
        for (String listed : ALL) {
            if (TextNormaliser.normalise(listed).equals(wanted)) {
                return listed;
            }
        }
        return null;
    }

    @NonNull
    public static List<String> all() {
        return ALL;
    }
}
