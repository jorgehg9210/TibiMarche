package com.example.tibimarche.Services;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.tibimarche.BuildConfig;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Calls the web server's /api endpoints with the signed-in user's Firebase ID token (the website's W15 check
 * reads uid and role from it). The server address is BuildConfig.WEB_BASE_URL (see app/build.gradle.kts).
 *
 * Calls:
 *  - notifyRequests: after Add Item saves, ask the server to send the "your item is listed" emails (best effort,
 *    only logged).
 *  - startMaintenance, stopMaintenance: the admin Maintenance screen (W22).
 *  - checkout, cancelOrder, deliverOrder, createPaymentIntent: the order actions. The app never changes an order or
 *    an item itself; the website does it and the screens see the change in Firebase.
 *
 * The network work runs on a background thread (EXECUTOR); the answer comes back to the screen on the main
 * thread through an {@link ApiCallback}, so the screen can change its views directly.
 */
public final class WebApiClient {

    private static final String TAG = "WebApiClient";
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();

    /** Runs code on the main (UI) thread. */
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    /** The answer of an order call, always on the main thread. */
    public interface ApiCallback {
        /** 2xx: the server's JSON answer (empty object if it sent nothing). */
        void onSuccess(@NonNull JSONObject response);

        /**
         * Any problem. message = text to show the buyer (the server's "error" when it sent one).
         * errorBody = the server's JSON answer (for checkout it can have characterErrors and unavailableItems),
         * or null when the server could not be reached.
         */
        void onError(@NonNull String message, @Nullable JSONObject errorBody);
    }

    private WebApiClient() {
    }

    // ===================== Order calls =====================

    /**
     * POST /api/orders/checkout  body { itemKeys: [3, 7], characters: { "Antica": "Bubble" }, currency: "USD" }.
     * Success: the new order (orderId, status PendingPayment, expiresAt...).
     * 400/409: { error, unavailableItems: [names], characterErrors: { server: message } }.
     */
    public static void checkout(@NonNull List<String> itemKeys, @NonNull Map<String, String> characters,
                                @NonNull String currency, @NonNull ApiCallback callback) {
        JSONObject body = new JSONObject();
        try {
            // The server wants the item keys as numbers.
            JSONArray keys = new JSONArray();
            for (String key : itemKeys) {
                keys.put(Integer.parseInt(key));
            }
            JSONObject names = new JSONObject();
            for (Map.Entry<String, String> entry : characters.entrySet()) {
                names.put(entry.getKey(), entry.getValue());
            }
            body.put("itemKeys", keys);
            body.put("characters", names);
            body.put("currency", currency);
        } catch (JSONException | NumberFormatException e) {
            callback.onError("Could not prepare the order.", null);
            return;
        }
        sendJson("/api/orders/checkout", body, callback);
    }

    /** POST /api/orders/{id}/cancel (the buyer who owns the order). */
    public static void cancelOrder(int orderId, @NonNull ApiCallback callback) {
        sendJson("/api/orders/" + orderId + "/cancel", null, callback);
    }

    /** POST /api/orders/{id}/deliver (admins). */
    public static void deliverOrder(int orderId, @NonNull ApiCallback callback) {
        sendJson("/api/orders/" + orderId + "/deliver", null, callback);
    }

    /**
     * POST /api/orders/{id}/payment-intent (the buyer who owns the order). The website makes the Stripe PaymentIntent
     * from the ORDER's total and currency (the app never sends an amount) and answers
     * { clientSecret, publishableKey }. The app shows Stripe's PaymentSheet with them; the order is marked Paid by
     * the website's Stripe webhook, never by the app.
     */
    public static void createPaymentIntent(int orderId, @NonNull ApiCallback callback) {
        sendJson("/api/orders/" + orderId + "/payment-intent", null, callback);
    }

    /**
     * POST /api/maintenance/start (admins): starts an emergency maintenance (a 5-minute countdown first).
     * Success: { message }. 400: { error }.
     */
    public static void startMaintenance(@NonNull ApiCallback callback) {
        sendJson("/api/maintenance/start", null, callback);
    }

    /** POST /api/maintenance/stop (admins): stops the maintenance that is planned or running. */
    public static void stopMaintenance(@NonNull ApiCallback callback) {
        sendJson("/api/maintenance/stop", null, callback);
    }

    /**
     * Gets the user's ID token, then sends the POST on the background thread and gives the answer
     * back on the main thread. body can be null (the call sends no JSON).
     */
    private static void sendJson(@NonNull String path, @Nullable JSONObject body, @NonNull ApiCallback callback) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            callback.onError("Please log in again.", null);
            return;
        }
        user.getIdToken(false).addOnSuccessListener(result -> {
            String token = result.getToken();
            if (token == null) {
                callback.onError("Please log in again.", null);
                return;
            }
            // Network work is not allowed on the main thread.
            EXECUTOR.execute(() -> postJson(path, body, token, callback));
        }).addOnFailureListener(e -> callback.onError("Please log in again.", null));
    }

    /** Runs on the background thread. Sends the request, reads the answer, then calls back on the main thread. */
    private static void postJson(String path, @Nullable JSONObject body, String idToken, ApiCallback callback) {
        HttpURLConnection connection = null;
        try {
            URL url = new URL(BuildConfig.WEB_BASE_URL.replaceAll("/+$", "") + path);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(8000);
            connection.setReadTimeout(30000);   // checkout asks TibiaData about the characters: it can be slow
            connection.setRequestProperty("Authorization", "Bearer " + idToken);
            connection.setRequestProperty("Accept", "application/json");

            // Write the JSON body ("{}" when there is none, so the server always gets valid JSON).
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            byte[] bytes = (body == null ? "{}" : body.toString()).getBytes(StandardCharsets.UTF_8);
            try (OutputStream out = connection.getOutputStream()) {
                out.write(bytes);
            }

            int code = connection.getResponseCode();
            String text = readAll(code < 400 ? connection.getInputStream() : connection.getErrorStream());
            JSONObject json = parse(text);
            Log.i(TAG, "POST " + path + " -> " + code);

            if (code >= 200 && code < 300) {
                MAIN.post(() -> callback.onSuccess(json == null ? new JSONObject() : json));
            } else {
                String message = errorMessage(code, json);
                MAIN.post(() -> callback.onError(message, json));
            }
        } catch (Exception e) {
            Log.w(TAG, "POST " + path + " failed (is the web app running and WEB_BASE_URL right?)", e);
            MAIN.post(() -> callback.onError("Could not reach the website. Check your connection and try again.", null));
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    /** The text to show for an error answer: the server's "error" field, or a message for the code. */
    private static String errorMessage(int code, @Nullable JSONObject json) {
        if (json != null && !json.optString("error").isEmpty()) {
            return json.optString("error");
        }
        if (code == 401) {
            return "Please log in again.";
        }
        if (code == 403) {
            return "You are not allowed to do that.";
        }
        if (code == 404) {
            return "Not found.";
        }
        return "Something went wrong (error " + code + "). Try again.";
    }

    /** Reads the whole answer as text ("" if there is none). */
    private static String readAll(@Nullable InputStream stream) throws java.io.IOException {
        if (stream == null) {
            return "";
        }
        StringBuilder text = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                text.append(line);
            }
        }
        return text.toString();
    }

    /** The answer as a JSON object, or null when it is empty or not JSON. */
    @Nullable
    private static JSONObject parse(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        try {
            return new JSONObject(text);
        } catch (JSONException e) {
            return null;
        }
    }

    // ===================== Request emails (unchanged) =====================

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
