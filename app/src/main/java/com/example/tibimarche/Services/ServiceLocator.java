package com.example.tibimarche.Services;

import androidx.annotation.NonNull;

/**
 * Single place the app gets its services from.
 *
 * While the Firebase work (J - S1/S2) and the Frankfurter work (B - S2) are
 * not merged, every service here is an in-memory stub. Swapping a stub for the
 * real implementation happens HERE and nowhere else:
 *
 *   authService     = new FirebaseAuthService();      // J - S1/S2
 *   userRepository  = new FirestoreUserRepository();  // J - S1
 *   currencyService = new FrankfurterCurrencyService(); // B - S2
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
            authService = new StubAuthService();
        }
        return authService;
    }

    @NonNull
    public static synchronized UserRepository users() {
        if (userRepository == null) {
            userRepository = new StubUserRepository();
        }
        return userRepository;
    }

    @NonNull
    public static synchronized CurrencyService currency() {
        if (currencyService == null) {
            currencyService = new StubCurrencyService();
        }
        return currencyService;
    }
}
