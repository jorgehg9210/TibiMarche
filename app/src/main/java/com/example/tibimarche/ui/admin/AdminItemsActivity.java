package com.example.tibimarche.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.tibimarche.R;
import com.example.tibimarche.Services.AdminItem;
import com.example.tibimarche.Services.ItemRepository;
import com.example.tibimarche.Services.SettingsRepository;
import com.example.tibimarche.Services.TextNormaliser;
import com.example.tibimarche.models.Status;
import com.example.tibimarche.ui.nav.BottomNavHost;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Admin "Items Available" (All Items), opened from the admin Menu (B, 2026-12-02).
 * Same rules as the website's All Items page: locked statuses (In Cart, Sold, Delivered) cannot be
 * changed; every change is re-checked in a database transaction (ItemRepository).
 */
public class AdminItemsActivity extends AppCompatActivity implements BottomNavHost, AdminItemsAdapter.Actions {

    public static final String EXTRA_ITEM_KEY = "itemKey";

    private final ItemRepository itemRepository = new ItemRepository();
    private final SettingsRepository settingsRepository = new SettingsRepository();
    private ValueEventListener itemsListener;
    private ValueEventListener goldRateListener;

    private AdminItemsAdapter adapter;
    private TextView tvNotice;
    private TextView tvEmpty;
    private EditText etSearch;
    private final List<AdminItem> allItems = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AdminGate.check(this)) {
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_admin_items);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.adminRoot), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        tvNotice = findViewById(R.id.tvItemsNotice);
        tvEmpty = findViewById(R.id.tvItemsEmpty);
        etSearch = findViewById(R.id.etItemsSearch);

        adapter = new AdminItemsAdapter(this);
        RecyclerView rvItems = findViewById(R.id.rvItems);
        rvItems.setAdapter(adapter);

        // Filter button.
        // TODO(J - Catalog "filters"): open the same filter drawer as the buyer Market (wireframe note:
        // "Same item filter as Buyer"). It does not exist yet.
        findViewById(R.id.btnItemsFilter).setOnClickListener(v -> show(getString(R.string.admin_items_filter_coming)));

        // Search: filters by name or server as you type.
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                applySearch();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (adapter == null) {
            return;   // AdminGate sent the user away
        }
        itemsListener = itemRepository.listenAll(new ItemRepository.ItemsListener() {
            @Override
            public void onItems(@NonNull List<AdminItem> items) {
                allItems.clear();
                allItems.addAll(items);
                Collections.sort(allItems, (a, b) -> a.name.compareToIgnoreCase(b.name));
                applySearch();
            }

            @Override
            public void onError(@NonNull String message) {
                show(message);
            }
        });
        goldRateListener = settingsRepository.listenGoldRate(new SettingsRepository.GoldRateListener() {
            @Override
            public void onGoldRate(Double rate) {
                adapter.setGoldRate(rate);
                tvNotice.setText(R.string.admin_items_gold_missing);
                tvNotice.setVisibility(rate == null ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onError(@NonNull String message) {
                adapter.setGoldRate(null);
            }
        });
    }

    @Override
    protected void onStop() {
        super.onStop();
        itemRepository.stopListening(itemsListener);
        settingsRepository.stopListening(goldRateListener);
        itemsListener = null;
        goldRateListener = null;
    }

    private void applySearch() {
        String query = TextNormaliser.normalise(etSearch.getText() == null ? "" : etSearch.getText().toString());
        List<AdminItem> shown = new ArrayList<>();
        for (AdminItem item : allItems) {
            if (query.isEmpty()
                    || TextNormaliser.normalise(item.name).contains(query)
                    || TextNormaliser.normalise(item.server).contains(query)) {
                shown.add(item);
            }
        }
        adapter.submit(shown);
        if (shown.isEmpty()) {
            tvEmpty.setText(allItems.isEmpty() ? R.string.admin_items_empty : R.string.admin_items_no_match);
            tvEmpty.setVisibility(View.VISIBLE);
        } else {
            tvEmpty.setVisibility(View.GONE);
        }
    }

    // ===== Card actions (click listeners in AdminItemsAdapter) =====

    @Override
    public void onSavePrice(@NonNull AdminItem item, @NonNull String typedPrice) {
        double price;
        try {
            price = Double.parseDouble(typedPrice.replace(',', '.'));
        } catch (NumberFormatException e) {
            price = -1;
        }
        if (!(price > 0) || price > 1_000_000) {
            show(getString(R.string.admin_items_price_invalid));
            return;
        }
        itemRepository.setPrice(item.key, price, (ok, message) -> {
            if (ok) {
                adapter.closePriceRow(item.key);
            }
            show(message);
        });
    }

    @Override
    public void onEdit(@NonNull AdminItem item) {
        Intent intent = new Intent(this, AdminEditItemActivity.class);
        intent.putExtra(EXTRA_ITEM_KEY, item.key);
        startActivity(intent);
    }

    @Override
    public void onHoldOrRelease(@NonNull AdminItem item) {
        if (item.status == Status.On_Hold) {
            itemRepository.release(item.key, (ok, message) -> show(message));
        } else if (item.status == Status.Available) {
            itemRepository.hold(item.key, (ok, message) -> show(message));
        } else {
            show(getString(R.string.admin_items_hold_only_available));
        }
    }

    @Override
    public void onDelete(@NonNull AdminItem item) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.admin_items_delete_title)
                .setMessage(getString(R.string.admin_items_delete_message, item.name))
                .setNegativeButton(R.string.admin_items_cancel, null)
                .setPositiveButton(R.string.admin_items_delete,
                        (dialog, which) -> itemRepository.delete(item.key, (ok, message) -> show(message)))
                .show();
    }

    private void show(@NonNull String message) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        Snackbar.make(findViewById(R.id.adminRoot), message, Snackbar.LENGTH_LONG)
                .setAnchorView(R.id.adminBottomNav)
                .show();
    }

    /** Opened from the admin Menu, so no bottom-bar icon is highlighted. */
    @Override
    public int getSelectedNavItemId() {
        return NO_SELECTION;
    }

}
