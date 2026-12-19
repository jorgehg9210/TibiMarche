package com.example.tibimarche.ui.maintenance;

import android.app.Activity;
import android.app.Application;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.tibimarche.MainActivity;
import com.example.tibimarche.R;
import com.example.tibimarche.RegisterActivity;
import com.example.tibimarche.Services.MaintenanceMonitor;
import com.example.tibimarche.SplashTibia;
import com.example.tibimarche.data.SessionManager;
import com.example.tibimarche.models.Role;
import com.example.tibimarche.models.User;
import com.google.firebase.auth.FirebaseAuth;

/**
 * W22 (Android): for EVERY screen, without changing any of them.
 *
 *  - Banner: a small card at the top of the screen. During the 5-minute countdown everyone sees "Maintenance starts in
 *    M:SS" (buyers are told to finish checking out). While maintenance is on, admins see a countdown to the end (daily)
 *    or a count-up (manual). Tap the banner to hide it on that screen (it covers the top of the screen).
 *  - Closed store: while maintenance is ACTIVE a signed-in BUYER is sent to MaintenanceActivity from any screen except
 *    the login and register screens. Admins are never sent away.
 *
 * Registered once in TibiaMarcheApp. A buyer is only sent away when the app KNOWS the role is BUYER (the profile is
 * loaded), so an admin whose profile is not loaded yet is not wrongly closed out.
 */
public final class MaintenanceUi implements Application.ActivityLifecycleCallbacks, MaintenanceMonitor.Listener {

