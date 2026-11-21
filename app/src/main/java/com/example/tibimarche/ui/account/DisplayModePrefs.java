package com.example.tibimarche.ui.account;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatDelegate;

/**
 * S4: the buyer's display mode (System / Light / Dark), saved on the phone.
 * Applied at app start by TibiaMarcheApp and changed from BuyerAccountSheet.
 */
public final class DisplayModePrefs {

    private static final String PREFS = "tm_display";
    private static final String KEY_NIGHT_MODE = "night_mode";

    private DisplayModePrefs() {
    }

    /** One of AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM (default), _NO or _YES. */
    public static int get(@NonNull Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getInt(KEY_NIGHT_MODE, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    }

    /** Saves the mode and applies it right away (open screens are recreated). */
    public static void set(@NonNull Context context, int mode) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putInt(KEY_NIGHT_MODE, mode).apply();
        AppCompatDelegate.setDefaultNightMode(mode);
    }

    /** Applies the saved mode; call once when the app starts. */
    public static void apply(@NonNull Context context) {
        AppCompatDelegate.setDefaultNightMode(get(context));
    }
}
