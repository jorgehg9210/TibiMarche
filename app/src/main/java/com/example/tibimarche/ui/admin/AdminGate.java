package com.example.tibimarche.ui.admin;

import android.app.Activity;
import android.content.Intent;

import androidx.annotation.NonNull;

import com.example.tibimarche.MainActivity;
import com.example.tibimarche.Services.ServiceLocator;

/** Admin screens are for admins only. Same check as AdminComingSoonActivity. */
public final class AdminGate {

    private AdminGate() {
    }

    /** True when the signed-in user is an admin; otherwise opens the login screen and finishes. */
    public static boolean check(@NonNull Activity activity) {
        if (ServiceLocator.auth().isAdmin()) {
            return true;
        }
        Intent intent = new Intent(activity, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        activity.startActivity(intent);
        activity.finish();
        return false;
    }
}
