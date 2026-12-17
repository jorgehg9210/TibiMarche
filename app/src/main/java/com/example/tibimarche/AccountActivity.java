package com.example.tibimarche;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.tibimarche.models.Currency;
import com.example.tibimarche.models.User;
import com.example.tibimarche.Services.AuthService;
import com.example.tibimarche.Services.CurrencyService;
import com.example.tibimarche.Services.ServiceLocator;
import com.example.tibimarche.Services.UserRepository;
import com.example.tibimarche.ui.nav.BottomNavHost;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.Locale;

/**
 * S3 [Android] Account page.
 *
 * A buyer can pick their currency (saved to users/{uid}.currency right away,
 * with an example converted price as proof), change their password and email
 * (re-authenticating first), and log out. Every action writes a clear
 * success/error message under its own section.
 *
 * All auth/data work goes through the ServiceLocator interfaces, which are
 * stubbed until J's Firebase work (S1/S2) and the S2 Frankfurter service land.
 *
 * S4: this screen is now for admins only (opened from the admin Menu sheet);
 * buyers use BuyerAccountSheet. Admins work in CAD, so the currency section is
 * hidden, and the admin bottom bar shows at the bottom with nothing highlighted.
 * TODO(TBD "Android admin Account"): decide whether admins move to the sheet.
 */
public class AccountActivity extends AppCompatActivity implements BottomNavHost {

    /** The example amount used to prove the currency conversion works. */
    private static final double EXAMPLE_PRICE_CAD = 10.00;

    private final AuthService auth = ServiceLocator.auth();
    private final UserRepository users = ServiceLocator.users();
    private final CurrencyService currencyService = ServiceLocator.currency();

    private Spinner spCurrency;
    private TextView tvExamplePrice;
    private TextView tvCurrencyStatus;
    private TextView tvPasswordStatus;
    private TextView tvEmailStatus;
    private TextView tvAccountEmail;

