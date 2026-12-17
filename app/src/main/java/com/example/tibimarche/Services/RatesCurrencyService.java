package com.example.tibimarche.Services;

import android.util.Log;

import androidx.annotation.NonNull;

import com.example.tibimarche.models.Currency;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Real {@link CurrencyService} (replaces StubCurrencyService, 2026-12-02).
 *
 * Reads exchangeRates/latest, which the web app's background service writes:
 *   { base: "CAD", date, rates: { USD, MXN, BRL, EUR }, fetchedAt }
 * Android never calls Frankfurter itself. Listens for changes, so new rates arrive without a restart.
 * Until rates have loaded, conversions show CAD with a note instead of a wrong number.
 */
public class RatesCurrencyService implements CurrencyService {

    private static final String TAG = "RatesCurrencyService";
    private static final String PATH = "exchangeRates/latest";

    private volatile boolean ready = false;
    private final CopyOnWriteArrayList<Runnable> listeners = new CopyOnWriteArrayList<>();

    public RatesCurrencyService() {
        FirebaseDatabase.getInstance().getReference(PATH).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Map<Currency, Double> rates = new EnumMap<>(Currency.class);
                DataSnapshot stored = snapshot.child("rates");
                for (Currency currency : Currency.values()) {
                    if (currency == Currency.CAD) {
                        continue;
                    }
                    Object value = stored.child(currency.name()).getValue();
                    if (value instanceof Number && ((Number) value).doubleValue() > 0) {
                        rates.put(currency, ((Number) value).doubleValue());
                    }
                }
                if (rates.size() == Currency.values().length - 1) {
                    Currency.setRates(rates);
                    ready = true;
                    for (Runnable listener : listeners) {
                        listener.run();
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.w(TAG, "Could not read exchange rates: " + error.getMessage());
            }
        });
    }

    @Override
    public void addRatesListener(@NonNull Runnable listener) {
        listeners.addIfAbsent(listener);
    }

    @Override
    public void removeRatesListener(@NonNull Runnable listener) {
        listeners.remove(listener);
    }

    /** True once real rates have loaded. */
    public boolean isReady() {
        return ready;
    }

    @Override
    public double convertFromCAD(double amountCAD, @NonNull Currency target) {
        if (target == Currency.CAD || !ready) {
            return amountCAD;
        }
        return target.convertFromCAD(amountCAD);
    }

    @NonNull
    @Override
    public String formatConverted(double amountCAD, @NonNull Currency target) {
        if (target != Currency.CAD && !ready) {
            return String.format(Locale.CANADA, "%.2f CAD (exchange rates unavailable)", amountCAD);
        }
        return String.format(Locale.CANADA, "%.2f %s", convertFromCAD(amountCAD, target), target.name());
    }
}
