package com.example.tibimarche.Services;

import androidx.annotation.NonNull;

import com.example.tibimarche.models.Currency;

/**
 * Currency conversion boundary (A4).
 *
 * {@link RatesCurrencyService} is the real implementation: it only reads the rates the web app stores
 * in exchangeRates/latest (Android never calls Frankfurter). Screens call only the methods below.
 */
public interface CurrencyService {

    /** Converts an amount in CAD into the target currency using the stored rates. */
    double convertFromCAD(double amountCAD, @NonNull Currency target);

    /**
     * Formats a converted amount for display, e.g. "14.52 USD".
     * CAD formats as "10.00 CAD".
     */
    @NonNull String formatConverted(double amountCAD, @NonNull Currency target);

    /** Runs on the main thread each time new rates arrive, so a screen can redraw its prices. */
    default void addRatesListener(@NonNull Runnable listener) {
    }

    default void removeRatesListener(@NonNull Runnable listener) {
    }
}