    /** Ignore the spinner's automatic first selection on startup. */
    private boolean currencySpinnerReady = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_account);

        // Edge-to-edge: keep the toolbar and content out of the system bars.
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.accountRoot), (v, windowInsets) -> {
                    androidx.core.graphics.Insets bars = windowInsets.getInsets(
                            androidx.core.view.WindowInsetsCompat.Type.systemBars());
                    v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
                    return windowInsets;
                });

        if (!auth.isLoggedIn()) {
            // Mirrors the login gate: the Account screen is for signed-in users.
            // TODO(J - S2): send to the real Login screen once it exists.
            goToEntryScreen();
            return;
        }

        MaterialToolbar toolbar = findViewById(R.id.tbAccount);
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> finish());

        tvAccountEmail = findViewById(R.id.tvAccountEmail);
        spCurrency = findViewById(R.id.spCurrency);
        tvExamplePrice = findViewById(R.id.tvExamplePrice);
        tvCurrencyStatus = findViewById(R.id.tvCurrencyStatus);
        tvPasswordStatus = findViewById(R.id.tvPasswordStatus);
        tvEmailStatus = findViewById(R.id.tvEmailStatus);

        tvAccountEmail.setText(auth.getCurrentEmail());

        if (auth.isAdmin()) {
            // Admins only work in CAD.
            findViewById(R.id.cardCurrency).setVisibility(View.GONE);
        } else {
            setUpCurrencySection();
            // The admin bar is for admins only.
            findViewById(R.id.accountBottomNav).setVisibility(View.GONE);
        }
        // Change password and Change email start collapsed; tap the title to open.
        setUpCollapsible(R.id.rowPasswordHeader, R.id.groupPasswordFields, R.id.ivPasswordChevron);
        setUpCollapsible(R.id.rowEmailHeader, R.id.groupEmailFields, R.id.ivEmailChevron);
        setUpChangePassword();
        setUpChangeEmail();

        MaterialButton btnLogout = findViewById(R.id.btnLogout);
        btnLogout.setOnClickListener(v -> {
            auth.signOut();
            goToEntryScreen();
        });
    }

    /** Closed by default; tapping the title row opens or closes the section. */
    private void setUpCollapsible(int headerId, int groupId, int chevronId) {
        View header = findViewById(headerId);
        View group = findViewById(groupId);
        android.widget.ImageView chevron = findViewById(chevronId);
        applyExpanded(header, group, chevron, false);
        header.setOnClickListener(v ->
                applyExpanded(header, group, chevron, group.getVisibility() != View.VISIBLE));
    }

    private static void applyExpanded(View header, View group, android.widget.ImageView chevron, boolean expanded) {
        group.setVisibility(expanded ? View.VISIBLE : View.GONE);
        chevron.setRotation(expanded ? 180f : 0f);
        androidx.core.view.ViewCompat.setStateDescription(header, expanded ? "Expanded" : "Collapsed");
    }

    /** S4: no icon in the admin bar is highlighted on this screen. */
    @Override
    public int getSelectedNavItemId() {
        return NO_SELECTION;
    }

    // ===================== Currency =====================

    private void setUpCurrencySection() {
        ArrayAdapter<Currency> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, Currency.values());
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spCurrency.setAdapter(adapter);

        String uid = auth.getCurrentUid();
        Currency saved = uid == null ? Currency.CAD : users.getCurrency(uid);
        spCurrency.setSelection(saved.ordinal());
        updateExamplePrice(saved);

        spCurrency.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                Currency chosen = Currency.values()[position];
                updateExamplePrice(chosen);
                if (!currencySpinnerReady) {
                    // First callback is the spinner initialising, not the user.
                    currencySpinnerReady = true;
                    return;
                }
                saveCurrency(chosen);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void saveCurrency(@NonNull Currency chosen) {
        String uid = auth.getCurrentUid();
        if (uid == null) {
            showStatus(tvCurrencyStatus, "You are no longer signed in.", false);
            return;
        }
        // Saves right away - no separate Save button (per the task card).
        users.saveCurrency(uid, chosen, new User.AuthCallback() {
            @Override
            public void onSuccess() {
                showStatus(tvCurrencyStatus,
                        "Currency saved: " + chosen.toString() + ".", true);
            }

            @Override
            public void onError(@NonNull String message) {
                showStatus(tvCurrencyStatus, message, false);
            }
        });
    }

    private void updateExamplePrice(@NonNull Currency target) {
        String converted = currencyService.formatConverted(EXAMPLE_PRICE_CAD, target);
        tvExamplePrice.setText(String.format("Example: %.2f CAD ≈ %s",
                EXAMPLE_PRICE_CAD, converted));
    }

    // ===================== Change password =====================

    private void setUpChangePassword() {
        TextInputEditText etOld = findViewById(R.id.etOldPassword);
        TextInputEditText etNew = findViewById(R.id.etNewPassword);
        TextInputEditText etConfirm = findViewById(R.id.etConfirmPassword);
        MaterialButton btn = findViewById(R.id.btnChangePassword);

        btn.setOnClickListener(v -> {
            String oldPassword = textOf(etOld);
            String newPassword = textOf(etNew);
            String confirm = textOf(etConfirm);

            if (TextUtils.isEmpty(oldPassword) || TextUtils.isEmpty(newPassword)
                    || TextUtils.isEmpty(confirm)) {
                showStatus(tvPasswordStatus, "Please fill in all three password fields.", false);
                return;
            }
            if (!newPassword.equals(confirm)) {
                showStatus(tvPasswordStatus, "The new passwords do not match.", false);
                return;
            }

            btn.setEnabled(false);
            // Firebase requires a recent sign-in: re-authenticate, then update.
            auth.changePassword(oldPassword, newPassword, new AuthService.MessageCallback() {
                @Override
                public void onSuccess(@NonNull String message) {
                    btn.setEnabled(true);
                    etOld.setText("");
                    etNew.setText("");
                    etConfirm.setText("");
                    showStatus(tvPasswordStatus, message, true);
                }

                @Override
                public void onError(@NonNull String message) {
                    btn.setEnabled(true);
                    showStatus(tvPasswordStatus, message, false);
                }
            });
        });
    }

    // ===================== Change email =====================

    private void setUpChangeEmail() {
        TextInputEditText etNewEmail = findViewById(R.id.etNewEmail);
        TextInputEditText etPassword = findViewById(R.id.etEmailPassword);
        MaterialButton btn = findViewById(R.id.btnChangeEmail);

        btn.setOnClickListener(v -> {
            String newEmail = textOf(etNewEmail);
            String password = textOf(etPassword);

            if (TextUtils.isEmpty(newEmail) || TextUtils.isEmpty(password)) {
                showStatus(tvEmailStatus,
                        "Please enter the new email and your current password.", false);
                return;
            }

            btn.setEnabled(false);
            // Re-authenticate, then updateEmail (or the verifyBeforeUpdateEmail
            // fallback - see AuthService javadoc for the real Firebase flow).
            auth.changeEmail(password, newEmail, new AuthService.MessageCallback() {
                @Override
                public void onSuccess(@NonNull String message) {
                    btn.setEnabled(true);
                    etNewEmail.setText("");
                    etPassword.setText("");
                    tvAccountEmail.setText(auth.getCurrentEmail());
                    showStatus(tvEmailStatus, message, true);
                }

                @Override
                public void onError(@NonNull String message) {
                    btn.setEnabled(true);
                    showStatus(tvEmailStatus, message, false);
                }
            });
        });
    }

    // ===================== Helpers =====================

    private String textOf(@NonNull TextInputEditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString().trim();
    }

    /** Shows a success (green) or error (red) message under a section. */
    private void showStatus(@NonNull TextView statusView, @NonNull String message,
                            boolean success) {
        statusView.setText(message);
        statusView.setTextColor(ContextCompat.getColor(this,
                success ? R.color.tm_success : R.color.tm_danger));
        statusView.setVisibility(View.VISIBLE);
    }

    /**
     * Returns to the app's entry screen after logging out.
     * MainActivity currently plays the role of the pre-login screen;
     * TODO(J - S2): point this at the real Login activity once it exists.
     */
    private void goToEntryScreen() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
