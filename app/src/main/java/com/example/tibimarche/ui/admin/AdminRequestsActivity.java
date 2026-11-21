package com.example.tibimarche.ui.admin;

import com.example.tibimarche.R;

/**
 * S4 placeholder: Requests (admin Menu).
 * TODO(B - S5 "[Android] Item requests: buyer form and admin review"): replace with the real screen.
 */
public class AdminRequestsActivity extends AdminComingSoonActivity {

    @Override
    protected int titleRes() {
        return R.string.admin_title_requests;
    }

    @Override
    protected int descriptionRes() {
        return R.string.admin_desc_requests;
    }

    @Override
    protected int sprintRes() {
        return R.string.sprint_5;
    }

    @Override
    public int getSelectedNavItemId() {
        return NO_SELECTION;
    }
}
