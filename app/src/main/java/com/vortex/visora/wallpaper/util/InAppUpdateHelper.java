package com.vortex.visora.wallpaper.util;

import android.app.Activity;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.IntentSenderRequest;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.snackbar.Snackbar;
import com.google.android.play.core.appupdate.AppUpdateInfo;
import com.google.android.play.core.appupdate.AppUpdateManager;
import com.google.android.play.core.appupdate.AppUpdateManagerFactory;
import com.google.android.play.core.appupdate.AppUpdateOptions;
import com.google.android.play.core.install.InstallStateUpdatedListener;
import com.google.android.play.core.install.model.AppUpdateType;
import com.google.android.play.core.install.model.InstallStatus;
import com.google.android.play.core.install.model.UpdateAvailability;
import com.vortex.visora.wallpaper.R;

/**
 * Manages Google Play In-App Updates (Flexible by default, Immediate for high-priority
 * updates). Safely ignores unavailable Play Store environments (e.g. sideloaded/debug).
 */
public final class InAppUpdateHelper {

    private static final int HIGH_PRIORITY_THRESHOLD = 4;

    private final AppCompatActivity activity;
    private final AppUpdateManager appUpdateManager;
    private final ActivityResultLauncher<IntentSenderRequest> updateLauncher;
    private final AnalyticsHelper analytics;
    @Nullable
    private final View snackbarAnchor;
    private final InstallStateUpdatedListener installListener;
    private boolean listenerRegistered;

    public InAppUpdateHelper(@NonNull AppCompatActivity activity,
                             @NonNull ActivityResultLauncher<IntentSenderRequest> updateLauncher,
                             @Nullable View snackbarAnchor) {
        this.activity = activity;
        this.appUpdateManager = AppUpdateManagerFactory.create(activity);
        this.updateLauncher = updateLauncher;
        this.snackbarAnchor = snackbarAnchor;
        this.analytics = new AnalyticsHelper(activity);
        this.installListener = state -> {
            if (state.installStatus() == InstallStatus.DOWNLOADED) {
                analytics.logInAppUpdate("downloaded");
                showRestartSnackbar();
            }
        };
    }

    /** Checks Google Play for an available update and starts Flexible or Immediate flow. */
    public void checkForUpdate() {
        appUpdateManager.getAppUpdateInfo().addOnSuccessListener(info -> {
            if (activity.isFinishing() || activity.isDestroyed()) return;
            if (info.installStatus() == InstallStatus.DOWNLOADED) {
                showRestartSnackbar();
                return;
            }
            if (info.updateAvailability() != UpdateAvailability.UPDATE_AVAILABLE) {
                return;
            }

            if (info.updatePriority() >= HIGH_PRIORITY_THRESHOLD
                    && info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)) {
                startUpdate(info, AppUpdateType.IMMEDIATE);
            } else if (info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)) {
                registerListener();
                startUpdate(info, AppUpdateType.FLEXIBLE);
            }
        }).addOnFailureListener(e ->
                CrashlyticsHelper.log("In-app update check skipped: " + e.getMessage()));
    }

    /** Resumes an in-progress Immediate update or prompts to complete a Downloaded Flexible one. */
    public void onResume() {
        appUpdateManager.getAppUpdateInfo().addOnSuccessListener(info -> {
            if (activity.isFinishing() || activity.isDestroyed()) return;
            if (info.installStatus() == InstallStatus.DOWNLOADED) {
                showRestartSnackbar();
            } else if (info.updateAvailability()
                    == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS
                    && info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)) {
                startUpdate(info, AppUpdateType.IMMEDIATE);
            }
        });
    }

    public void onActivityResult(int resultCode) {
        if (resultCode == Activity.RESULT_OK) {
            analytics.logInAppUpdate("accepted");
        } else if (resultCode == Activity.RESULT_CANCELED) {
            analytics.logInAppUpdate("cancelled");
        } else {
            analytics.logInAppUpdate("failed_" + resultCode);
        }
    }

    public void onDestroy() {
        if (listenerRegistered) {
            appUpdateManager.unregisterListener(installListener);
            listenerRegistered = false;
        }
    }

    private void registerListener() {
        if (!listenerRegistered) {
            appUpdateManager.registerListener(installListener);
            listenerRegistered = true;
        }
    }

    private void startUpdate(@NonNull AppUpdateInfo info, int updateType) {
        try {
            analytics.logInAppUpdate(updateType == AppUpdateType.IMMEDIATE ? "immediate" : "flexible");
            appUpdateManager.startUpdateFlowForResult(
                    info,
                    updateLauncher,
                    AppUpdateOptions.newBuilder(updateType).build());
        } catch (Exception e) {
            CrashlyticsHelper.recordException("InAppUpdate start failed", e);
        }
    }

    private void showRestartSnackbar() {
        View root = activity.findViewById(android.R.id.content);
        if (root == null) return;
        Snackbar snackbar = Snackbar.make(
                root, R.string.update_downloaded_message, Snackbar.LENGTH_INDEFINITE);
        if (snackbarAnchor != null) {
            snackbar.setAnchorView(snackbarAnchor);
        }
        snackbar.setAction(R.string.action_restart, v -> appUpdateManager.completeUpdate());
        snackbar.show();
    }
}
