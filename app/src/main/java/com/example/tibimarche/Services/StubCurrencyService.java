package com.example.tibimarche.Services;

import androidx.annotation.NonNull;

import com.example.tibimarche.models.Currency;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

/**
 * ===================== STUB - PLACEHOLDER RATES =====================
 * Stand-in for the S2 Frankfurter currency service. Seeds the Currency enum
 * with FAKE, hardcoded rates so the Account screen can show an example
 * converted price. The numbers are roughly realistic but must never ship.
 *
 * TODO(B - S2 "[Android] Currency conversion with Frankfurter API"):
 * delete this class, fetch real CAD-based rates from
 * https://api.frankfurter.dev/v1/latest?base=CAD, store them via
 * Currency.setRates(...), and register the real service in ServiceLocator.
 * ====================================================================
 */
public class StubCurrencyService implements CurrencyService {

    public StubCurrencyService() {
        // PLACEHOLDER rates: how much of each currency equals 1 CAD.
        Map<Currency, Double> placeholderRates = new EnumMap<>(Currency.class);
        placeholderRates.put(Currency.USD, 0.72);
        placeholderRates.put(Currency.MXN, 13.20);
        placeholderRates.put(Currency.BRL, 3.90);
        placeholderRates.put(Currency.EUR, 0.62);
        Currency.setRates(placeholderRates);
    }

    @Override
    public double convertFromCAD(double amountCAD, @NonNull Currency target) {
        return target.convertFromCAD(amountCAD);
    }

    @NonNull
    @Override
    public String formatConverted(double amountCAD, @NonNull Currency target) {
        return String.format(Locale.CANADA, "%.2f %s",
                convertFromCAD(amountCAD, target), target.name());
    }
}
