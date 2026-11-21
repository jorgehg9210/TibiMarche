package com.example.tibimarche.ui.admin;

import com.example.tibimarche.R;

/**
 * S4 placeholder: Deliveries, the admin landing screen ($ icon).
 * TODO(S7 "[Android] Admin: orders, sale alerts, mark delivered"): replace with the real screen.
 */
public class AdminDeliveriesActivity extends AdminComingSoonActivity {

    @Override
    protected int titleRes() {
        return R.string.admin_title_deliveries;
    }

    @Override
    protected int descriptionRes() {
        return R.string.admin_desc_deliveries;
    }

    @Override
    protected int sprintRes() {
        return R.string.sprint_7;
    }

    @Override
    public int getSelectedNavItemId() {
        return R.id.nav_admin_deliveries;
    }
}
