package com.example.tibimarche.ui.admin;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.tibimarche.R;
import com.example.tibimarche.Services.AdminItem;
import com.example.tibimarche.Services.GoldCalculator;
import com.example.tibimarche.Services.ItemRepository;
import com.example.tibimarche.Services.ItemRules;
import com.example.tibimarche.Services.SettingsRepository;
import com.example.tibimarche.ui.nav.BottomNavHost;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.database.ValueEventListener;

import java.text.NumberFormat;
import java.util.Locale;

/**
 * Admin Edit Item (B, 2026-12-02), opened by Edit on an All Items card.
 * Editable: Level and Price. Read-only: Item, Server, Gold paid (decided 2026-12-02, same as the website).
 * Saving re-checks the status in a transaction (an item may have just gone into a cart).
 */
public class AdminEditItemActivity extends AppCompatActivity implements BottomNavHost {

    private final ItemRepository itemRepository = new ItemRepository();
    private final SettingsRepository settingsRepository = new SettingsRepository();
    private ValueEventListener goldRateListener;

    private String itemKey;
    @Nullable private AdminItem item;
    @Nullable private Double goldRate;
    private boolean filledIn = false;

    private TextView tvStatus, tvLocked, tvName, tvServer, tvGoldPaid, tvBreakEven, tvProfitPrice, tvNoRate;
    private EditText etLevel, etPrice, etProfit;
    private MaterialButton btnSave, btnUseProfit;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AdminGate.check(this)) {
            return;
        }
        itemKey = getIntent().getStringExtra(AdminItemsActivity.EXTRA_ITEM_KEY);
        if (itemKey == null) {
            finish();
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_admin_edit_item);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.adminRoot), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        MaterialToolbar toolbar = findViewById(R.id.tbAdmin);
        toolbar.setNavigationOnClickListener(v -> finish());   // back arrow: return to All Items without saving

        tvStatus = findViewById(R.id.tvEditStatus);
        tvLocked = findViewById(R.id.tvEditLocked);
        tvName = findViewById(R.id.tvEditName);
        tvServer = findViewById(R.id.tvEditServer);
        tvGoldPaid = findViewById(R.id.tvEditGoldPaid);
        tvBreakEven = findViewById(R.id.tvEditBreakEven);
        tvProfitPrice = findViewById(R.id.tvEditProfitPrice);
        tvNoRate = findViewById(R.id.tvEditNoRate);
        etLevel = findViewById(R.id.etEditLevel);
        etPrice = findViewById(R.id.etEditPrice);
        etProfit = findViewById(R.id.etEditProfit);
        btnSave = findViewById(R.id.btnEditSave);
        btnUseProfit = findViewById(R.id.btnEditUseProfit);

        // Profit %: recalculates the profit price as you type.
        etProfit.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                updateCalculator();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        // Use profit price: copies the profit price into Set price (it is saved only with Save).
        btnUseProfit.setOnClickListener(v -> {
            Double withProfit = profitPrice();
            if (withProfit == null) {
                show(getString(R.string.admin_edit_no_rate));
                return;
            }
            etPrice.setText(String.format(Locale.US, "%.2f", withProfit));
        });

        // Save: check Level and Price, then save in a transaction.
        btnSave.setOnClickListener(v -> save());

        itemRepository.getOnce(itemKey, new ItemRepository.ItemListener() {
            @Override
            public void onItem(@Nullable AdminItem loaded) {
                if (loaded == null) {
                    show(getString(R.string.admin_edit_gone));
                    btnSave.setEnabled(false);
                    return;
                }
                item = loaded;
                fillIn();
            }

            @Override
            public void onError(@NonNull String message) {
                show(message);
            }
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (tvStatus == null) {
            return;
        }
        goldRateListener = settingsRepository.listenGoldRate(new SettingsRepository.GoldRateListener() {
            @Override
            public void onGoldRate(@Nullable Double rate) {
                goldRate = rate;
                updateCalculator();
            }

            @Override
            public void onError(@NonNull String message) {
                goldRate = null;
                updateCalculator();
            }
        });
    }

    @Override
    protected void onStop() {
        super.onStop();
        settingsRepository.stopListening(goldRateListener);
        goldRateListener = null;
    }

    private void fillIn() {
        if (item == null) {
            return;
        }
        boolean locked = ItemRules.isLocked(item.status);
        tvStatus.setText(getString(R.string.admin_edit_status, item.statusText));
        tvLocked.setText(ItemRules.lockReason(item.status));
        tvLocked.setVisibility(locked ? View.VISIBLE : View.GONE);
        tvName.setText(item.name);
        tvServer.setText(item.server);
        tvGoldPaid.setText(NumberFormat.getIntegerInstance(Locale.CANADA).format(item.goldPaid) + " gp");

        if (!filledIn) {   // do not overwrite what the admin is typing if this runs again
            etLevel.setText(String.valueOf(item.level));
            etPrice.setText(String.format(Locale.US, "%.2f", item.price));
            filledIn = true;
        }
        etLevel.setEnabled(!locked);
        etPrice.setEnabled(!locked);
        btnSave.setEnabled(!locked);
        btnUseProfit.setEnabled(!locked);
        updateCalculator();
    }

    private void updateCalculator() {
        if (tvBreakEven == null) {
            return;
        }
        Double breakEven = item == null ? null : GoldCalculator.breakEven(item.goldPaid, goldRate);
        Double withProfit = profitPrice();
        String na = getString(R.string.not_available);
        tvBreakEven.setText(breakEven == null ? na : String.format(Locale.CANADA, "$%.2f CAD", breakEven));
        tvProfitPrice.setText(withProfit == null ? na : String.format(Locale.CANADA, "$%.2f CAD", withProfit));
        tvNoRate.setVisibility(goldRate == null ? View.VISIBLE : View.GONE);
    }

    @Nullable
    private Double profitPrice() {
        Double breakEven = item == null ? null : GoldCalculator.breakEven(item.goldPaid, goldRate);
        if (breakEven == null) {
            return null;
        }
        double percent;
        try {
            percent = Double.parseDouble(text(etProfit));
        } catch (NumberFormatException e) {
            return null;
        }
        return percent >= 0 ? GoldCalculator.withProfit(breakEven, percent) : null;
    }

    private void save() {
        int level;
        double price;
        try {
            level = Integer.parseInt(text(etLevel));
        } catch (NumberFormatException e) {
            level = -1;
        }
        try {
            price = Double.parseDouble(text(etPrice).replace(',', '.'));
        } catch (NumberFormatException e) {
            price = -1;
        }
        if (level < 1 || level > 5000) {
            etLevel.setError(getString(R.string.admin_edit_level_invalid));
            return;
        }
        if (!(price > 0) || price > 1_000_000) {
            etPrice.setError(getString(R.string.admin_edit_price_invalid));
            return;
        }

        btnSave.setEnabled(false);
        itemRepository.saveEdit(itemKey, level, price, (ok, message) -> {
            if (ok) {
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
                finish();   // back to All Items, which shows the new values
                return;
            }
            btnSave.setEnabled(true);
            show(message);
        });
    }

    @NonNull
    private static String text(@NonNull EditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString().trim();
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
