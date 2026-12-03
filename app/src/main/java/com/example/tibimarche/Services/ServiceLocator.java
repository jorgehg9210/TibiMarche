package com.example.tibimarche.Services;

import androidx.annotation.NonNull;

/**
 * Single place the app gets its services from.
 *
 * 2026-12-02: the stubs are swapped for the real services:
 *   auth()     -> FirebaseAuthService      (Firebase Auth; role from J's SessionManager)
 *   users()    -> RealtimeUserRepository   (users/{uid}/currency)
 *   currency() -> RatesCurrencyService     (exchangeRates/latest, written by the web app)
 * The Stub* classes are no longer used. TODO(B): delete them once the real services are tested.
 */
public final class ServiceLocator {

    private static AuthService authService;
    private static UserRepository userRepository;
    private static CurrencyService currencyService;

    private ServiceLocator() {
    }

    @NonNull
    public static synchronized AuthService auth() {
        if (authService == null) {
            authService = new FirebaseAuthService();
        }
        return authService;
    }

    @NonNull
    public static synchronized UserRepository users() {
        if (userRepository == null) {
            userRepository = new RealtimeUserRepository();
        }
        return userRepository;
    }

    @NonNull
    public static synchronized CurrencyService currency() {
        if (currencyService == null) {
            currencyService = new RatesCurrencyService();
        }
        return currencyService;
    }
}
