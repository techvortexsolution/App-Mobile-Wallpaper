package com.vortex.visora.wallpaper.notifications;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.vortex.visora.wallpaper.R;
import com.vortex.visora.wallpaper.data.local.PrefManager;
import com.vortex.visora.wallpaper.data.model.Category;
import com.vortex.visora.wallpaper.data.model.Wallpaper;
import com.vortex.visora.wallpaper.data.repository.WallpaperRepository;

import java.util.List;
import java.util.Random;

/**
 * Periodic WorkManager task that delivers a daily local wallpaper reminder
 * when enabled in Settings.
 */
public class DailyWallpaperWorker extends Worker {

    public DailyWallpaperWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        PrefManager prefs = new PrefManager(context);
        if (!prefs.isDailyNotificationsEnabled()) {
            return Result.success();
        }
        if (!NotificationHelper.hasPostPermission(context)) {
            return Result.success();
        }

        String title = context.getString(R.string.notif_daily_title);
        String body = context.getString(R.string.notif_daily_body);
        String imageUrl = pickCachedWallpaperUrl();

        NotificationHelper.showLocalNotification(context, title, body, imageUrl);
        return Result.success();
    }

    private String pickCachedWallpaperUrl() {
        List<Category> categories = WallpaperRepository.getInstance().getCachedCategories();
        if (categories.isEmpty()) return null;
        Random random = new Random();
        Category cat = categories.get(random.nextInt(categories.size()));
        List<Wallpaper> walls = cat.getWallpapers();
        if (walls == null || walls.isEmpty()) return null;
        return walls.get(random.nextInt(walls.size())).getImageUrl();
    }
}
