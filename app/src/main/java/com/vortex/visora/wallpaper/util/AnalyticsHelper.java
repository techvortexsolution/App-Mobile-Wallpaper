package com.vortex.visora.wallpaper.util;

import android.content.Context;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.firebase.analytics.FirebaseAnalytics;

/**
 * Thin wrapper over Firebase Analytics to keep event logging consistent and
 * out of the UI classes.
 */
public final class AnalyticsHelper {

    private final FirebaseAnalytics analytics;

    public AnalyticsHelper(@NonNull Context context) {
        this.analytics = FirebaseAnalytics.getInstance(context.getApplicationContext());
    }

    public void logEvent(@NonNull String event, @Nullable String paramKey, @Nullable String paramValue) {
        Bundle bundle = new Bundle();
        if (paramKey != null && paramValue != null) {
            bundle.putString(paramKey, paramValue);
        }
        analytics.logEvent(event, bundle);
    }

    public void logScreenView(@NonNull String screenName) {
        Bundle bundle = new Bundle();
        bundle.putString(FirebaseAnalytics.Param.SCREEN_NAME, screenName);
        bundle.putString(FirebaseAnalytics.Param.SCREEN_CLASS, screenName);
        analytics.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, bundle);
        CrashlyticsHelper.setScreen(screenName);
    }

    public void logSearch(@NonNull String query) {
        Bundle bundle = new Bundle();
        bundle.putString(FirebaseAnalytics.Param.SEARCH_TERM, query);
        analytics.logEvent(FirebaseAnalytics.Event.SEARCH, bundle);
    }

    public void logCategoryOpen(String categoryName) {
        CrashlyticsHelper.setKey("last_category", categoryName);
        logEvent(Constants.EVENT_CATEGORY_OPEN, Constants.PARAM_CATEGORY, categoryName);
    }

    public void logWallpaperOpen(String categoryName) {
        logEvent(Constants.EVENT_WALLPAPER_OPEN, Constants.PARAM_CATEGORY, categoryName);
    }

    public void logWallpaperSet(String target) {
        logEvent(Constants.EVENT_WALLPAPER_SET, Constants.PARAM_TARGET, target);
    }

    public void logShare(String categoryName) {
        logEvent(Constants.EVENT_WALLPAPER_SHARE, Constants.PARAM_CATEGORY, categoryName);
    }

    public void logDownload(String categoryName) {
        logEvent(Constants.EVENT_WALLPAPER_DOWNLOAD, Constants.PARAM_CATEGORY, categoryName);
    }

    public void logFavoriteToggle(boolean isFavorite) {
        logEvent(Constants.EVENT_FAVORITE_TOGGLE, Constants.PARAM_IS_FAVORITE, String.valueOf(isFavorite));
    }

    public void logLiveOpen(String name) {
        logEvent(Constants.EVENT_LIVE_OPEN, Constants.PARAM_LIVE_NAME, name);
    }

    public void logLiveSet(String target) {
        logEvent(Constants.EVENT_LIVE_SET, Constants.PARAM_TARGET, target);
    }

    public void logLiveShare(String name) {
        logEvent(Constants.EVENT_LIVE_SHARE, Constants.PARAM_LIVE_NAME, name);
    }

    public void logLiveDownload(String name) {
        logEvent(Constants.EVENT_LIVE_DOWNLOAD, Constants.PARAM_LIVE_NAME, name);
    }

    public void logFilterSelect(@NonNull String filter) {
        logEvent(Constants.EVENT_FILTER_SELECT, Constants.PARAM_FILTER, filter);
    }

    public void logThemeChange(int themeMode) {
        CrashlyticsHelper.setKey("theme_mode", String.valueOf(themeMode));
        logEvent(Constants.EVENT_THEME_CHANGE, Constants.PARAM_THEME_MODE, String.valueOf(themeMode));
    }

    public void logNotificationToggle(boolean enabled) {
        CrashlyticsHelper.setKey("daily_notifications", enabled);
        logEvent(Constants.EVENT_NOTIFICATION_TOGGLE, Constants.PARAM_ENABLED, String.valueOf(enabled));
    }

    public void logNotificationOpen(@NonNull String type) {
        logEvent(Constants.EVENT_NOTIFICATION_OPEN, Constants.PARAM_NOTIFICATION_TYPE, type);
    }

    public void logInAppUpdate(@NonNull String status) {
        logEvent(Constants.EVENT_IN_APP_UPDATE, Constants.PARAM_UPDATE_STATUS, status);
    }

    public void logExitConfirmed() {
        logEvent(Constants.EVENT_EXIT_CONFIRMED, null, null);
    }
}
