package com.example.tibimarche.Services;

import androidx.annotation.NonNull;

import com.example.tibimarche.models.Currency;
import com.example.tibimarche.models.User;

/**
 * S3 [Android] Account page - profile data boundary (users/{uid} document).
 *
 * TODO(J - S1 "[Both] Firebase project, Auth, Firestore rules and data model"):
 * replace {@link StubUserRepository} with a Firestore implementation:
 *   - saveCurrency -> db.collection("users").document(uid).update("currency", currency.name())
 *   - getCurrency  -> read users/{uid}.currency (listen or one-shot get)
 * No other file should need to change.
 */
public interface UserRepository {

    /** Persists the buyer's chosen currency to users/{uid}.currency right away. */
    void saveCurrency(@NonNull String uid, @NonNull Currency currency,
                      @NonNull User.AuthCallback callback);

    /** Last saved currency for this user (CAD when nothing is saved yet). */
    @NonNull Currency getCurrency(@NonNull String uid);

    /**
     * A7: copies the signed-in email to users/{uid}/email when it differs (after the buyer confirmed an
     * email change). Does nothing when they match; failures are ignored and retried on the next start.
     */
    default void syncEmail(@NonNull String uid, @androidx.annotation.Nullable String authEmail) {
    }

    /** Loads the saved currency into memory so getCurrency() can answer right away. Call after login. */
    default void preload(@NonNull String uid) {
    }
}
