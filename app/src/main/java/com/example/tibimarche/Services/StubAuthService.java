package com.example.tibimarche.Services;

import android.os.Handler;
import android.os.Looper;
import android.util.Patterns;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.tibimarche.models.User;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * ===================== STUB - NOT REAL AUTHENTICATION =====================
 * Temporary in-memory stand-in for Firebase Authentication so the S3 Account
 * screen can be built and demoed before J's S1/S2 Firebase work lands.
 *
 * - Holds the two agreed test accounts (buyer + admin) in memory.
 * - Starts "signed in" as the buyer test account, because the S2 login gate
 *   does not exist yet. Remove that once the real login flow exists.
 * - Passwords live in plain memory here ONLY because this is a stub; the real
 *   app never stores a password (Firebase holds credentials).
 *
 * TODO(J - S1/S2): delete this class and register a FirebaseAuthService in
 * {@link ServiceLocator}. See the contract notes in {@link AuthService}.
 * ==========================================================================
 */
public class StubAuthService implements AuthService {

    /** PLACEHOLDER test accounts - mirror these in the Firebase console. */
    private static final String BUYER_EMAIL = "buyer@tibiamarche.test";
    private static final String BUYER_PASSWORD = "Buyer123!";
    private static final String ADMIN_EMAIL = "admin@tibiamarche.test";
    private static final String ADMIN_PASSWORD = "Admin123!";

    /** Firebase requires at least 6 characters for passwords. */
    private static final int MIN_PASSWORD_LENGTH = 6;

    private static class StubAccount {
        String uid;
        String email;
        String password;
        boolean admin;

        StubAccount(String uid, String email, String password, boolean admin) {
            this.uid = uid;
            this.email = email;
            this.password = password;
            this.admin = admin;
        }
    }

    private final Map<String, StubAccount> accountsByUid = new HashMap<>();
    @Nullable private String currentUid;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public StubAuthService() {
        accountsByUid.put("stub-uid-buyer",
                new StubAccount("stub-uid-buyer", BUYER_EMAIL, BUYER_PASSWORD, false));
        accountsByUid.put("stub-uid-admin",
                new StubAccount("stub-uid-admin", ADMIN_EMAIL, ADMIN_PASSWORD, true));

        // No login screen yet (J - S2), so start signed in as the buyer test
        // account to make the Account screen reachable. To demo the Admin menu
        // entry, change this to "stub-uid-admin".
        currentUid = "stub-uid-buyer";
    }

    @Nullable
    private StubAccount current() {
        return currentUid == null ? null : accountsByUid.get(currentUid);
    }

    @Override
    public boolean isLoggedIn() {
        return current() != null;
    }

    @Override
    @Nullable
    public String getCurrentUid() {
        return currentUid;
    }

    @Override
    @Nullable
    public String getCurrentEmail() {
        StubAccount account = current();
        return account == null ? null : account.email;
    }

    @Override
    public boolean isAdmin() {
        StubAccount account = current();
        return account != null && account.admin;
    }

    @Override
    public void reauthenticate(@NonNull String password, @NonNull User.AuthCallback callback) {
        StubAccount account = current();
        if (account == null) {
            post(() -> callback.onError("No user is signed in."));
        } else if (!account.password.equals(password)) {
            // Mirrors Firebase's ERROR_WRONG_PASSWORD on reauthenticate().
            post(() -> callback.onError("The current password is incorrect."));
        } else {
            post(callback::onSuccess);
        }
    }

    @Override
    public void changePassword(@NonNull String oldPassword, @NonNull String newPassword,
                               @NonNull MessageCallback callback) {
        StubAccount account = current();
        if (account == null) {
            post(() -> callback.onError("No user is signed in."));
            return;
        }
        if (newPassword.length() < MIN_PASSWORD_LENGTH) {
            // Mirrors Firebase's ERROR_WEAK_PASSWORD.
            post(() -> callback.onError("The new password must be at least "
                    + MIN_PASSWORD_LENGTH + " characters."));
            return;
        }
        // Firebase flow: reauthenticate first, then updatePassword.
        reauthenticate(oldPassword, new User.AuthCallback() {
            @Override
            public void onSuccess() {
                account.password = newPassword;
                post(() -> callback.onSuccess("Password updated."));
            }

            @Override
            public void onError(@NonNull String message) {
                post(() -> callback.onError(message));
            }
        });
    }

    @Override
    public void changeEmail(@NonNull String password, @NonNull String newEmail,
                            @NonNull MessageCallback callback) {
        StubAccount account = current();
        if (account == null) {
            post(() -> callback.onError("No user is signed in."));
            return;
        }
        String email = newEmail.trim().toLowerCase(Locale.ROOT);
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            post(() -> callback.onError("Please enter a valid email address."));
            return;
        }
        for (StubAccount other : accountsByUid.values()) {
            if (other != account && other.email.equalsIgnoreCase(email)) {
                // Mirrors Firebase's ERROR_EMAIL_ALREADY_IN_USE.
                post(() -> callback.onError("That email address is already in use."));
                return;
            }
        }
        // Firebase flow: reauthenticate first, then updateEmail. If updateEmail
        // is rejected by the project settings, the real implementation falls
        // back to verifyBeforeUpdateEmail(newEmail) - see AuthService javadoc.
        reauthenticate(password, new User.AuthCallback() {
            @Override
            public void onSuccess() {
                account.email = email;
                post(() -> callback.onSuccess("Email updated to " + email + "."
                        + " (Real Firebase may instead send a confirmation link"
                        + " to the new address before the change applies.)"));
            }

            @Override
            public void onError(@NonNull String message) {
                post(() -> callback.onError(message));
            }
        });
    }

    @Override
    public void signOut() {
        currentUid = null;
    }

    /**
     * DEV ONLY (S4): signs in as one of the two stub test accounts so the
     * buyer and admin flows can both be demoed before J's login exists.
     * Returns false when the email/password match neither account.
     * TODO(J - S2): delete together with this class.
     */
    public boolean signInForDev(@NonNull String email, @NonNull String password) {
        for (StubAccount account : accountsByUid.values()) {
            if (account.email.equalsIgnoreCase(email.trim()) && account.password.equals(password)) {
                currentUid = account.uid;
                return true;
            }
        }
        return false;
    }

    /** Delivers callbacks on the main thread, like the Firebase SDK does. */
    private void post(@NonNull Runnable runnable) {
        mainHandler.post(runnable);
    }
}
