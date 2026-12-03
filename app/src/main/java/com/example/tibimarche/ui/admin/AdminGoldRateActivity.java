package com.example.tibimarche.ui.admin;

import android.os.Bundle;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.tibimarche.R;
import com.example.tibimarche.Services.SettingsRepository;
import com.example.tibimarche.ui.nav.BottomNavHost;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.database.ValueEventListener;

import java.util.Locale;

/**
 * Admin Gold rate (B, 2026-12-02): sets settings/goldRate (CAD per 1,000,000 gold), which the item
 * price calculators read. Opened from the admin Menu. Same as the website's /Admin/GoldRate.
 * TODO(B): revisit where this screen lives long-term (project Todo, 2026-12-02).
 */
public class AdminGoldRateActivity extends AppCompatActivity implements BottomNavHost {

    private final SettingsRepository settingsRepository = new SettingsRepository();
    private ValueEventListener goldRateListener;

    private TextView tvCurrent;
    private EditText etRate;
    private MaterialButton btnSave;
    private boolean filledIn = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AdminGate.check(this)) {
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_admin_gold_rate);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.adminRoot), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        tvCurrent = findViewById(R.id.tvGoldRateCurrent);
        etRate = findViewById(R.id.etGoldRate);
        btnSave = findViewById(R.id.btnGoldRateSave);

        // Save: check the number, then write settings/goldRate.
        btnSave.setOnClickListener(v -> save());
        etRate.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                save();
                return true;
            }
            return false;
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (tvCurrent == null) {
            return;
        }
        goldRateListener = settingsRepository.listenGoldRate(new SettingsRepository.GoldRateListener() {
            @Override
            public void onGoldRate(@Nullable Double rate) {
                tvCurrent.setText(getString(R.string.gold_rate_current, rate == null
                        ? getString(R.string.gold_rate_not_set)
                        : getString(R.string.gold_rate_current_value, String.format(Locale.CANADA, "%.2f", rate))));
                if (!filledIn && rate != null) {
                    etRate.setText(String.format(Locale.US, "%.2f", rate));
                    filledIn = true;
                }
            }

            @Override
            public void onError(@NonNull String message) {
                show(message);
            }
        });
    }

    @Override
    protected void onStop() {
        super.onStop();
        settingsRepository.stopListening(goldRateListener);
        goldRateListener = null;
    }

    private void save() {
        double rate;
        try {
            rate = Double.parseDouble(etRate.getText() == null ? "" : etRate.getText().toString().trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            rate = -1;
        }
        if (!(rate > 0) || rate > 1_000_000) {
            etRate.setError(getString(R.string.gold_rate_invalid));
            return;
        }
        btnSave.setEnabled(false);
        settingsRepository.setGoldRate(rate, (ok, message) -> {
            btnSave.setEnabled(true);
            show(message);
        });
    }

    private void show(@NonNull String message) {
        if (isFinishing() || isDestroyed()) {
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
