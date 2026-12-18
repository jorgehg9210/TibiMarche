package com.example.tibimarche;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.tibimarche.Services.AuthService;
import com.example.tibimarche.Services.ServiceLocator;
import com.example.tibimarche.ui.nav.BottomNavHost;
import com.example.tibimarche.ui.request.MyRequestsActivity;
import com.example.tibimarche.ui.request.RequestItemActivity;
import com.google.android.material.appbar.MaterialToolbar;

public class MarketUser extends AppCompatActivity implements BottomNavHost {

    private final AuthService auth = ServiceLocator.auth();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_market_user);

        // Edge-to-edge: keep the new toolbar out of the status bar.
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main), (v, windowInsets) -> {
                    androidx.core.graphics.Insets bars = windowInsets.getInsets(
                            androidx.core.view.WindowInsetsCompat.Type.systemBars());
                    v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
                    return windowInsets;
                });

        // S4: navigation moved from the S3 toolbar menu to the buyer bottom bar
        // (BuyerBottomNavFragment in activity_market_user.xml).

        // 2026-12-02: toolbar button that opens the buyer Request an Item screen.
        MaterialToolbar toolbar = findViewById(R.id.tbMarket);
        toolbar.inflateMenu(R.menu.menu_market);
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_request_item) {
                startActivity(new Intent(this, RequestItemActivity.class));
                return true;
            }
            if (item.getItemId() == R.id.action_my_requests) {
                startActivity(new Intent(this, MyRequestsActivity.class));
                return true;
            }
            return false;
        });

        // Load the buyer's saved currency so the Account sheet shows it right away.
        String uid = auth.getCurrentUid();
        if (uid != null) {
            ServiceLocator.users().preload(uid);
            // A4: start reading exchangeRates/latest now (after login, as the database rules need),
            // so the rates are loaded before the Account sheet opens.
            ServiceLocator.currency();
            // A7: after a confirmed email change, copy the new address to users/{uid}/email.
            auth.reloadUser(() -> ServiceLocator.users().syncEmail(uid, auth.getCurrentEmail()));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Email can change on the Account screen, so refresh the welcome text.
        TextView tvWelcome = findViewById(R.id.tvWelcomeUser);
        String email = auth.getCurrentEmail();
        tvWelcome.setText(email == null ? "Welcome!" : "Welcome, " + email + "!");
    }

    /** S4: the buyer bar highlights Market on this screen. */
    @Override
    public int getSelectedNavItemId() {
        return R.id.nav_buyer_market;
    }
}
