package com.example.tibimarche.Services;

import android.util.Log;

import androidx.annotation.NonNull;

import com.example.tibimarche.BuildConfig;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Calls the web server's /api endpoints with the signed-in user's Firebase ID token (the website's W15 check
 * reads uid and role from it). The server address is BuildConfig.WEB_BASE_URL (see app/build.gradle.kts).
 *
 * Only one call so far: after Add Item saves, ask the server to send the "your item is listed" emails for the
 * requests that match the new item (the email account only exists on the server). It is best effort: the item is
 * already saved, so a failure is only logged.
 */
public final class WebApiClient {

    private static final String TAG = "WebApiClient";
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();

    private WebApiClient() {
    }

    /** POST /api/items/{itemId}/notify-requests. Never throws; the result is only written to the log. */
    public static void notifyRequests(@NonNull String itemId) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            return;
        }
        user.getIdToken(false).addOnSuccessListener(result -> {
            String token = result.getToken();
            if (token == null) {
                return;
            }
            EXECUTOR.execute(() -> post("/api/items/" + itemId + "/notify-requests", token));
        }).addOnFailureListener(e -> Log.w(TAG, "No ID token, request emails not triggered", e));
    }

    private static void post(@NonNull String path, @NonNull String idToken) {
        HttpURLConnection connection = null;
        try {
            URL url = new URL(BuildConfig.WEB_BASE_URL.replaceAll("/+$", "") + path);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(8000);
            connection.setReadTimeout(20000);
            connection.setRequestProperty("Authorization", "Bearer " + idToken);
            connection.setDoOutput(false);
            int code = connection.getResponseCode();
            Log.i(TAG, "POST " + path + " -> " + code);
        } catch (Exception e) {
            Log.w(TAG, "POST " + path + " failed (is the web app running and WEB_BASE_URL right?)", e);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }
}
