package com.example.mobilewallpaper;

import android.app.Application;

import com.example.mobilewallpaper.util.ThemeManager;
import com.google.firebase.FirebaseApp;
import com.google.firebase.crashlytics.FirebaseCrashlytics;
import com.google.firebase.database.FirebaseDatabase;

/**
 * Application entry point. Applies the user's saved theme (Light / Dark / AMOLED /
 * Material You), initializes Firebase, and — importantly — restricts Crashlytics
 * collection to production (release) builds.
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

        // Crashlytics only reports on production builds; debug/dev crashes are ignored.
        FirebaseCrashlytics.getInstance()
                .setCrashlyticsCollectionEnabled(!BuildConfig.DEBUG);
    }
}
