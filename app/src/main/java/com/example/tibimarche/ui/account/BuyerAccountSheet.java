package com.example.tibimarche.ui.account;

import android.app.Dialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;

import com.example.tibimarche.MainActivity;
import com.example.tibimarche.models.Currency;
import com.example.tibimarche.models.User;
import com.example.tibimarche.R;
import com.example.tibimarche.Services.AuthService;
import com.example.tibimarche.Services.CurrencyService;
import com.example.tibimarche.Services.ServiceLocator;
import com.example.tibimarche.Services.UserRepository;
import com.example.tibimarche.ui.cart.CartManager;
import com.example.tibimarche.ui.orders.MyOrdersActivity;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.textfield.TextInputEditText;

import java.util.Locale;

/**
 * S4: buyer Account bottom sheet, opened by the Account icon in the buyer bar.
 *
 * Sections: signed-in email, currency (saves to users/{uid}.currency right
 * away, with an example converted price), display mode (System / Light /
 * Dark, saved on the phone), collapsible Update password and Update email
 * sections, Log out. Uses the same ServiceLocator interfaces as AccountActivity,
 * so the S5 stub swap covers this sheet too.
 *
 * Update email (A7, 2026-12-17): re-authenticates, then sends a confirmation link to the
 * new address (verifyBeforeUpdateEmail). The email only changes after the link is clicked;
 * users/{uid}/email is synced on the next start (BuyerHomeActivity).
 */
public class BuyerAccountSheet extends BottomSheetDialogFragment {

    public static final String TAG = "BuyerAccountSheet";

    /** The example amount used to prove the currency conversion works. */
    private static final double EXAMPLE_PRICE_CAD = 10.00;

    private final AuthService auth = ServiceLocator.auth();
    private final UserRepository users = ServiceLocator.users();
    private final CurrencyService currencyService = ServiceLocator.currency();

    private TextView tvExamplePrice;
    private TextView tvCurrencyStatus;
    private TextView tvPasswordStatus;
    private TextView tvEmailStatus;

    /** The currency whose example price is on screen, so it can be redrawn when rates arrive. */
    private Currency shownCurrency = Currency.CAD;
    private final Runnable ratesListener = () -> {
        if (isAdded()) {
            updateExamplePrice(shownCurrency);
        }
    };

    /** Ignore the spinner's automatic first selection. */
    private boolean currencySpinnerReady = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.sheet_buyer_account, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        TextView tvEmail = view.findViewById(R.id.tvSheetEmail);
        tvEmail.setText(auth.getCurrentEmail());

        tvExamplePrice = view.findViewById(R.id.tvSheetExamplePrice);
        tvCurrencyStatus = view.findViewById(R.id.tvSheetCurrencyStatus);
        tvPasswordStatus = view.findViewById(R.id.tvSheetPasswordStatus);
        tvEmailStatus = view.findViewById(R.id.tvSheetEmailStatus);

        setUpCurrency(view);
        currencyService.addRatesListener(ratesListener);
        setUpDisplayMode(view);
        setUpPasswordSection(view);
        setUpEmailSection(view);

        view.findViewById(R.id.btnSheetLogout).setOnClickListener(v -> logOut());

