package com.example.tibimarche.Services;

import androidx.annotation.NonNull;

import com.example.tibimarche.models.Currency;
import com.example.tibimarche.models.User;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Real {@link UserRepository} on Realtime Database users/{uid}/currency (replaces StubUserRepository).
 * Same field and format as the website: the enum name ("USD"). Writes only that one field, so the
 * user's role is never touched.
 *
 * getCurrency() must answer right away, so the value is cached: {@link #preload} reads it once after
 * login (BuyerHomeActivity calls it), and saveCurrency updates the cache.
 */
public class RealtimeUserRepository implements UserRepository {

    private final DatabaseReference users = FirebaseDatabase.getInstance().getReference("users");
    private final Map<String, Currency> cache = new ConcurrentHashMap<>();

    @Override
    public void saveCurrency(@NonNull String uid, @NonNull Currency currency,
                             @NonNull User.AuthCallback callback) {
        users.child(uid).child("currency").setValue(currency.name())
                .addOnSuccessListener(v -> {
                    cache.put(uid, currency);
                    callback.onSuccess();
                })
                .addOnFailureListener(e -> callback.onError("Couldn't save your currency. Try again."));
    }

    @NonNull
    @Override
    public Currency getCurrency(@NonNull String uid) {
        Currency saved = cache.get(uid);
        return saved == null ? Currency.CAD : saved;
    }

    @Override
    public void preload(@NonNull String uid) {
        users.child(uid).child("currency").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                String stored = snapshot.getValue(String.class);
                cache.put(uid, parse(stored));
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                // Keep CAD; the Account screen still works.
            }
        });
    }

    @Override
    public void syncEmail(@NonNull String uid, @androidx.annotation.Nullable String authEmail) {
        if (authEmail == null || authEmail.trim().isEmpty()) {
            return;
        }
        String current = authEmail.trim().toLowerCase(Locale.ROOT);
        DatabaseReference emailRef = users.child(uid).child("email");
        emailRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                String stored = snapshot.getValue(String.class);
                // Writes only the email field, so the role and currency are never touched.
                if (stored == null || !stored.trim().toLowerCase(Locale.ROOT).equals(current)) {
                    emailRef.setValue(current);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                // Try again on the next start.
            }
        });
    }

    @NonNull
    private static Currency parse(String stored) {
        if (stored == null) {
            return Currency.CAD;
        }
        try {
            return Currency.valueOf(stored.trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return Currency.CAD;
        }
    }
}
