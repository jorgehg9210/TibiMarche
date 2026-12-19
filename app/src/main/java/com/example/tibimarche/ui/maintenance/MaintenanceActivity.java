package com.example.tibimarche.ui.maintenance;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.tibimarche.MainActivity;
import com.example.tibimarche.R;
import com.example.tibimarche.Services.MaintenanceMonitor;

/**
 * W22 (Android): "The store is under maintenance for today". A signed-in buyer lands here (MaintenanceUi) from any
 * screen while maintenance is on. When maintenance ends the screen sends them to the start screen (MainActivity), which
 * takes them back to the market. Same idea as the website's /Maintenance page.
 */
public class MaintenanceActivity extends AppCompatActivity implements MaintenanceMonitor.Listener {

    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            refresh();
            main.postDelayed(this, 1000);
        }
    };

    private TextView tvBackAt;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_maintenance);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.maintenanceRoot), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        tvBackAt = findViewById(R.id.tvMaintenanceBackAt);
    }

    @Override
    protected void onStart() {
        super.onStart();
        MaintenanceMonitor.getInstance().addListener(this);
        refresh();
        main.postDelayed(ticker, 1000);
    }

    @Override
    protected void onStop() {
        super.onStop();
        MaintenanceMonitor.getInstance().removeListener(this);
        main.removeCallbacks(ticker);
    }

    @Override
    public void onMaintenanceChanged() {
        refresh();
    }

    private void refresh() {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        MaintenanceMonitor.State state = MaintenanceMonitor.getInstance().state();
        if (state.phase != MaintenanceMonitor.Phase.ACTIVE) {
            // Over: back to the start screen, which opens the market again.
            Intent intent = new Intent(this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
            return;
        }
        tvBackAt.setText(state.endsAt == null
                ? getString(R.string.maintenance_screen_back_soon)
                : getString(R.string.maintenance_screen_back_at, MaintenanceMonitor.montrealTime(state.endsAt)));
    }
}
