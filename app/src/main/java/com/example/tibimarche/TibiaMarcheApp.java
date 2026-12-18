package com.example.tibimarche;

import android.app.Application;

import com.example.tibimarche.data.ItemCatalog;
import com.example.tibimarche.ui.account.DisplayModePrefs;
import com.google.firebase.database.DatabaseException;
import com.google.firebase.database.FirebaseDatabase;

/**
 * S4: app-wide start-up. Registered in AndroidManifest.xml (android:name).
 * Applies the saved display mode before the first screen opens.
 */
public class TibiaMarcheApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        DisplayModePrefs.apply(this);

        // Keep an offline copy of the Realtime Database (decided 2026-11-21). Must run before any other
        // database call, so it lives here, before the first screen.
        try {
            FirebaseDatabase.getInstance().setPersistenceEnabled(true);
        } catch (DatabaseException alreadyInUse) {
            // Already enabled or the database was used first: nothing to do.
        }

        // Read the item catalog (assets/items.json) once, so every screen and static code such as
        // ItemNameList can use it without reading the file again.
        ItemCatalog.load(this);
    }
}