        // My orders: the buyer's orders (placed here or on the website).
        view.findViewById(R.id.btnSheetMyOrders).setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), MyOrdersActivity.class));
            dismiss();
        });
    }

    @Override
    public void onDestroyView() {
        currencyService.removeRatesListener(ratesListener);
        super.onDestroyView();
    }

    /** Open fully expanded: the sheet is taller than the default peek height. */
    @Override
    public void onStart() {
        super.onStart();
        Dialog dialog = getDialog();
        if (dialog instanceof BottomSheetDialog) {
            BottomSheetBehavior<?> behavior = ((BottomSheetDialog) dialog).getBehavior();
            behavior.setSkipCollapsed(true);
            behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
        }
    }

    // ===================== Currency =====================

    private void setUpCurrency(@NonNull View view) {
        Spinner spCurrency = view.findViewById(R.id.spSheetCurrency);
        ArrayAdapter<Currency> adapter = new ArrayAdapter<>(
                requireContext(), android.R.layout.simple_spinner_item, Currency.values());
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spCurrency.setAdapter(adapter);

        String uid = auth.getCurrentUid();
        Currency saved = uid == null ? Currency.CAD : users.getCurrency(uid);
        spCurrency.setSelection(saved.ordinal());
        updateExamplePrice(saved);

        spCurrency.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View v, int position, long id) {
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
        users.saveCurrency(uid, chosen, new User.AuthCallback() {
            @Override
            public void onSuccess() {
                showStatus(tvCurrencyStatus, "Currency saved: " + chosen + ".", true);
            }

            @Override
            public void onError(@NonNull String message) {
                showStatus(tvCurrencyStatus, message, false);
            }
        });
    }

    private void updateExamplePrice(@NonNull Currency target) {
        shownCurrency = target;
        String converted = currencyService.formatConverted(EXAMPLE_PRICE_CAD, target);
        tvExamplePrice.setText(String.format(Locale.CANADA, "Example: %.2f CAD ≈ %s",
                EXAMPLE_PRICE_CAD, converted));
    }

    // ===================== Display mode =====================

    private void setUpDisplayMode(@NonNull View view) {
        MaterialButtonToggleGroup group = view.findViewById(R.id.tgDisplayMode);
        group.check(buttonFor(DisplayModePrefs.get(requireContext())));

        group.addOnButtonCheckedListener((g, checkedId, isChecked) -> {
            if (!isChecked) {
                return;
            }
            int mode = modeFor(checkedId);
            if (mode != DisplayModePrefs.get(requireContext())) {
                // Recreates the open screens; this sheet is restored automatically.
                DisplayModePrefs.set(requireContext(), mode);
            }
        });
    }

    @IdRes
    private static int buttonFor(int mode) {
        if (mode == AppCompatDelegate.MODE_NIGHT_NO) {
            return R.id.btnDisplayLight;
        } else if (mode == AppCompatDelegate.MODE_NIGHT_YES) {
            return R.id.btnDisplayDark;
        }
        return R.id.btnDisplaySystem;
    }

    private static int modeFor(@IdRes int buttonId) {
        if (buttonId == R.id.btnDisplayLight) {
            return AppCompatDelegate.MODE_NIGHT_NO;
        } else if (buttonId == R.id.btnDisplayDark) {
            return AppCompatDelegate.MODE_NIGHT_YES;
        }
        return AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
    }

    // ===================== Update password (collapsible) =====================

    private void setUpPasswordSection(@NonNull View view) {
        View header = view.findViewById(R.id.rowPasswordHeader);
        View fields = view.findViewById(R.id.groupPasswordFields);
        ImageView chevron = view.findViewById(R.id.ivPasswordChevron);
        setExpanded(header, fields, chevron, false);
        header.setOnClickListener(v ->
                setExpanded(header, fields, chevron, fields.getVisibility() != View.VISIBLE));

        TextInputEditText etOld = view.findViewById(R.id.etSheetOldPassword);
        TextInputEditText etNew = view.findViewById(R.id.etSheetNewPassword);
        TextInputEditText etConfirm = view.findViewById(R.id.etSheetConfirmPassword);
        MaterialButton btn = view.findViewById(R.id.btnSheetSetPassword);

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
                    if (!isAdded()) {
                        return;
                    }
                    btn.setEnabled(true);
                    etOld.setText("");
                    etNew.setText("");
                    etConfirm.setText("");
                    showStatus(tvPasswordStatus, message, true);
                }

                @Override
                public void onError(@NonNull String message) {
                    if (!isAdded()) {
                        return;
                    }
                    btn.setEnabled(true);
                    showStatus(tvPasswordStatus, message, false);
                }
            });
        });
    }

    private void setExpanded(@NonNull View header, @NonNull View fields,
                             @NonNull ImageView chevron, boolean expanded) {
        fields.setVisibility(expanded ? View.VISIBLE : View.GONE);
        chevron.setRotation(expanded ? 180f : 0f);
        ViewCompat.setStateDescription(header, expanded ? "Expanded" : "Collapsed");
    }

    // ===================== Update email (collapsible) =====================

    private void setUpEmailSection(@NonNull View view) {
        View header = view.findViewById(R.id.rowEmailHeader);
        View fields = view.findViewById(R.id.groupEmailFields);
        ImageView chevron = view.findViewById(R.id.ivEmailChevron);
        setExpanded(header, fields, chevron, false);
        header.setOnClickListener(v ->
                setExpanded(header, fields, chevron, fields.getVisibility() != View.VISIBLE));

        TextInputEditText etPassword = view.findViewById(R.id.etSheetEmailPassword);
        TextInputEditText etNewEmail = view.findViewById(R.id.etSheetNewEmail);
        MaterialButton btn = view.findViewById(R.id.btnSheetSetEmail);

        btn.setOnClickListener(v -> {
            String password = textOf(etPassword);
            String newEmail = textOf(etNewEmail);

            if (TextUtils.isEmpty(password) || TextUtils.isEmpty(newEmail)) {
                showStatus(tvEmailStatus, getString(R.string.account_email_fill_all), false);
                return;
            }

            btn.setEnabled(false);
            // Re-authenticate, then verifyBeforeUpdateEmail (see FirebaseAuthService.changeEmail).
            auth.changeEmail(password, newEmail, new AuthService.MessageCallback() {
                @Override
                public void onSuccess(@NonNull String message) {
                    if (!isAdded()) {
                        return;
                    }
                    btn.setEnabled(true);
                    etPassword.setText("");
                    etNewEmail.setText("");
                    showStatus(tvEmailStatus, message, true);
                }

                @Override
                public void onError(@NonNull String message) {
                    if (!isAdded()) {
                        return;
                    }
                    btn.setEnabled(true);
                    showStatus(tvEmailStatus, message, false);
                }
            });
        });
    }

    // ===================== Log out =====================

    private void logOut() {
        auth.signOut();
        // Forget the cart on this phone (it stays saved in Firebase for the next login).
        CartManager.clearLocal();
        // MainActivity currently plays the role of the pre-login screen.
        // TODO(J - S2): point this at the real Login activity.
        Intent intent = new Intent(requireContext(), MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        dismiss();
    }

    // ===================== Helpers =====================

    @NonNull
    private static String textOf(@NonNull TextInputEditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString().trim();
    }

    /** Shows a success (green) or error (red) message under a section. */
    private void showStatus(@NonNull TextView statusView, @NonNull String message,
                            boolean success) {
        statusView.setText(message);
        statusView.setTextColor(ContextCompat.getColor(requireContext(),
                success ? R.color.tm_success : R.color.tm_danger));
        statusView.setVisibility(View.VISIBLE);
    }
}
