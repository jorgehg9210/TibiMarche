package com.example.tibimarche.ui.admin;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.tibimarche.R;
import com.example.tibimarche.Services.MaintenanceMonitor;
import com.example.tibimarche.Services.WebApiClient;
import com.example.tibimarche.ui.nav.BottomNavHost;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import org.json.JSONObject;

/**
 * Admin Maintenance (W22): the status of the maintenance and the buttons to start an emergency maintenance or stop the
 * one that is planned or running. Same as the website's /Admin/Maintenance.
 *
 * The daily maintenance (3:55 to 4:55 AM Montreal time) runs by itself on the website. This screen never writes
 * maintenance/current: Start and Stop call the website (WebApiClient), which moves the items and cancels the unpaid
 * orders, and the screen sees the change through MaintenanceMonitor. Both buttons ask "are you sure" first.
 */
public class AdminMaintenanceActivity extends AppCompatActivity implements BottomNavHost, MaintenanceMonitor.Listener {

    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            render();
            main.postDelayed(this, 1000);
        }
    };

    private TextView tvStatus;
    private TextView tvActionTitle;
    private TextView tvActionText;
    private MaterialButton btnAction;
    private boolean busy = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AdminGate.check(this)) {
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_admin_maintenance);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.adminRoot), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        tvStatus = findViewById(R.id.tvMaintenanceStatus);
        tvActionTitle = findViewById(R.id.tvMaintenanceActionTitle);
        tvActionText = findViewById(R.id.tvMaintenanceActionText);
        btnAction = findViewById(R.id.btnMaintenanceAction);
        btnAction.setOnClickListener(v -> askAndRun());
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (tvStatus == null) {
            return;
        }
        MaintenanceMonitor.getInstance().addListener(this);
        render();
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
        render();
    }

    /** Shows the status text and the right button for the current phase. */
    private void render() {
        if (tvStatus == null || isFinishing() || isDestroyed()) {
            return;
        }
        MaintenanceMonitor.State state = MaintenanceMonitor.getInstance().state();
        String kind = getString(state.manual ? R.string.maintenance_kind_manual : R.string.maintenance_kind_daily);

        switch (state.phase) {
            case NONE:
                tvStatus.setText(R.string.maintenance_admin_none);
                tvActionTitle.setText(R.string.maintenance_admin_start_title);
                tvActionText.setText(R.string.maintenance_admin_start_text);
                btnAction.setText(R.string.maintenance_admin_start_button);
                break;
            case WARNING:
                tvStatus.setText(getString(R.string.maintenance_admin_warning, kind,
                        MaintenanceMonitor.montrealTime(state.startsAt)));
                showStop();
                break;
            default:
                String ends = state.endsAt == null
                        ? getString(R.string.maintenance_admin_stays_on)
                        : getString(R.string.maintenance_admin_ends_at, MaintenanceMonitor.montrealTime(state.endsAt));
                tvStatus.setText(getString(R.string.maintenance_admin_active, kind) + " " + ends);
                showStop();
                break;
        }
        btnAction.setEnabled(!busy);
    }

    private void showStop() {
        tvActionTitle.setText(R.string.maintenance_admin_stop_title);
        tvActionText.setText(R.string.maintenance_admin_stop_text);
        btnAction.setText(R.string.maintenance_admin_stop_button);
    }

    /** "Are you sure?" first, then the website call. */
    private void askAndRun() {
        boolean starting = MaintenanceMonitor.getInstance().state().phase == MaintenanceMonitor.Phase.NONE;
        new MaterialAlertDialogBuilder(this)
                .setTitle(starting ? R.string.maintenance_confirm_start_title : R.string.maintenance_confirm_stop_title)
                .setMessage(starting ? R.string.maintenance_confirm_start_message : R.string.maintenance_confirm_stop_message)
                .setNegativeButton(R.string.maintenance_confirm_no, null)
                .setPositiveButton(starting ? R.string.maintenance_confirm_start_yes : R.string.maintenance_confirm_stop_yes,
                        (dialog, which) -> run(starting))
                .show();
    }

    private void run(boolean starting) {
        busy = true;
        render();
        WebApiClient.ApiCallback callback = new WebApiClient.ApiCallback() {
            @Override
            public void onSuccess(@NonNull JSONObject response) {
                busy = false;
                render();
                show(response.optString("message", ""));
            }

            @Override
            public void onError(@NonNull String message, @Nullable JSONObject errorBody) {
                busy = false;
                render();
                show(message);
            }
        };
        if (starting) {
            WebApiClient.startMaintenance(callback);
        } else {
            WebApiClient.stopMaintenance(callback);
        }
    }

    private void show(@NonNull String message) {
        if (message.isEmpty() || isFinishing() || isDestroyed()) {
            return;
        }
        Snackbar.make(findViewById(R.id.adminRoot), message, Snackbar.LENGTH_LONG)
                .setAnchorView(R.id.adminBottomNav)
                .show();
    }

    @Override
    public int getSelectedNavItemId() {
        return NO_SELECTION;
    }
}
