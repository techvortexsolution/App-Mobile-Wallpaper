package com.example.mobilewallpaper.data.local;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.mobilewallpaper.util.Constants;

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

    /** Theme mode: one of ThemeManager.MODE_SYSTEM/LIGHT/DARK/AMOLED. Defaults to system. */
    public int getThemeMode() {
        return prefs.getInt(Constants.KEY_THEME_MODE, 0 /* MODE_SYSTEM */);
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
}
