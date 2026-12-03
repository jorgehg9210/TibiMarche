package com.example.tibimarche.ui.nav;

import android.app.Activity;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.tibimarche.AccountActivity;
import com.example.tibimarche.R;
import com.example.tibimarche.ui.admin.AdminGoldRateActivity;
import com.example.tibimarche.ui.admin.AdminItemsActivity;
import com.example.tibimarche.ui.admin.AdminMaintenanceActivity;
import com.example.tibimarche.ui.admin.AdminRequestsActivity;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

/**
 * S4: admin Menu bottom sheet, opened by the ≡ icon in the admin bar.
 * Buttons: All items, Requests, Maintenance, Gold rate (added 2026-12-02), Account.
 * Account opens AccountActivity for now (see TBD "Android admin Account").
 */
public class AdminMenuSheet extends BottomSheetDialogFragment {

    public static final String TAG = "AdminMenuSheet";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.sheet_admin_menu, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        view.findViewById(R.id.btnMenuItems).setOnClickListener(v -> go(AdminItemsActivity.class));
        view.findViewById(R.id.btnMenuRequests).setOnClickListener(v -> go(AdminRequestsActivity.class));
        view.findViewById(R.id.btnMenuMaintenance).setOnClickListener(v -> go(AdminMaintenanceActivity.class));
        view.findViewById(R.id.btnMenuGoldRate).setOnClickListener(v -> go(AdminGoldRateActivity.class));
        view.findViewById(R.id.btnMenuAccount).setOnClickListener(v -> go(AccountActivity.class));
    }

    private void go(@NonNull Class<? extends Activity> screen) {
        NavHelper.open(requireActivity(), screen);
        dismiss();
    }
}
