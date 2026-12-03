package com.example.tibimarche.Services;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

/**
 * settings/goldRate: CAD per 1,000,000 gold, a plain number. Same path and format as the website.
 * TODO(J): J's Add Item calculator reads the same value.
 */
public final class SettingsRepository {

    public interface GoldRateListener {
        /** rate is null when it has not been set yet. */
        void onGoldRate(@Nullable Double rate);
        void onError(@NonNull String message);
    }

    public interface ResultCallback {
        void onDone(boolean ok, @NonNull String message);
    }

    private final DatabaseReference goldRate = FirebaseDatabase.getInstance().getReference("settings/goldRate");

    @NonNull
    public ValueEventListener listenGoldRate(@NonNull GoldRateListener listener) {
        ValueEventListener valueListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Object value = snapshot.getValue();
                listener.onGoldRate(value instanceof Number ? ((Number) value).doubleValue() : null);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                listener.onError("Could not load the gold rate. Check your connection.");
            }
        };
        goldRate.addValueEventListener(valueListener);
        return valueListener;
    }

    public void stopListening(@Nullable ValueEventListener listener) {
        if (listener != null) {
            goldRate.removeEventListener(listener);
        }
    }

    public void setGoldRate(double rate, @NonNull ResultCallback callback) {
        double rounded = Math.round(rate * 100.0) / 100.0;
        goldRate.setValue(rounded)
                .addOnSuccessListener(v -> callback.onDone(true,
                        String.format(java.util.Locale.CANADA, "Gold rate saved: %.2f CAD per 1,000,000 gold.", rounded)))
                .addOnFailureListener(e -> callback.onDone(false, "Could not save the gold rate. Check your connection."));
    }
}
