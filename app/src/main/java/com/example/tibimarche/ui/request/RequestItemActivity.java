package com.example.tibimarche.ui.request;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.ArrayAdapter;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.tibimarche.MainActivity;
import com.example.tibimarche.R;
import com.example.tibimarche.Services.AuthService;
import com.example.tibimarche.Services.ItemNameList;
import com.example.tibimarche.Services.RequestListing;
import com.example.tibimarche.Services.RequestRepository;
import com.example.tibimarche.Services.ServerList;
import com.example.tibimarche.Services.ServiceLocator;
import com.example.tibimarche.ui.nav.BottomNavHost;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;

/**
 * Buyer "Request an Item" (B, 2026-12-02; W31 2026-12-17). Saves a request that points to a shared requestedItems
 * record (item + server + level), with the same fields as the website. If a matching item is already in the store,
 * no request is made and the item is shown instead.
 * The item dropdown shows ItemNameList (the item catalog names); RequestRepository checks the name again on save.
 * Android has no guests, so a signed-out user is sent to the login screen.
 */
public class RequestItemActivity extends AppCompatActivity implements BottomNavHost {

    private final AuthService auth = ServiceLocator.auth();
    private final RequestRepository requestRepository = new RequestRepository();

    private Spinner spItem, spServer;
    private RadioButton rbAccount, rbAlt;
    private EditText etAltEmail;
    private MaterialButton btnSubmit;
    private EditText etLevel;
    private View groupInStore;
    private TextView tvInStore;
    private LinearLayout llInStore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!auth.isLoggedIn()) {
            Intent intent = new Intent(this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_request_item);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.requestRoot), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        MaterialToolbar toolbar = findViewById(R.id.tbRequest);
        toolbar.setNavigationOnClickListener(v -> finish());   // back arrow: return to the Market

        spItem = findViewById(R.id.spRequestItem);
        spServer = findViewById(R.id.spRequestServer);
        rbAccount = findViewById(R.id.rbRequestAccount);
        rbAlt = findViewById(R.id.rbRequestAlt);
        etAltEmail = findViewById(R.id.etRequestAltEmail);
        etLevel = findViewById(R.id.etRequestLevel);
        groupInStore = findViewById(R.id.groupRequestInStore);
        tvInStore = findViewById(R.id.tvRequestInStore);
        llInStore = findViewById(R.id.llRequestInStore);
        btnSubmit = findViewById(R.id.btnRequestSubmit);

        spItem.setAdapter(adapterWithHint(getString(R.string.request_item_hint), ItemNameList.all()));
        spServer.setAdapter(adapterWithHint(getString(R.string.request_server_hint), ServerList.ALL));

        String email = auth.getCurrentEmail();
        rbAccount.setText(email == null || email.isEmpty()
                ? getString(R.string.request_notify_account_plain)
                : getString(R.string.request_notify_account, email));

        // Notify me: the alternative email box is only active when "Send to" is chosen.
        RadioGroup group = findViewById(R.id.rgRequestNotify);
        group.setOnCheckedChangeListener((g, checkedId) -> {
            boolean alt = checkedId == R.id.rbRequestAlt;
            etAltEmail.setEnabled(alt);
            if (alt) {
                etAltEmail.requestFocus();
            } else {
                etAltEmail.setError(null);
            }
        });

        // Submit: check the form, then save. RequestRepository checks the item and server again.
        btnSubmit.setOnClickListener(v -> submit());
    }

    private void submit() {
        if (spItem.getSelectedItemPosition() == 0) {
            show(getString(R.string.request_choose_item));
            return;
        }
        if (spServer.getSelectedItemPosition() == 0) {
            show(getString(R.string.request_choose_server));
            return;
        }

        int level;
        try {
            level = Integer.parseInt(etLevel.getText() == null ? "" : etLevel.getText().toString().trim());
        } catch (NumberFormatException e) {
            level = -1;
        }
        if (level < 1 || level > RequestRepository.MAX_LEVEL) {
            etLevel.setError(getString(R.string.request_level_invalid));
            return;
        }

        String notifyEmail;
        if (rbAlt.isChecked()) {
            notifyEmail = etAltEmail.getText() == null ? "" : etAltEmail.getText().toString().trim();
            if (!Patterns.EMAIL_ADDRESS.matcher(notifyEmail).matches()) {
                etAltEmail.setError(getString(R.string.request_alt_email_invalid));
                return;
            }
        } else {
            notifyEmail = auth.getCurrentEmail();
            if (notifyEmail == null || notifyEmail.isEmpty()) {
                show(getString(R.string.request_no_email));
                return;
            }
        }

        String uid = auth.getCurrentUid();
        if (uid == null) {
            show(getString(R.string.request_no_email));
            return;
        }

        groupInStore.setVisibility(View.GONE);
        btnSubmit.setEnabled(false);
        requestRepository.add(
                (String) spItem.getSelectedItem(),
                (String) spServer.getSelectedItem(),
                level,
                uid,
                notifyEmail,
                new RequestRepository.AddCallback() {
                    @Override
                    public void onCreated(@NonNull String message) {
                        btnSubmit.setEnabled(true);
                        show(message);
                        resetForm();
                    }

                    @Override
                    public void onAlreadyInStore(@NonNull List<RequestListing> buyable) {
                        // No request is made: show the item(s) with a View item button instead.
                        btnSubmit.setEnabled(true);
                        tvInStore.setText(buyable.isEmpty() ? R.string.request_in_store_held : R.string.request_in_store);
                        RequestListingViews.fill(llInStore, buyable);
                        groupInStore.setVisibility(View.VISIBLE);
                    }

                    @Override
                    public void onError(@NonNull String message) {
                        btnSubmit.setEnabled(true);
                        show(message);
                    }
                });
    }

    private void resetForm() {
        spItem.setSelection(0);
        spServer.setSelection(0);
        rbAccount.setChecked(true);
        etAltEmail.setText("");
        etLevel.setText("");
    }

    /** Dropdown whose first row is a hint ("-- ITEM --"); position 0 means nothing chosen. */
    @NonNull
    private ArrayAdapter<String> adapterWithHint(@NonNull String hint, @NonNull List<String> values) {
        List<String> rows = new ArrayList<>();
        rows.add(hint);
        rows.addAll(values);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, rows);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        return adapter;
    }

    private void show(@NonNull String message) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        Snackbar.make(findViewById(R.id.requestRoot), message, Snackbar.LENGTH_LONG)
                .setAnchorView(R.id.buyerBottomNav)
                .show();
    }

    /** The wireframe highlights the Market icon on this screen. */
    @Override
    public int getSelectedNavItemId() {
        return R.id.nav_buyer_market;
    }
}
