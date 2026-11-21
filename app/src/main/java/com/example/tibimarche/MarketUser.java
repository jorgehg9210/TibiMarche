package com.example.tibimarche;

import android.os.Bundle;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.tibimarche.Services.AuthService;
import com.example.tibimarche.Services.ServiceLocator;
import com.example.tibimarche.ui.nav.BottomNavHost;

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
