package com.example.tibimarche.Services;

import android.util.Patterns;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.tibimarche.data.SessionManager;
import com.example.tibimarche.models.Role;
import com.example.tibimarche.models.User;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.auth.FirebaseUser;

import java.util.Locale;

/**
 * Real {@link AuthService} on Firebase Authentication (replaces StubAuthService, 2026-12-02).
 *
 * Built on J's login: J's MainActivity signs in with data/UserRepository and stores the profile
 * (with its role) in data/SessionManager. This class reads the role from there, so isAdmin() never
 * waits on the database. Nothing of J's is changed.
 */
public class FirebaseAuthService implements AuthService {

    private static final int MIN_PASSWORD_LENGTH = 6;

    @Nullable
    private FirebaseUser user() {
        return FirebaseAuth.getInstance().getCurrentUser();
    }

    @Override
    public boolean isLoggedIn() {
        return user() != null;
    }

    @Nullable
    @Override
    public String getCurrentUid() {
        FirebaseUser user = user();
        return user == null ? null : user.getUid();
    }

    @Nullable
    @Override
    public String getCurrentEmail() {
        FirebaseUser user = user();
        return user == null ? null : user.getEmail();
    }

    @Override
    public boolean isAdmin() {
        User profile = SessionManager.getInstance().getCurrentUser();
        return isLoggedIn() && profile != null && profile.getRole() == Role.ADMIN;
    }

    @Override
    public void reauthenticate(@NonNull String password, @NonNull User.AuthCallback callback) {
        FirebaseUser user = user();
        if (user == null || user.getEmail() == null) {
            callback.onError("No user is signed in.");
            return;
        }
        user.reauthenticate(EmailAuthProvider.getCredential(user.getEmail(), password))
                .addOnSuccessListener(v -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onError(messageFor(e)));
    }

    @Override
    public void changePassword(@NonNull String oldPassword, @NonNull String newPassword,
                               @NonNull MessageCallback callback) {
        if (newPassword.length() < MIN_PASSWORD_LENGTH) {
            callback.onError("The new password must be at least " + MIN_PASSWORD_LENGTH + " characters.");
            return;
        }
        reauthenticate(oldPassword, new User.AuthCallback() {
            @Override
            public void onSuccess() {
                FirebaseUser user = user();
                if (user == null) {
                    callback.onError("No user is signed in.");
                    return;
                }
                user.updatePassword(newPassword)
                        .addOnSuccessListener(v -> callback.onSuccess("Password updated."))
                        .addOnFailureListener(e -> callback.onError(messageFor(e)));
            }

            @Override
            public void onError(@NonNull String message) {
                callback.onError(message);
            }
        });
    }

    /**
     * Newer Firebase projects refuse a direct email change, so this always uses the verify-first flow:
     * a link goes to the new address and the email only changes after it is clicked.
     * users/{uid}/email is synced on the next start (BuyerHomeActivity -> UserRepository.syncEmail), because the
     * change only applies after the link is clicked.
     */
    @Override
    public void changeEmail(@NonNull String password, @NonNull String newEmail,
                            @NonNull MessageCallback callback) {
        String email = newEmail.trim().toLowerCase(Locale.ROOT);
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            callback.onError("Please enter a valid email address.");
            return;
        }
        reauthenticate(password, new User.AuthCallback() {
            @Override
            public void onSuccess() {
                FirebaseUser user = user();
                if (user == null) {
                    callback.onError("No user is signed in.");
                    return;
                }
                user.verifyBeforeUpdateEmail(email)
                        .addOnSuccessListener(v -> callback.onSuccess("We sent a confirmation link to "
                                + email + ". Your email changes after you confirm it."))
                        // Here an "invalid credentials" error means the new address was refused.
                        .addOnFailureListener(e -> callback.onError(e instanceof FirebaseAuthInvalidCredentialsException
                                ? "Please enter a valid email address."
                                : messageFor(e)));
            }

            @Override
            public void onError(@NonNull String message) {
                callback.onError(message);
            }
        });
    }

    @Override
    public void reloadUser(@NonNull Runnable done) {
        FirebaseUser user = user();
        if (user == null) {
            done.run();
            return;
        }
        // Fails (and keeps the old values) when the email change revoked this session; the next login syncs instead.
        user.reload().addOnCompleteListener(task -> done.run());
    }

    @Override
    public void signOut() {
        FirebaseAuth.getInstance().signOut();
        SessionManager.getInstance().logout();
    }

    /** Friendly messages; never shows Firebase's raw text. */
    @NonNull
    static String messageFor(@NonNull Exception e) {
        if (e instanceof FirebaseAuthWeakPasswordException) {
            return "The new password must be at least " + MIN_PASSWORD_LENGTH + " characters.";
        }
        if (e instanceof FirebaseAuthInvalidCredentialsException) {
            return "The current password is incorrect.";
        }
        if (e instanceof FirebaseAuthUserCollisionException) {
            return "That email address is already in use.";
        }
        if (e instanceof FirebaseAuthRecentLoginRequiredException) {
            return "Please log out and log in again, then try once more.";
        }
        if (e instanceof FirebaseTooManyRequestsException) {
            return "Too many attempts. Try again later.";
        }
        if (e instanceof FirebaseNetworkException) {
            return "No internet connection. Try again.";
        }
        return "Something went wrong. Try again.";
    }
}
