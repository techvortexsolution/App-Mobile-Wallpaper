package com.vortex.visora.wallpaper;

import android.app.Application;

import com.vortex.visora.wallpaper.notifications.DailyNotificationScheduler;
import com.vortex.visora.wallpaper.notifications.NotificationHelper;
import com.vortex.visora.wallpaper.notifications.VisoraMessagingService;
import com.vortex.visora.wallpaper.util.CrashlyticsHelper;
import com.vortex.visora.wallpaper.util.ThemeManager;
import com.google.firebase.FirebaseApp;
import com.google.firebase.database.FirebaseDatabase;

/**
 * Application entry point. Applies the user's saved theme, initializes Firebase
 * (Crashlytics, Realtime Database persistence, Messaging), and syncs notification
 * channels and local daily reminders.
 */
public class MobileWallpaperApp extends Application {

    private static boolean databasePersistenceConfigured = false;

    @Override
    public void onCreate() {
        super.onCreate();

        // Apply the saved theme mode + dynamic color before any activity is created.
        ThemeManager.init(this);

        FirebaseApp.initializeApp(this);

        // Offline cache for Realtime Database. Must be set before any DB reference is used.
        if (!databasePersistenceConfigured) {
            FirebaseDatabase.getInstance().setPersistenceEnabled(true);
            databasePersistenceConfigured = true;
        }

        // Crashlytics keys + collection policy (!BuildConfig.DEBUG).
        CrashlyticsHelper.init(this);

        // Local & FCM push notification channels + topic subscription + daily schedule.
        NotificationHelper.ensureChannels(this);
        VisoraMessagingService.subscribeDefaultTopic(this);
        DailyNotificationScheduler.sync(this);
    }
}
