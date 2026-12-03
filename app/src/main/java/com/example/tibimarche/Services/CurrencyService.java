package com.example.tibimarche.Services;

import androidx.annotation.NonNull;

import com.example.tibimarche.models.Currency;

/**
 * S3 [Android] Account page - currency conversion boundary.
 *
 * TODO(B - S2 "[Android] Currency conversion with Frankfurter API"): replace
 * {@link StubCurrencyService} with the real service that fetches CAD-based
 * rates from the Frankfurter API, stores them (Currency.setRates + Firestore
 * cache per the UML ExchangeRate/ExchangeRateService design), and refreshes on
 * the Admin's manual request. The Account screen only calls the two methods
 * below, so it will not need to change.
 */
public interface CurrencyService {

    /** Converts an amount in CAD into the target currency using the stored rates. */
    double convertFromCAD(double amountCAD, @NonNull Currency target);

    /**
     * Formats a converted amount for display, e.g. "14.52 USD".
     * CAD formats as "10.00 CAD".
     */
    @NonNull String formatConverted(double amountCAD, @NonNull Currency target);
}
