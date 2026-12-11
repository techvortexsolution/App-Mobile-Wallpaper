package com.vortex.visora.wallpaper.ui.settings;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.vortex.visora.wallpaper.BuildConfig;
import com.vortex.visora.wallpaper.R;
import com.vortex.visora.wallpaper.data.local.PrefManager;
import com.vortex.visora.wallpaper.databinding.FragmentSettingsBinding;
import com.vortex.visora.wallpaper.notifications.DailyNotificationScheduler;
import com.vortex.visora.wallpaper.notifications.NotificationHelper;
import com.vortex.visora.wallpaper.ui.about.AboutActivity;
import com.vortex.visora.wallpaper.ui.about.LegalActivity;
import com.vortex.visora.wallpaper.util.AnalyticsHelper;
import com.vortex.visora.wallpaper.util.AppExecutors;
import com.vortex.visora.wallpaper.util.InsetUtils;
import com.vortex.visora.wallpaper.util.ThemeManager;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * Settings tab: appearance (theme + Material You), downloads &amp; storage (quality,
 * clear cache), and about (about / privacy / terms / feedback / rate / share).
 */
public class SettingsFragment extends Fragment {

    private static final String MARKET_URI = "market://details?id=";
    private static final String WEB_URI = "https://play.google.com/store/apps/details?id=";

    private FragmentSettingsBinding binding;
    private PrefManager prefs;
    private AnalyticsHelper analytics;

    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (binding == null) return;
                if (granted) {
                    applyNotificationPreference(true);
                } else {
                    applyNotificationPreference(false);
                    Toast.makeText(requireContext(),
                            R.string.msg_notification_permission_denied, Toast.LENGTH_SHORT).show();
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentSettingsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        InsetUtils.applyTopInset(binding.toolbar);
        InsetUtils.applyBottomInset(binding.settingsScroll);

        prefs = new PrefManager(requireContext());
        analytics = new AnalyticsHelper(requireContext());
        binding.tvVersion.setText(BuildConfig.VERSION_NAME);
        refreshSummaries();

        binding.rowTheme.setOnClickListener(v -> showThemeDialog());
        binding.rowDynamic.setOnClickListener(v -> toggleDynamicColor());
        binding.switchDynamic.setChecked(prefs.isDynamicColor());
        binding.rowNotifications.setOnClickListener(v -> toggleNotifications());
        binding.switchNotifications.setChecked(
                prefs.isDailyNotificationsEnabled() && NotificationHelper.hasPostPermission(requireContext()));
        binding.rowQuality.setOnClickListener(v -> showQualityDialog());
        binding.rowClearCache.setOnClickListener(v -> clearCache());
        binding.rowAbout.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AboutActivity.class)));
        binding.rowPrivacy.setOnClickListener(v -> openLegal(LegalActivity.TYPE_PRIVACY));
        binding.rowTerms.setOnClickListener(v -> openLegal(LegalActivity.TYPE_TERMS));
        binding.rowFeedback.setOnClickListener(v -> sendFeedback());
        binding.rowRate.setOnClickListener(v -> openPlayStore());
        binding.rowShare.setOnClickListener(v -> shareApp());
    }

    private void refreshSummaries() {
        binding.tvThemeValue.setText(ThemeManager.labelFor(prefs.getThemeMode()));
        binding.tvQualityValue.setText(prefs.getDownloadQuality() == 0
                ? R.string.quality_standard : R.string.quality_high);
    }

    private void showThemeDialog() {
        CharSequence[] items = {
                getString(R.string.theme_system),
                getString(R.string.theme_light),
                getString(R.string.theme_dark),
                getString(R.string.theme_amoled)
        };
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.theme_dialog_title)
                .setSingleChoiceItems(items, prefs.getThemeMode(), (dialog, which) -> {
                    dialog.dismiss();
                    if (which != prefs.getThemeMode()) {
                        prefs.setThemeMode(which);
                        analytics.logThemeChange(which);
                        ThemeManager.applyNightMode(which);
                        requireActivity().recreate();
                    }
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void toggleDynamicColor() {
        boolean enable = !binding.switchDynamic.isChecked();
        if (enable && Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            Toast.makeText(requireContext(),
                    R.string.msg_theme_dynamic_unavailable, Toast.LENGTH_SHORT).show();
            return;
        }
        prefs.setDynamicColor(enable);
        binding.switchDynamic.setChecked(enable);
        requireActivity().recreate();
    }

    private void toggleNotifications() {
        boolean enable = !binding.switchNotifications.isChecked();
        if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && !NotificationHelper.hasPostPermission(requireContext())) {
            prefs.setAskedNotificationPermission(true);
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            return;
        }
        applyNotificationPreference(enable);
    }

    private void applyNotificationPreference(boolean enable) {
        prefs.setDailyNotificationsEnabled(enable);
        binding.switchNotifications.setChecked(enable);
        DailyNotificationScheduler.sync(requireContext());
        analytics.logNotificationToggle(enable);
    }

    private void showQualityDialog() {
        CharSequence[] items = {
                getString(R.string.quality_standard),
                getString(R.string.quality_high)
        };
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.quality_dialog_title)
                .setSingleChoiceItems(items, prefs.getDownloadQuality(), (dialog, which) -> {
                    dialog.dismiss();
                    prefs.setDownloadQuality(which);
                    refreshSummaries();
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void clearCache() {
        Glide.get(requireContext()).clearMemory();
        AppExecutors.get().background().execute(() ->
                Glide.get(requireContext().getApplicationContext()).clearDiskCache());
        Toast.makeText(requireContext(), R.string.msg_cache_cleared, Toast.LENGTH_SHORT).show();
    }

    private void openLegal(int type) {
        Intent intent = new Intent(requireContext(), LegalActivity.class);
        intent.putExtra(LegalActivity.EXTRA_TYPE, type);
        startActivity(intent);
    }

    private void sendFeedback() {
        Intent email = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"));
        email.putExtra(Intent.EXTRA_SUBJECT,
                getString(R.string.feedback_subject, BuildConfig.VERSION_NAME));
        try {
            startActivity(Intent.createChooser(email, getString(R.string.settings_feedback)));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(requireContext(), R.string.error_no_email, Toast.LENGTH_SHORT).show();
        }
    }

    private void openPlayStore() {
        String pkg = requireContext().getPackageName();
        Intent market = new Intent(Intent.ACTION_VIEW, Uri.parse(MARKET_URI + pkg));
        market.addFlags(Intent.FLAG_ACTIVITY_NEW_DOCUMENT | Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
        try {
            startActivity(market);
        } catch (ActivityNotFoundException notInstalled) {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(WEB_URI + pkg)));
            } catch (ActivityNotFoundException noBrowser) {
                Toast.makeText(requireContext(), R.string.error_no_store, Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void shareApp() {
        String pkg = requireContext().getPackageName();
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, getString(R.string.share_app_subject));
        send.putExtra(Intent.EXTRA_TEXT, getString(R.string.share_app_text, pkg));
        startActivity(Intent.createChooser(send, getString(R.string.settings_share)));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