    private static final String BANNER_TAG = "tm_maintenance_banner";
    private static final long TICK_MS = 1000;

    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            apply();
            if (current != null) {
                main.postDelayed(this, TICK_MS);
            }
        }
    };

    @Nullable
    private Activity current;
    // The screen where the user tapped the banner away, and for which phase (the banner returns when the phase changes).
    @Nullable
    private Activity dismissedIn;
    @Nullable
    private MaintenanceMonitor.Phase dismissedPhase;

    public void register(@NonNull Application application) {
        application.registerActivityLifecycleCallbacks(this);
        MaintenanceMonitor.getInstance().addListener(this);
    }

    @Override
    public void onMaintenanceChanged() {
        apply();
    }

    // ===================== Lifecycle =====================

    @Override
    public void onActivityResumed(@NonNull Activity activity) {
        current = activity;
        main.removeCallbacks(ticker);
        apply();
        main.postDelayed(ticker, TICK_MS);
    }

    @Override
    public void onActivityPaused(@NonNull Activity activity) {
        if (current == activity) {
            current = null;
            main.removeCallbacks(ticker);
        }
    }

    @Override
    public void onActivityCreated(@NonNull Activity activity, @Nullable Bundle savedInstanceState) {
    }

    @Override
    public void onActivityStarted(@NonNull Activity activity) {
    }

    @Override
    public void onActivityStopped(@NonNull Activity activity) {
    }

    @Override
    public void onActivitySaveInstanceState(@NonNull Activity activity, @NonNull Bundle outState) {
    }

    @Override
    public void onActivityDestroyed(@NonNull Activity activity) {
        if (dismissedIn == activity) {
            dismissedIn = null;
        }
    }

    // ===================== What to show =====================

    private void apply() {
        Activity activity = current;
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) {
            return;
        }
        MaintenanceMonitor.State state = MaintenanceMonitor.getInstance().state();

        if (shouldSendToMaintenanceScreen(activity, state)) {
            Intent intent = new Intent(activity, MaintenanceActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            activity.startActivity(intent);
            return;
        }

        String text = bannerText(activity, state);
        View existing = bannerOf(activity);
        if (text == null || (dismissedIn == activity && dismissedPhase == state.phase)) {
            if (existing != null) {
                existing.setVisibility(View.GONE);
            }
            return;
        }
        TextView banner = existing instanceof TextView ? (TextView) existing : createBanner(activity);
        if (banner == null) {
            return;
        }
        boolean warning = state.phase == MaintenanceMonitor.Phase.WARNING;
        ((GradientDrawable) banner.getBackground()).setColor(warning ? Color.parseColor("#FFF3CD") : Color.parseColor("#CFE2FF"));
        banner.setTextColor(warning ? Color.parseColor("#664D03") : Color.parseColor("#052C65"));
        banner.setText(text);
        banner.setVisibility(View.VISIBLE);
        placeBelowStatusBar(activity, banner);
        banner.setOnClickListener(v -> {
            dismissedIn = activity;
            dismissedPhase = state.phase;
            v.setVisibility(View.GONE);
        });
    }

    private boolean shouldSendToMaintenanceScreen(@NonNull Activity activity, @NonNull MaintenanceMonitor.State state) {
        if (state.phase != MaintenanceMonitor.Phase.ACTIVE) {
            return false;
        }
        if (activity instanceof MaintenanceActivity || activity instanceof MainActivity
                || activity instanceof RegisterActivity || activity instanceof SplashTibia) {
            return false;
        }
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            return false;
        }
        User profile = SessionManager.getInstance().getCurrentUser();
        return profile != null && profile.getRole() == Role.BUYER;
    }

    /** The banner text for this moment, or null when nothing should show. */
    @Nullable
    private String bannerText(@NonNull Activity activity, @NonNull MaintenanceMonitor.State state) {
        boolean admin = isAdmin();
        if (state.phase == MaintenanceMonitor.Phase.WARNING) {
            String clock = MaintenanceMonitor.clock(state.startsAt - state.nowMs);
            String line = activity.getString(state.manual
                    ? R.string.maintenance_banner_warning_manual
                    : R.string.maintenance_banner_warning_daily, clock);
            return admin ? line : activity.getString(R.string.maintenance_banner_buyer, line);
        }
        if (state.phase == MaintenanceMonitor.Phase.ACTIVE && admin) {
            if (state.endsAt != null) {
                return activity.getString(R.string.maintenance_banner_active_daily,
                        MaintenanceMonitor.clock(state.endsAt - state.nowMs));
            }
            return activity.getString(R.string.maintenance_banner_active_manual,
                    MaintenanceMonitor.clock(state.nowMs - state.startsAt));
        }
        return null;
    }

    private static boolean isAdmin() {
        User profile = SessionManager.getInstance().getCurrentUser();
        return profile != null && profile.getRole() == Role.ADMIN;
    }

    // ===================== The banner view =====================

    @Nullable
    private static View bannerOf(@NonNull Activity activity) {
        ViewGroup content = activity.findViewById(android.R.id.content);
        return content == null ? null : content.findViewWithTag(BANNER_TAG);
    }

    @Nullable
    private TextView createBanner(@NonNull Activity activity) {
        ViewGroup content = activity.findViewById(android.R.id.content);
        if (!(content instanceof FrameLayout)) {
            return null;
        }
        float density = activity.getResources().getDisplayMetrics().density;

        TextView banner = new TextView(activity);
        banner.setTag(BANNER_TAG);
        banner.setTextSize(14);
        banner.setGravity(Gravity.CENTER);
        int horizontal = Math.round(12 * density);
        int vertical = Math.round(8 * density);
        banner.setPadding(horizontal, vertical, horizontal, vertical);
        GradientDrawable background = new GradientDrawable();
        background.setCornerRadius(12 * density);
        banner.setBackground(background);
        banner.setElevation(12 * density);
        banner.setTypeface(banner.getTypeface(), android.graphics.Typeface.BOLD);

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP);
        int margin = Math.round(8 * density);
        params.setMargins(margin, margin, margin, 0);
        content.addView(banner, params);
        return banner;
    }

    /** Keeps the banner under the status bar (screens draw edge to edge). Reads the insets each tick, so it also works right after opening. */
    private static void placeBelowStatusBar(@NonNull Activity activity, @NonNull TextView banner) {
        WindowInsetsCompat insets = ViewCompat.getRootWindowInsets(banner);
        int top = insets == null ? 0 : insets.getInsets(WindowInsetsCompat.Type.systemBars()).top;
        float density = activity.getResources().getDisplayMetrics().density;
        int margin = Math.round(8 * density);
        ViewGroup.LayoutParams raw = banner.getLayoutParams();
        if (raw instanceof FrameLayout.LayoutParams) {
            FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) raw;
            if (params.topMargin != top + margin) {
                params.topMargin = top + margin;
                banner.setLayoutParams(params);
            }
        }
    }
}
