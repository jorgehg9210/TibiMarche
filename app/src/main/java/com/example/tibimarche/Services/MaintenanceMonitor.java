package com.example.tibimarche.Services;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * W22 (Android): knows whether the store is in maintenance. It listens to maintenance/current in the Realtime
 * Database, which the WEBSITE writes (kind, warningAt, startsAt, endsAt, startedBy; Unix milliseconds, UTC) and
 * which is empty when there is no maintenance. The app never writes it: starting and stopping go through the
 * website (WebApiClient.startMaintenance / stopMaintenance).
 *
 * The phase is worked out from the clock, the same way as the website (MaintenanceStatus.Compute):
 *   now before startsAt                    WARNING (countdown banner; buyers can still pay)
 *   startsAt until endsAt (null = manual)  ACTIVE  (buyers see the maintenance screen)
 * The clock is the Firebase server clock (.info/serverTimeOffset), so a wrong phone clock does not matter.
 *
 * The database rules must let signed-in users read maintenance (see the project Todo), so the listener
 * is attached when a user signs in and removed when they sign out.
 */
public final class MaintenanceMonitor {

    private static final String TAG = "MaintenanceMonitor";
    private static final MaintenanceMonitor INSTANCE = new MaintenanceMonitor();

    public enum Phase { NONE, WARNING, ACTIVE }

    /** A picture of the maintenance at one moment. */
    public static final class State {
        public final Phase phase;
        public final boolean manual;
        public final long startsAt;
        /** Null for a manual maintenance (an admin stops it) or when there is none. */
        @Nullable
        public final Long endsAt;
        public final long nowMs;

        State(Phase phase, boolean manual, long startsAt, @Nullable Long endsAt, long nowMs) {
            this.phase = phase;
            this.manual = manual;
            this.startsAt = startsAt;
            this.endsAt = endsAt;
            this.nowMs = nowMs;
        }
    }

    /** Called on the main thread whenever maintenance/current changes. */
    public interface Listener {
        void onMaintenanceChanged();
    }

    private final Handler main = new Handler(Looper.getMainLooper());
    private final CopyOnWriteArrayList<Listener> listeners = new CopyOnWriteArrayList<>();

    private boolean started = false;
    private DatabaseReference windowRef;
    private DatabaseReference offsetRef;
    private ValueEventListener windowListener;
    private ValueEventListener offsetListener;

    // What was read from maintenance/current (hasWindow = false when there is none).
    private boolean hasWindow = false;
    private boolean manual = false;
    private long startsAt = 0;
    @Nullable
    private Long endsAt = null;
    private long offsetMs = 0;       // server clock minus this phone's clock

    private MaintenanceMonitor() {
    }

    @NonNull
    public static MaintenanceMonitor getInstance() {
        return INSTANCE;
    }

    /** Called once from TibiaMarcheApp: follow sign-in and sign-out. */
    public synchronized void start() {
        if (started) {
            return;
        }
        started = true;
        FirebaseAuth.getInstance().addAuthStateListener(auth -> {
            if (auth.getCurrentUser() != null) {
                attach();
            } else {
                detach();
            }
        });
    }

    public void addListener(@NonNull Listener listener) {
        listeners.addIfAbsent(listener);
    }

    public void removeListener(@NonNull Listener listener) {
        listeners.remove(listener);
    }

    /** The state right now (works out the phase from the server clock). */
    @NonNull
    public synchronized State state() {
        long now = System.currentTimeMillis() + offsetMs;
        if (!hasWindow) {
            return new State(Phase.NONE, false, 0, null, now);
        }
        Phase phase;
        if (now < startsAt) {
            phase = Phase.WARNING;
        } else if (endsAt == null || now < endsAt) {
            phase = Phase.ACTIVE;
        } else {
            phase = Phase.NONE;   // over; the website removes the window within seconds
        }
        return new State(phase, manual, startsAt, endsAt, now);
    }

    // ===================== Firebase =====================

    private synchronized void attach() {
        if (windowListener != null) {
            return;   // already listening
        }
        try {
            FirebaseDatabase database = FirebaseDatabase.getInstance();
            windowRef = database.getReference("maintenance/current");
            offsetRef = database.getReference(".info/serverTimeOffset");

            windowListener = new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    read(snapshot);
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    // Most likely the read rule for maintenance is missing: the store then just never shows maintenance.
                    Log.w(TAG, "Could not read maintenance/current: " + error.getMessage());
                }
            };
            offsetListener = new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    Object value = snapshot.getValue();
                    synchronized (MaintenanceMonitor.this) {
                        offsetMs = value instanceof Number ? ((Number) value).longValue() : 0;
                    }
                    notifyListeners();
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    Log.w(TAG, "Could not read the server clock offset: " + error.getMessage());
                }
            };
            windowRef.addValueEventListener(windowListener);
            offsetRef.addValueEventListener(offsetListener);
        } catch (RuntimeException e) {
            Log.w(TAG, "Could not start listening for maintenance", e);
            windowListener = null;
        }
    }

    private synchronized void detach() {
        if (windowListener != null && windowRef != null) {
            windowRef.removeEventListener(windowListener);
        }
        if (offsetListener != null && offsetRef != null) {
            offsetRef.removeEventListener(offsetListener);
        }
        windowListener = null;
        offsetListener = null;
        hasWindow = false;
        endsAt = null;
        notifyListeners();
    }

    private void read(@NonNull DataSnapshot snapshot) {
        synchronized (this) {
            Long starts = number(snapshot.child("startsAt"));
            if (!snapshot.exists() || starts == null) {
                hasWindow = false;
                endsAt = null;
            } else {
                hasWindow = true;
                startsAt = starts;
                endsAt = number(snapshot.child("endsAt"));
                manual = "Manual".equals(snapshot.child("kind").getValue(String.class));
            }
        }
        notifyListeners();
    }

    @Nullable
    private static Long number(@NonNull DataSnapshot snapshot) {
        Object value = snapshot.getValue();
        return value instanceof Number ? ((Number) value).longValue() : null;
    }

    private void notifyListeners() {
        main.post(() -> {
            for (Listener listener : listeners) {
                listener.onMaintenanceChanged();
            }
        });
    }

    // ===================== Text helpers (screens use these) =====================

    /** "4:55 AM" in Montreal time (the store's time zone). */
    @NonNull
    public static String montrealTime(long ms) {
        SimpleDateFormat format = new SimpleDateFormat("h:mm a", Locale.US);
        format.setTimeZone(TimeZone.getTimeZone("America/Toronto"));
        return format.format(new java.util.Date(ms));
    }

    /** 4:05 or 1:04:05 (never negative). */
    @NonNull
    public static String clock(long ms) {
        long total = Math.max(0, ms) / 1000;
        long h = total / 3600;
        long m = (total % 3600) / 60;
        long s = total % 60;
        return h > 0
                ? String.format(Locale.US, "%d:%02d:%02d", h, m, s)
                : String.format(Locale.US, "%d:%02d", m, s);
    }
}
