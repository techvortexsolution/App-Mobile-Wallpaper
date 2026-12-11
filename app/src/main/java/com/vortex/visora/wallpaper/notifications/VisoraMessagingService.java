package com.vortex.visora.wallpaper.notifications;

import android.text.TextUtils;

import androidx.annotation.NonNull;

import com.vortex.visora.wallpaper.R;
import com.vortex.visora.wallpaper.data.local.PrefManager;
import com.vortex.visora.wallpaper.util.Constants;
import com.vortex.visora.wallpaper.util.CrashlyticsHelper;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.util.Map;

/**
 * Handles incoming Firebase Cloud Messaging (FCM) push notifications and token
 * refreshes. Automatically subscribes devices to the {@code all_wallpapers} topic
 * so broadcast Firebase Console campaigns work without extra backend setup.
 */
public class VisoraMessagingService extends FirebaseMessagingService {

    @Override
    public void onNewToken(@NonNull String token) {
        super.onNewToken(token);
        CrashlyticsHelper.log("FCM token refreshed");
        subscribeDefaultTopic(this);
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage message) {
        super.onMessageReceived(message);

        Map<String, String> data = message.getData();
        RemoteMessage.Notification notif = message.getNotification();

        String title = notif != null && !TextUtils.isEmpty(notif.getTitle())
                ? notif.getTitle()
                : data.get("title");
        String body = notif != null && !TextUtils.isEmpty(notif.getBody())
                ? notif.getBody()
                : data.get("body");
        String imageUrl = data.get("image");
        if (TextUtils.isEmpty(imageUrl) && notif != null && notif.getImageUrl() != null) {
            imageUrl = notif.getImageUrl().toString();
        }

        if (TextUtils.isEmpty(title)) {
            title = getString(R.string.brand_name);
        }
        if (TextUtils.isEmpty(body)) {
            body = getString(R.string.notif_daily_body);
        }

        NotificationHelper.showPushNotification(getApplicationContext(), title, body, imageUrl);
    }

    /** Subscribes the app instance once to the broadcast wallpaper topic. */
    public static void subscribeDefaultTopic(@NonNull android.content.Context context) {
        PrefManager prefs = new PrefManager(context);
        if (prefs.isFcmTopicSubscribed()) return;
        try {
            FirebaseMessaging.getInstance()
                    .subscribeToTopic(Constants.FCM_TOPIC_ALL)
                    .addOnSuccessListener(unused -> prefs.setFcmTopicSubscribed(true))
                    .addOnFailureListener(e ->
                            CrashlyticsHelper.recordException("FCM topic subscribe failed", e));
        } catch (Exception e) {
            CrashlyticsHelper.recordException("FCM init failed", e);
        }
    }
}
