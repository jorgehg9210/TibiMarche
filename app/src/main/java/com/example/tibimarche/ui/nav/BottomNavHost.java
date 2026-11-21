package com.example.tibimarche.ui.nav;

import androidx.annotation.IdRes;

/**
 * S4: implemented by every screen that shows a bottom navigation bar.
 * The bar asks its screen which icon to highlight, because a fragment added
 * from XML (FragmentContainerView) cannot receive arguments.
 */
public interface BottomNavHost {

    /** Use when no icon should be highlighted (e.g. a screen opened from the admin Menu). */
    int NO_SELECTION = 0;

    /** Menu item id of the icon to highlight, or {@link #NO_SELECTION}. */
    @IdRes
    int getSelectedNavItemId();
}
