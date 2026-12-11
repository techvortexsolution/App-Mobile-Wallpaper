package com.vortex.visora.wallpaper.data.local;

import android.content.Context;
import android.content.SharedPreferences;

import com.vortex.visora.wallpaper.util.Constants;
import com.vortex.visora.wallpaper.util.ThemeManager;

/**
 * Thin, testable wrapper around {@link SharedPreferences} for small key/value state
 * such as the last selected category and onboarding flags.
 */
public class PrefManager {

    private final SharedPreferences prefs;

    public PrefManager(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE);
    }

    public void setLastCategory(String categoryName) {
        prefs.edit().putString(Constants.KEY_LAST_CATEGORY, categoryName).apply();
    }

    public String getLastCategory() {
        return prefs.getString(Constants.KEY_LAST_CATEGORY, null);
    }

    public void setOnboarded(boolean onboarded) {
        prefs.edit().putBoolean(Constants.KEY_ONBOARDED, onboarded).apply();
    }

    public boolean isOnboarded() {
        return prefs.getBoolean(Constants.KEY_ONBOARDED, false);
    }

    // ---- Theme ----

    /** Theme mode: one of ThemeManager.MODE_SYSTEM/LIGHT/DARK/AMOLED. Defaults to dark. */
    public int getThemeMode() {
        return prefs.getInt(Constants.KEY_THEME_MODE, ThemeManager.MODE_DARK);
    }

    public void setThemeMode(int mode) {
        prefs.edit().putInt(Constants.KEY_THEME_MODE, mode).apply();
    }

    /** Material You dynamic color (Android 12+). Off by default. */
    public boolean isDynamicColor() {
        return prefs.getBoolean(Constants.KEY_DYNAMIC_COLOR, false);
    }

    public void setDynamicColor(boolean enabled) {
        prefs.edit().putBoolean(Constants.KEY_DYNAMIC_COLOR, enabled).apply();
    }

    // ---- Downloads ----

    /** Download quality: 0 = standard, 1 = high (default). */
    public int getDownloadQuality() {
        return prefs.getInt(Constants.KEY_DOWNLOAD_QUALITY, 1);
    }

    public void setDownloadQuality(int quality) {
        prefs.edit().putInt(Constants.KEY_DOWNLOAD_QUALITY, quality).apply();
    }

    // ---- Notifications ----

    /** Daily local reminder notification toggle (enabled by default). */
    public boolean isDailyNotificationsEnabled() {
        return prefs.getBoolean(Constants.KEY_DAILY_NOTIFICATIONS, true);
    }

    public void setDailyNotificationsEnabled(boolean enabled) {
        prefs.edit().putBoolean(Constants.KEY_DAILY_NOTIFICATIONS, enabled).apply();
    }

    public boolean hasAskedNotificationPermission() {
        return prefs.getBoolean(Constants.KEY_NOTIF_PERMISSION_ASKED, false);
    }

    public void setAskedNotificationPermission(boolean asked) {
        prefs.edit().putBoolean(Constants.KEY_NOTIF_PERMISSION_ASKED, asked).apply();
    }

    public boolean isFcmTopicSubscribed() {
        return prefs.getBoolean(Constants.KEY_FCM_TOPIC_SUBSCRIBED, false);
    }

    public void setFcmTopicSubscribed(boolean subscribed) {
        prefs.edit().putBoolean(Constants.KEY_FCM_TOPIC_SUBSCRIBED, subscribed).apply();
    }
}
