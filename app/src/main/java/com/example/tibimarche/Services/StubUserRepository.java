package com.example.tibimarche.Services;

import androidx.annotation.NonNull;

import com.example.tibimarche.models.Currency;
import com.example.tibimarche.models.User;

import java.util.HashMap;
import java.util.Map;

/**
 * ===================== STUB - NOT REAL PERSISTENCE =====================
 * In-memory stand-in for the Firestore users/{uid} document, so the S3
 * currency dropdown can "save right away" before J's S1 Firestore work lands.
 * Data is lost when the app process dies - that is expected for a stub.
 *
 * TODO(J - S1): delete this class and register a Firestore-backed
 * UserRepository in {@link ServiceLocator}.
 * =======================================================================
 */
public class StubUserRepository implements UserRepository {

    private final Map<String, Currency> currencyByUid = new HashMap<>();

    @Override
    public void saveCurrency(@NonNull String uid, @NonNull Currency currency,
                             @NonNull User.AuthCallback callback) {
        currencyByUid.put(uid, currency);
        // Real implementation: Firestore update of users/{uid}.currency,
        // success/failure delivered from the task listeners.
        callback.onSuccess();
    }

    @NonNull
    @Override
    public Currency getCurrency(@NonNull String uid) {
        Currency saved = currencyByUid.get(uid);
        return saved == null ? Currency.CAD : saved;
    }
}
