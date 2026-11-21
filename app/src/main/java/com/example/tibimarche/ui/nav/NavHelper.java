package com.example.tibimarche.ui.nav;

import android.app.Activity;
import android.content.Intent;
import android.view.Menu;
import android.view.MenuItem;

import androidx.annotation.NonNull;

import com.google.android.material.bottomnavigation.BottomNavigationView;

/** S4: shared behaviour for the admin and buyer bottom navigation bars. */
final class NavHelper {

    private NavHelper() {
    }

    /** Highlights the icon the host screen asks for, or none. */
    static void showSelection(@NonNull BottomNavigationView nav, @NonNull Activity host) {
        int selected = host instanceof BottomNavHost
                ? ((BottomNavHost) host).getSelectedNavItemId()
                : BottomNavHost.NO_SELECTION;

        Menu menu = nav.getMenu();
        MenuItem item = selected == BottomNavHost.NO_SELECTION ? null : menu.findItem(selected);
        if (item != null) {
            item.setChecked(true);
            return;
        }
        // BottomNavigationView always checks one item; this trick clears them all.
        menu.setGroupCheckable(0, true, false);
        for (int i = 0; i < menu.size(); i++) {
            menu.getItem(i).setChecked(false);
        }
        menu.setGroupCheckable(0, true, true);
    }

    /**
     * Opens a top-level screen without animation. REORDER_TO_FRONT reuses the
     * screen if it is already open, so tapping between icons does not pile up
     * copies on the back stack.
     */
    static void open(@NonNull Activity from, @NonNull Class<? extends Activity> screen) {
        if (from.getClass() == screen) {
            return;
        }
        Intent intent = new Intent(from, screen);
        intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        from.startActivity(intent);
        from.overridePendingTransition(0, 0);
    }
}
