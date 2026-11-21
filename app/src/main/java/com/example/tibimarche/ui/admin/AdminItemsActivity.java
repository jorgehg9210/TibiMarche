package com.example.tibimarche.ui.admin;

import com.example.tibimarche.R;

/**
 * S4 placeholder: All items (admin Menu).
 * TODO(B - S4 "[Android] Admin: item list, edit, delete and price change"): replace with the real screen.
 */
public class AdminItemsActivity extends AdminComingSoonActivity {

    @Override
    protected int titleRes() {
        return R.string.admin_title_items;
    }

    @Override
    protected int descriptionRes() {
        return R.string.admin_desc_items;
    }

    @Override
    protected int sprintRes() {
        return R.string.sprint_4;
    }

    @Override
    public int getSelectedNavItemId() {
        return NO_SELECTION;
    }
}
