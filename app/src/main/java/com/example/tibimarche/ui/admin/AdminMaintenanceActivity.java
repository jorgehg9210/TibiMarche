package com.example.tibimarche.ui.admin;

import com.example.tibimarche.R;

/**
 * S4 placeholder: Maintenance (admin Menu).
 * TODO(J - S8 "Maintenance mode"): replace with the real screen.
 */
public class AdminMaintenanceActivity extends AdminComingSoonActivity {

    @Override
    protected int titleRes() {
        return R.string.admin_title_maintenance;
    }

    @Override
    protected int descriptionRes() {
        return R.string.admin_desc_maintenance;
    }

    @Override
    protected int sprintRes() {
        return R.string.sprint_8;
    }

    @Override
    public int getSelectedNavItemId() {
        return NO_SELECTION;
    }
}
