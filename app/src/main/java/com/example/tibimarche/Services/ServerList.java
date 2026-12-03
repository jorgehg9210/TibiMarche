package com.example.tibimarche.Services;

import androidx.annotation.Nullable;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Server (world) names for dropdowns.
 * TODO(J - Foundation card): replace with J's fixed Server enum. These are the same PLACEHOLDERS as the
 * website's Services/Data/ServerList.cs, so a request saved on either app matches the other.
 */
public final class ServerList {

    public static final List<String> ALL = Collections.unmodifiableList(Arrays.asList(
            "Antica",
            "Secura",
            "Bona"
    ));

    private ServerList() {
    }

    public static boolean exists(@Nullable String name) {
        return name != null && ALL.contains(name);
    }
}
