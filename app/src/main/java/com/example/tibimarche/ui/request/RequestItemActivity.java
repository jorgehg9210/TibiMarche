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
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputLayout;

import java.util.List;

/**
 * Buyer "Request an Item" (B, 2026-12-02; W31 2026-12-17). Saves a request that points to a shared requestedItems
 * record (item + server), with the same fields as the website. There is no level: a request is for the item at
 * any level (RequestRepository.ANY_LEVEL). If a matching item is already in the store, no request is made and the
 * item is shown instead.
 * The item and server boxes are dropdowns you can type in: typing filters the list (ItemNameList = the item catalog
 * names, ServerList = the worlds). What was typed must be on the list; RequestRepository checks it again on save.
 * Android has no guests, so a signed-out user is sent to the login screen.
 */
public class RequestItemActivity extends AppCompatActivity implements BottomNavHost {

    private final AuthService auth = ServiceLocator.auth();
    private final RequestRepository requestRepository = new RequestRepository();

    private MaterialAutoCompleteTextView acItem, acServer;
    private TextInputLayout tilItem, tilServer;
    private RadioButton rbAccount, rbAlt;
    private EditText etAltEmail;
    private MaterialButton btnSubmit;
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

        acItem = findViewById(R.id.acRequestItem);
        acServer = findViewById(R.id.acRequestServer);
        tilItem = findViewById(R.id.tilRequestItem);
        tilServer = findViewById(R.id.tilRequestServer);
        rbAccount = findViewById(R.id.rbRequestAccount);
        rbAlt = findViewById(R.id.rbRequestAlt);
        etAltEmail = findViewById(R.id.etRequestAltEmail);
        groupInStore = findViewById(R.id.groupRequestInStore);
        tvInStore = findViewById(R.id.tvRequestInStore);
        llInStore = findViewById(R.id.llRequestInStore);
        btnSubmit = findViewById(R.id.btnRequestSubmit);

        // Searchable dropdowns: typing filters the list, tapping the box shows every option.
        setUpSearchableDropdown(acItem, tilItem, ItemNameList.all());
        setUpSearchableDropdown(acServer, tilServer, ServerList.ALL);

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
        // What was typed must be on the list. find() ignores case and extra spaces and
        // gives back the list's own spelling ("magic plate armor" -> "Magic Plate Armor").
        String itemName = ItemNameList.find(textOf(acItem));
        if (itemName == null) {
            tilItem.setError(getString(R.string.request_choose_item));
            acItem.requestFocus();
            return;
        }
        String serverName = ServerList.find(textOf(acServer));
        if (serverName == null) {
            tilServer.setError(getString(R.string.request_choose_server));
            acServer.requestFocus();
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
                itemName,
                serverName,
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
        acItem.setText("", false);
        acServer.setText("", false);
        tilItem.setError(null);
        tilServer.setError(null);
        rbAccount.setChecked(true);
        etAltEmail.setText("");
    }

    /**
     * Makes a box that you can type in and that shows a filtered list under it.
     * The ArrayAdapter does the filtering: it keeps the names where a word starts with what was typed
     * ("pla" finds "Magic Plate Armor"). Tapping the box shows the list for the current text (all of it when empty).
     */
    private void setUpSearchableDropdown(@NonNull MaterialAutoCompleteTextView box, @NonNull TextInputLayout layout,
                                         @NonNull List<String> values) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, values);
        box.setAdapter(adapter);

        // Tap: filter with the current text, then open the list.
        box.setOnClickListener(v -> adapter.getFilter().filter(textOf(box), count -> box.showDropDown()));

        // Choosing a row clears the "Choose an item" error.
        box.setOnItemClickListener((parent, view, position, id) -> layout.setError(null));
    }

    /** The text typed in a box ("" if none). */
    @NonNull
    private static String textOf(@NonNull TextView box) {
        return box.getText() == null ? "" : box.getText().toString().trim();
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
