package com.example.mobilewallpaper.util;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.res.Configuration;

import androidx.appcompat.app.AppCompatDelegate;

import com.example.mobilewallpaper.R;
import com.example.mobilewallpaper.data.local.PrefManager;
import com.google.android.material.color.DynamicColors;

/**
 * Central theme controller. Owns the four theme modes (System / Light / Dark /
 * AMOLED) and Material You dynamic color.
 *
 * <p>Light &amp; Dark are driven by a single {@code Theme.Material3.DayNight} base
 * whose color roles resolve from values/ and values-night/. AMOLED is a runtime
 * {@code ThemeOverlay} that forces pure-black surfaces on top of the dark theme.
 * Dynamic color, when enabled, is applied to every activity on Android 12+.</p>
 */
public final class ThemeManager {

    public static final int MODE_SYSTEM = 0;
    public static final int MODE_LIGHT = 1;
    public static final int MODE_DARK = 2;
    public static final int MODE_AMOLED = 3;

    private ThemeManager() {
    }

    /** Applies the saved night mode process-wide. Call once from Application.onCreate. */
    public static void init(Application app) {
        applyNightMode(new PrefManager(app).getThemeMode());
    }

    /**
     * Applies Material You dynamic color to a single activity when the user has
     * enabled it and the device supports it (Android 12+). Called per-activity so
     * toggling the preference takes effect on the next recreate, not just relaunch.
     * Must run before the activity inflates its content.
     */
    public static void applyDynamicColorIfEnabled(Activity activity) {
        if (new PrefManager(activity).isDynamicColor()) {
            DynamicColors.applyToActivityIfAvailable(activity);
        }
    }

    /** Maps a theme mode to an AppCompat night mode and applies it process-wide. */
    public static void applyNightMode(int mode) {
        AppCompatDelegate.setDefaultNightMode(nightModeFor(mode));
    }

    private static int nightModeFor(int mode) {
        switch (mode) {
            case MODE_LIGHT:
                return AppCompatDelegate.MODE_NIGHT_NO;
            case MODE_DARK:
            case MODE_AMOLED:
                return AppCompatDelegate.MODE_NIGHT_YES;
            case MODE_SYSTEM:
            default:
                return AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
        }
    }

    /** True when AMOLED is selected and the UI is currently dark. */
    public static boolean isAmoledActive(Context context) {
        if (new PrefManager(context).getThemeMode() != MODE_AMOLED) return false;
        return isNight(context);
    }

    private static boolean isNight(Context context) {
        int night = context.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK;
        return night == Configuration.UI_MODE_NIGHT_YES;
    }

    /**
     * Applies the pure-black AMOLED overlay to an activity's theme when active.
     * Must be called before the activity inflates its content.
     */
    public static void applyAmoledOverlay(Activity activity) {
        if (isAmoledActive(activity)) {
            activity.getTheme().applyStyle(R.style.ThemeOverlay_App_Amoled, true);
        }
    }

    /** Human-readable label for the current mode, for the settings summary. */
    public static int labelFor(int mode) {
        switch (mode) {
            case MODE_LIGHT:
                return R.string.theme_light;
            case MODE_DARK:
                return R.string.theme_dark;
            case MODE_AMOLED:
                return R.string.theme_amoled;
            case MODE_SYSTEM:
            default:
                return R.string.theme_system;
        }
    }
}
