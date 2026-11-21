package com.example.tibimarche.ui.nav;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.tibimarche.R;
import com.example.tibimarche.ui.admin.AdminAddItemActivity;
import com.example.tibimarche.ui.admin.AdminDeliveriesActivity;
import com.google.android.material.badge.BadgeDrawable;
import com.google.android.material.bottomnavigation.BottomNavigationView;

/**
 * S4: admin bottom navigation bar (icons only).
 *   $  Deliveries  -> AdminDeliveriesActivity (admin landing screen)
 *   +  Add item    -> AdminAddItemActivity (stand-in for J's S3 Add Item screen)
 *   ≡  Menu        -> AdminMenuSheet (All items, Requests, Maintenance, Account)
 *
 * Add to any admin screen with:
 *   <androidx.fragment.app.FragmentContainerView
 *       android:name="com.example.tibimarche.ui.nav.AdminBottomNavFragment" ... />
 * and implement {@link BottomNavHost} in the screen to choose the highlighted icon.
 */
public class AdminBottomNavFragment extends Fragment {

    private BottomNavigationView bottomNav;

    public AdminBottomNavFragment() {
        super(R.layout.fragment_admin_bottom_nav);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        bottomNav = view.findViewById(R.id.bottomNav);
        NavHelper.showSelection(bottomNav, requireActivity());

        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_admin_deliveries) {
                NavHelper.open(requireActivity(), AdminDeliveriesActivity.class);
            } else if (id == R.id.nav_admin_add_item) {
                // TODO(J - S3 "Admin: Add Item"): point at J's Add Item activity.
                NavHelper.open(requireActivity(), AdminAddItemActivity.class);
            } else if (id == R.id.nav_admin_menu) {
                new AdminMenuSheet().show(getParentFragmentManager(), AdminMenuSheet.TAG);
            }
            // false: the screen that opens decides what is highlighted.
            return false;
        });
        // Tapping the icon of the screen you are already on does nothing.
        bottomNav.setOnItemReselectedListener(item -> { });
    }

    /**
     * Shows the number of items waiting for delivery on the $ icon; 0 hides it.
     * TODO(S7 "[Android] Admin: orders, sale alerts, mark delivered"): call this
     * from the undelivered-orders listener.
     */
    public void setDeliveriesBadge(int count) {
        if (bottomNav == null) {
            return;
        }
        if (count <= 0) {
            bottomNav.removeBadge(R.id.nav_admin_deliveries);
            return;
        }
        BadgeDrawable badge = bottomNav.getOrCreateBadge(R.id.nav_admin_deliveries);
        badge.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.tm_danger));
        badge.setNumber(count);
        badge.setVisible(true);
    }
}
