package com.vortex.visora.wallpaper.util;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.vortex.visora.wallpaper.BuildConfig;
import com.vortex.visora.wallpaper.data.local.PrefManager;
import com.google.firebase.crashlytics.FirebaseCrashlytics;

/**
 * Centralized wrapper for Firebase Crashlytics breadcrumbs, custom keys, and
 * non-fatal exception reporting.
 */
public final class CrashlyticsHelper {

    private CrashlyticsHelper() {
    }

    /** Configures Crashlytics collection and populates initial diagnostic keys. */
    public static void init(@NonNull Context context) {
        FirebaseCrashlytics crashlytics = FirebaseCrashlytics.getInstance();
        crashlytics.setCrashlyticsCollectionEnabled(!BuildConfig.DEBUG);

        PrefManager prefs = new PrefManager(context);
        crashlytics.setCustomKey("theme_mode", prefs.getThemeMode());
        crashlytics.setCustomKey("dynamic_color", prefs.isDynamicColor());
        crashlytics.setCustomKey("download_quality", prefs.getDownloadQuality());
        crashlytics.setCustomKey("daily_notifications", prefs.isDailyNotificationsEnabled());
        crashlytics.log("App started (v" + BuildConfig.VERSION_NAME + ")");
    }

    public static void log(@NonNull String message) {
        try {
            FirebaseCrashlytics.getInstance().log(message);
        } catch (Exception ignored) {
            // Safe guard if Firebase is unavailable in tests.
        }
    }

    public static void setScreen(@NonNull String screenName) {
        try {
            FirebaseCrashlytics crashlytics = FirebaseCrashlytics.getInstance();
            crashlytics.setCustomKey("last_screen", screenName);
            crashlytics.log("Screen: " + screenName);
        } catch (Exception ignored) {
            // Safe guard if Firebase is unavailable in tests.
        }
    }

    public static void setKey(@NonNull String key, @Nullable String value) {
        try {
            FirebaseCrashlytics.getInstance().setCustomKey(key, value == null ? "" : value);
        } catch (Exception ignored) {
            // Safe guard
        }
    }

    public static void setKey(@NonNull String key, boolean value) {
        try {
            FirebaseCrashlytics.getInstance().setCustomKey(key, value);
        } catch (Exception ignored) {
            // Safe guard
        }
    }

    public static void recordException(@NonNull String contextMessage, @NonNull Throwable throwable) {
        try {
            FirebaseCrashlytics crashlytics = FirebaseCrashlytics.getInstance();
            crashlytics.log(contextMessage);
            crashlytics.recordException(throwable);
        } catch (Exception ignored) {
            // Safe guard
        }
    }

    public static void recordNonFatal(@NonNull String message) {
        recordException(message, new IllegalStateException(message));
    }
}
