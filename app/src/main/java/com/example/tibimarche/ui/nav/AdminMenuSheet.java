package com.example.tibimarche.ui.nav;

import android.app.Activity;
import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.tibimarche.AccountActivity;
import com.example.tibimarche.BuildConfig;
import com.example.tibimarche.R;
import com.example.tibimarche.ui.admin.AdminGoldRateActivity;
import com.example.tibimarche.ui.admin.AdminItemsActivity;
import com.example.tibimarche.Services.ServiceLocator;
import com.example.tibimarche.ui.admin.AdminMaintenanceActivity;
import com.example.tibimarche.ui.admin.TestItemsCreator;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * S4: admin Menu bottom sheet, opened by the ≡ icon in the admin bar.
 * Buttons: All items, Maintenance, Gold rate (added 2026-12-02), Account,
 * and "Create 50 test items" (TEST DATA, debug builds only).
 * (The item requests are now on the admin Home screen, AdminDeliveriesActivity.)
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
        view.findViewById(R.id.btnMenuMaintenance).setOnClickListener(v -> go(AdminMaintenanceActivity.class));
        view.findViewById(R.id.btnMenuGoldRate).setOnClickListener(v -> go(AdminGoldRateActivity.class));
        view.findViewById(R.id.btnMenuAccount).setOnClickListener(v -> go(AccountActivity.class));

        // TEST DATA: the button only exists in debug builds, never in a release.
        if (BuildConfig.DEBUG) {
            View btnTestItems = view.findViewById(R.id.btnMenuTestItems);
            btnTestItems.setVisibility(View.VISIBLE);
            btnTestItems.setOnClickListener(v -> confirmTestItems());
        }
    }

    /** Asks first, because the items go to the real database (the website sees them too). */
    private void confirmTestItems() {
        Activity activity = requireActivity();
        dismiss();
        new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.test_items_title)
                .setMessage(R.string.test_items_message)
                .setNegativeButton(R.string.test_items_cancel, null)
                .setPositiveButton(R.string.test_items_create, (dialog, which) -> createTestItems(activity))
                .show();
    }

    /** Creates the 50 items as the signed-in admin and shows how it went in a Toast. */
    private static void createTestItems(@NonNull Activity activity) {
        String uid = ServiceLocator.auth().getCurrentUid();
        if (uid == null) {
            Toast.makeText(activity, "Please sign in again.", Toast.LENGTH_LONG).show();
            return;
        }
        // Application context: the Toasts still work if the admin leaves this screen meanwhile.
        Context appContext = activity.getApplicationContext();
        Toast.makeText(appContext, R.string.test_items_working, Toast.LENGTH_SHORT).show();
        new TestItemsCreator(50, uid, (created, message) ->
                Toast.makeText(appContext, message, Toast.LENGTH_LONG).show()).start();
    }

    private void go(@NonNull Class<? extends Activity> screen) {
        NavHelper.open(requireActivity(), screen);
        dismiss();
    }
}
