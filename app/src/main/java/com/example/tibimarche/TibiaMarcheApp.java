package com.example.tibimarche;

import android.app.Application;

import com.example.tibimarche.ui.account.DisplayModePrefs;

/**
 * S4: app-wide start-up. Registered in AndroidManifest.xml (android:name).
 * Applies the saved display mode before the first screen opens.
 */
public class TibiaMarcheApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        DisplayModePrefs.apply(this);
    }
}
