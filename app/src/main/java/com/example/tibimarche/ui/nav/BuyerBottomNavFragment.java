package com.example.tibimarche.ui.nav;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.tibimarche.BuyerHomeActivity;
import com.example.tibimarche.R;
import com.example.tibimarche.ui.account.BuyerAccountSheet;
import com.example.tibimarche.ui.cart.CartManager;
import com.google.android.material.badge.BadgeDrawable;
import com.google.android.material.bottomnavigation.BottomNavigationView;

/**
 * S4: buyer bottom navigation bar (icons only).
 *   Market  -> BuyerHomeActivity (catalog, J's S4 card)
 *   Cart    -> placeholder until J's S5 cart screen
 *   Account -> BuyerAccountSheet (currency, display mode, password, log out)
 *
 * Add to any buyer screen with:
 *   <androidx.fragment.app.FragmentContainerView
 *       android:name="com.example.tibimarche.ui.nav.BuyerBottomNavFragment" ... />
 * and implement {@link BottomNavHost} in the screen to choose the highlighted icon.
 */
public class BuyerBottomNavFragment extends Fragment {

    private BottomNavigationView bottomNav;

    public BuyerBottomNavFragment() {
        super(R.layout.fragment_buyer_bottom_nav);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        bottomNav = view.findViewById(R.id.bottomNav);
        NavHelper.showSelection(bottomNav, requireActivity());

        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_buyer_market) {
                NavHelper.open(requireActivity(), BuyerHomeActivity.class);
            } else if (id == R.id.nav_buyer_cart) {
                // TODO(J - S5 cart): open the Cart activity once it exists.
                Toast.makeText(requireContext(), R.string.nav_cart_coming_soon,
                        Toast.LENGTH_SHORT).show();
            } else if (id == R.id.nav_buyer_account) {
                new BuyerAccountSheet().show(getParentFragmentManager(), BuyerAccountSheet.TAG);
            }
            // false: the screen that opens decides what is highlighted.
            return false;
        });
        bottomNav.setOnItemReselectedListener(item -> { });
    }

    /** Every time a buyer screen comes back, show the current cart number. */
    @Override
    public void onResume() {
        super.onResume();
        updateCartBadge();
    }

    /**
     * Shows the number of items in the cart (1, 2, 3...) as a badge on the Cart icon.
     * Hidden when the cart is empty. Screens call this after adding an item.
     */
    public void updateCartBadge() {
        if (bottomNav == null) {
            return;
        }
        int count = CartManager.getCount();
        BadgeDrawable badge = bottomNav.getOrCreateBadge(R.id.nav_buyer_cart);
        badge.setNumber(count);
        badge.setVisible(count > 0);
    }
}
