package com.example.tibimarche.Services;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.tibimarche.models.User;

/**
 * S3 [Android] Account page - authentication boundary.
 *
 * STUB-FIRST DESIGN: the Account screen talks only to this interface.
 * {@link StubAuthService} is the temporary in-memory implementation.
 *
 * TODO(J - S1 "[Both] Firebase project, Auth, Firestore rules and data model",
 *      J - S2 "[Android] Auth: register, login, logout, login gate"):
 * replace StubAuthService with a FirebaseAuthService that implements this
 * interface using com.google.firebase.auth.FirebaseAuth:
 *   - reauthenticate(...)   -> FirebaseUser.reauthenticate(EmailAuthProvider.getCredential(email, password))
 *   - changePassword(...)   -> reauthenticate, then FirebaseUser.updatePassword(newPassword)
 *   - changeEmail(...)      -> reauthenticate, then FirebaseUser.updateEmail(newEmail);
 *                              if updateEmail is rejected (operation-not-allowed on newer
 *                              Firebase projects), fall back to
 *                              FirebaseUser.verifyBeforeUpdateEmail(newEmail), which emails a
 *                              confirmation link to the NEW address before the change applies.
 *   - signOut()             -> FirebaseAuth.getInstance().signOut()
 * No other file should need to change.
 */
public interface AuthService {

    /** Result callback that also carries a human-readable success message. */
    interface MessageCallback {
        void onSuccess(@NonNull String message);
        void onError(@NonNull String message);
    }

    /** True when a user is signed in. */
    boolean isLoggedIn();

    /** Firebase Authentication UID of the signed-in user, or null. */
    @Nullable String getCurrentUid();

    /** Email of the signed-in user, or null. */
    @Nullable String getCurrentEmail();

    /**
     * True when the signed-in user is the Admin.
     * TODO(J - S1): decide the real mechanism (custom claim or an admins collection)
     * and read it here. The stub just flags its admin test account.
     */
    boolean isAdmin();

    /** Checks the user's current password (Firebase requires this before sensitive changes). */
    void reauthenticate(@NonNull String password, @NonNull User.AuthCallback callback);

    /** Re-authenticates with oldPassword, then updates the password. */
    void changePassword(@NonNull String oldPassword, @NonNull String newPassword,
                        @NonNull MessageCallback callback);

    /**
     * Re-authenticates with the current password, then updates the email.
     * The success message says whether the change applied immediately or a
     * verification email was sent to the new address (verifyBeforeUpdateEmail path).
     */
    void changeEmail(@NonNull String password, @NonNull String newEmail,
                     @NonNull MessageCallback callback);

    /** Signs the user out. */
    void signOut();

    /**
     * Refreshes the signed-in user from Firebase, so getCurrentEmail() shows an email changed through
     * the confirmation link (A7). done runs either way; on a failure the old values stay.
     */
    default void reloadUser(@NonNull Runnable done) {
        done.run();
    }
}
