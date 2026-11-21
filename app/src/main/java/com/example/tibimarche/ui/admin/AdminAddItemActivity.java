package com.example.tibimarche.ui.admin;

import com.example.tibimarche.R;

/**
 * S4 placeholder: stand-in for J's Add Item screen (+ icon).
 * TODO(J - S3 "Admin: Add Item"): open J's Add Item activity from the + icon
 * (AdminBottomNavFragment), have it implement BottomNavHost returning
 * R.id.nav_admin_add_item, then delete this class.
 */
public class AdminAddItemActivity extends AdminComingSoonActivity {

    @Override
    protected int titleRes() {
        return R.string.admin_title_add_item;
    }

    @Override
    protected int descriptionRes() {
        return R.string.admin_desc_add_item;
    }

    @Override
    protected int sprintRes() {
        return R.string.sprint_3;
    }

    @Override
    public int getSelectedNavItemId() {
        return R.id.nav_admin_add_item;
    }
}
