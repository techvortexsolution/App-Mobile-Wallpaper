package com.vortex.visora.wallpaper.notifications;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import com.vortex.visora.wallpaper.data.local.PrefManager;

import java.util.concurrent.TimeUnit;

/**
 * Schedules or cancels the recurring daily local wallpaper notification via WorkManager.
 */
public final class DailyNotificationScheduler {

    private static final String WORK_NAME = "visora_daily_wallpaper_reminder";

    private DailyNotificationScheduler() {
    }

    /** Ensures the WorkManager schedule matches the user's notification preference. */
    public static void sync(@NonNull Context context) {
        if (new PrefManager(context).isDailyNotificationsEnabled()) {
            schedule(context);
        } else {
            cancel(context);
        }
    }

    public static void schedule(@NonNull Context context) {
        PeriodicWorkRequest request = new PeriodicWorkRequest.Builder(
                DailyWallpaperWorker.class, 24, TimeUnit.HOURS)
                .setInitialDelay(24, TimeUnit.HOURS)
                .build();

        WorkManager.getInstance(context.getApplicationContext())
                .enqueueUniquePeriodicWork(
                        WORK_NAME,
                        ExistingPeriodicWorkPolicy.KEEP,
                        request);
    }

    public static void cancel(@NonNull Context context) {
        WorkManager.getInstance(context.getApplicationContext())
                .cancelUniqueWork(WORK_NAME);
    }
}
