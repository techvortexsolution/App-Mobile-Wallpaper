package com.vortex.visora.wallpaper.notifications;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.bumptech.glide.Glide;
import com.vortex.visora.wallpaper.R;
import com.vortex.visora.wallpaper.ui.home.HomeActivity;
import com.vortex.visora.wallpaper.util.Constants;
import com.vortex.visora.wallpaper.util.CrashlyticsHelper;
import com.vortex.visora.wallpaper.util.DriveUrl;

/**
 * Central notification manager: creates Android O+ notification channels and
 * builds local &amp; FCM push notifications (supporting BigPicture image previews).
 */
public final class NotificationHelper {

    public static final String TYPE_LOCAL = "local_daily";
    public static final String TYPE_PUSH = "fcm_push";

    private static final int ID_DAILY_LOCAL = 1001;

    private NotificationHelper() {
    }

    /** Creates notification channels on Android 8.0+ (safe no-op on older versions). */
    public static void ensureChannels(@NonNull Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager == null) return;

        NotificationChannel daily = new NotificationChannel(
                Constants.CHANNEL_DAILY_PICKS,
                context.getString(R.string.notif_channel_daily_name),
                NotificationManager.IMPORTANCE_DEFAULT);
        daily.setDescription(context.getString(R.string.notif_channel_daily_desc));

        NotificationChannel push = new NotificationChannel(
                Constants.CHANNEL_PUSH_UPDATES,
                context.getString(R.string.notif_channel_push_name),
                NotificationManager.IMPORTANCE_HIGH);
        push.setDescription(context.getString(R.string.notif_channel_push_desc));

        manager.createNotificationChannel(daily);
        manager.createNotificationChannel(push);
    }

    public static boolean hasPostPermission(@NonNull Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true;
        return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    /** Displays a scheduled local daily wallpaper notification. */
    public static void showLocalNotification(@NonNull Context context,
                                             @NonNull String title,
                                             @NonNull String body,
                                             @Nullable String imageUrl) {
        show(context, Constants.CHANNEL_DAILY_PICKS, ID_DAILY_LOCAL,
                title, body, imageUrl, TYPE_LOCAL, NotificationCompat.PRIORITY_DEFAULT);
    }

    /** Displays an incoming Firebase Cloud Messaging push notification. */
    public static void showPushNotification(@NonNull Context context,
                                            @NonNull String title,
                                            @NonNull String body,
                                            @Nullable String imageUrl) {
        int id = (int) (System.currentTimeMillis() & 0x7FFFFFFF);
        show(context, Constants.CHANNEL_PUSH_UPDATES, id,
                title, body, imageUrl, TYPE_PUSH, NotificationCompat.PRIORITY_HIGH);
    }

    private static void show(@NonNull Context context,
                             @NonNull String channelId,
                             int notificationId,
                             @NonNull String title,
                             @NonNull String body,
                             @Nullable String imageUrl,
                             @NonNull String notificationType,
                             int priority) {
        if (!hasPostPermission(context)) return;
        ensureChannels(context);

        Intent intent = new Intent(context, HomeActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        intent.putExtra(Constants.EXTRA_FROM_NOTIFICATION, notificationType);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_wallpaper)
                .setColor(ContextCompat.getColor(context, R.color.brand_primary))
                .setContentTitle(title)
                .setContentText(body)
                .setAutoCancel(true)
                .setPriority(priority)
                .setContentIntent(pendingIntent);

        Bitmap banner = loadBitmapSync(context, imageUrl);
        if (banner != null) {
            builder.setLargeIcon(banner)
                    .setStyle(new NotificationCompat.BigPictureStyle()
                            .bigPicture(banner)
                            .bigLargeIcon((Bitmap) null)
                            .setSummaryText(body));
        } else {
            builder.setStyle(new NotificationCompat.BigTextStyle().bigText(body));
        }

        try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build());
        } catch (SecurityException e) {
            CrashlyticsHelper.recordException("Notification notify permission error", e);
        }
    }

    @Nullable
    private static Bitmap loadBitmapSync(@NonNull Context context, @Nullable String imageUrl) {
        if (imageUrl == null || imageUrl.trim().isEmpty()) return null;
        try {
            return Glide.with(context.getApplicationContext())
                    .asBitmap()
                    .load(DriveUrl.normalize(imageUrl, DriveUrl.WIDTH_GRID))
                    .submit(720, 400)
                    .get();
        } catch (Exception ignored) {
            return null;
        }
    }
}
