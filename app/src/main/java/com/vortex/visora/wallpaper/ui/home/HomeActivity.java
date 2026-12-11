package com.vortex.visora.wallpaper.ui.home;

import android.Manifest;
import android.content.Intent;
import android.content.res.TypedArray;
import android.os.Build;
import android.os.Bundle;
import android.transition.AutoTransition;
import android.transition.TransitionManager;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.IntentSenderRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.vortex.visora.wallpaper.R;
import com.vortex.visora.wallpaper.data.local.PrefManager;
import com.vortex.visora.wallpaper.databinding.ActivityHomeBinding;
import com.vortex.visora.wallpaper.notifications.DailyNotificationScheduler;
import com.vortex.visora.wallpaper.notifications.NotificationHelper;
import com.vortex.visora.wallpaper.ui.base.BaseActivity;
import com.vortex.visora.wallpaper.ui.favorite.FavoriteFragment;
import com.vortex.visora.wallpaper.ui.live.LiveWallpaperFragment;
import com.vortex.visora.wallpaper.ui.settings.SettingsFragment;
import com.vortex.visora.wallpaper.util.AnalyticsHelper;
import com.vortex.visora.wallpaper.util.Constants;
import com.vortex.visora.wallpaper.util.DialogUtils;
import com.vortex.visora.wallpaper.util.InAppUpdateHelper;

/**
 * Bottom-nav shell hosting the four top-level tabs (Wallpapers, Live, Favorites,
 * Settings) as fragments. Uses an Obsidian Glass floating dock whose active tab
 * smoothly expands into a labelled indigo pill, and hosts In-App Updates,
 * notification permission setup, and Exit confirmation.
 */
public class HomeActivity extends BaseActivity {

    private static final String TAG_WALLPAPERS = "tab_wallpapers";
    private static final String TAG_LIVE = "tab_live";
    private static final String TAG_FAVORITES = "tab_favorites";
    private static final String TAG_SETTINGS = "tab_settings";
    private static final String STATE_SELECTED = "selected_tab";

    private ActivityHomeBinding binding;
    private AnalyticsHelper analytics;
    private InAppUpdateHelper updateHelper;

    private Fragment wallpapersFragment;
    private Fragment liveFragment;
    private Fragment favoritesFragment;
    private Fragment settingsFragment;
    private Fragment activeFragment;

    private LinearLayout[] navItems;
    private ImageView[] navIcons;
    private TextView[] navLabels;
    private int selectedTab = 0;

    private final ActivityResultLauncher<IntentSenderRequest> updateLauncher =
            registerForActivityResult(new ActivityResultContracts.StartIntentSenderForResult(),
                    result -> {
                        if (updateHelper != null) {
                            updateHelper.onActivityResult(result.getResultCode());
                        }
                    });

    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    DailyNotificationScheduler.sync(this);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        enableEdgeToEdge();
        super.onCreate(savedInstanceState);
        binding = ActivityHomeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        applyBottomInsetMargin(binding.bottomNav.getRoot());

        analytics = new AnalyticsHelper(this);
        updateHelper = new InAppUpdateHelper(this, updateLauncher, binding.bottomNav.getRoot());

        navItems = new LinearLayout[]{
                binding.bottomNav.navWallpapers,
                binding.bottomNav.navLive,
                binding.bottomNav.navFavorites,
                binding.bottomNav.navSettings
        };
        navIcons = new ImageView[]{
                binding.bottomNav.ivNavWallpapers,
                binding.bottomNav.ivNavLive,
                binding.bottomNav.ivNavFavorites,
                binding.bottomNav.ivNavSettings
        };
        navLabels = new TextView[]{
                binding.bottomNav.tvNavWallpapers,
                binding.bottomNav.tvNavLive,
                binding.bottomNav.tvNavFavorites,
                binding.bottomNav.tvNavSettings
        };

        setupFragments(savedInstanceState);
        setupNav();
        setupBackPress();

        if (savedInstanceState != null) {
            selectedTab = savedInstanceState.getInt(STATE_SELECTED, 0);
        }
        selectTab(selectedTab, false);

        logNotificationLaunch(getIntent());
        requestNotificationPermissionIfNeeded();
        updateHelper.checkForUpdate();
    }

    @Override
    protected void onNewIntent(@NonNull Intent intent) {
        super.onNewIntent(intent);
        logNotificationLaunch(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (updateHelper != null) {
            updateHelper.onResume();
        }
    }

    @Override
    protected void onDestroy() {
        if (updateHelper != null) {
            updateHelper.onDestroy();
        }
        super.onDestroy();
    }

    private void logNotificationLaunch(Intent intent) {
        if (intent == null) return;
        String source = intent.getStringExtra(Constants.EXTRA_FROM_NOTIFICATION);
        if (source != null) {
            analytics.logNotificationOpen(source);
            intent.removeExtra(Constants.EXTRA_FROM_NOTIFICATION);
        }
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return;
        if (NotificationHelper.hasPostPermission(this)) return;
        PrefManager prefs = new PrefManager(this);
        if (prefs.hasAskedNotificationPermission()) return;
        prefs.setAskedNotificationPermission(true);
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
    }

    /** Allows child fragments (e.g. Home Live chip) to switch top-level tabs. */
    public void openTab(int index) {
        selectTab(index, true);
    }

    private void setupFragments(Bundle savedInstanceState) {
        FragmentManager fm = getSupportFragmentManager();

        wallpapersFragment = fm.findFragmentByTag(TAG_WALLPAPERS);
        liveFragment = fm.findFragmentByTag(TAG_LIVE);
        favoritesFragment = fm.findFragmentByTag(TAG_FAVORITES);
        settingsFragment = fm.findFragmentByTag(TAG_SETTINGS);

        if (savedInstanceState == null) {
            wallpapersFragment = new WallpaperFragment();
            liveFragment = new LiveWallpaperFragment();
            favoritesFragment = new FavoriteFragment();
            settingsFragment = new SettingsFragment();

            fm.beginTransaction()
                    .add(R.id.fragmentContainer, wallpapersFragment, TAG_WALLPAPERS)
                    .add(R.id.fragmentContainer, liveFragment, TAG_LIVE)
                    .add(R.id.fragmentContainer, favoritesFragment, TAG_FAVORITES)
                    .add(R.id.fragmentContainer, settingsFragment, TAG_SETTINGS)
                    .hide(liveFragment)
                    .hide(favoritesFragment)
                    .hide(settingsFragment)
                    .commit();
        }
        activeFragment = wallpapersFragment;
    }

    private void setupNav() {
        binding.bottomNav.navWallpapers.setOnClickListener(v -> selectTab(0, true));
        binding.bottomNav.navLive.setOnClickListener(v -> selectTab(1, true));
        binding.bottomNav.navFavorites.setOnClickListener(v -> selectTab(2, true));
        binding.bottomNav.navSettings.setOnClickListener(v -> selectTab(3, true));
    }

    private void selectTab(int index, boolean animate) {
        Fragment target = fragmentForIndex(index);
        if (target == null) return;

        if (activeFragment != null && activeFragment != target) {
            FragmentTransaction tx = getSupportFragmentManager().beginTransaction();
            tx.hide(activeFragment).show(target).commit();
        }
        activeFragment = target;
        selectedTab = index;

        if (animate) {
            AutoTransition transition = new AutoTransition();
            transition.setDuration(180);
            TransitionManager.beginDelayedTransition(binding.bottomNav.bottomNavRow, transition);
        }

        int activeColor = ContextCompat.getColor(this, R.color.white);
        int inactiveColor = resolveAttrColor(com.google.android.material.R.attr.colorOnSurfaceVariant);

        for (int i = 0; i < navItems.length; i++) {
            boolean active = i == index;
            LinearLayout item = navItems[i];
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) item.getLayoutParams();
            lp.width = active ? ViewGroup.LayoutParams.WRAP_CONTENT : 0;
            lp.weight = active ? 0f : 1f;
            item.setLayoutParams(lp);
            item.setSelected(active);
            item.setBackgroundResource(active ? R.drawable.bg_bottom_nav_pill : 0);

            navIcons[i].setColorFilter(active ? activeColor : inactiveColor);
            navLabels[i].setVisibility(active ? View.VISIBLE : View.GONE);
        }

        analytics.logScreenView(screenNameForTab(index));
    }

    private String screenNameForTab(int index) {
        switch (index) {
            case 1:
                return "live_wallpapers";
            case 2:
                return "library";
            case 3:
                return "settings";
            case 0:
            default:
                return "explore";
        }
    }

    private int resolveAttrColor(int attr) {
        TypedArray a = obtainStyledAttributes(new int[]{attr});
        int color = a.getColor(0, 0);
        a.recycle();
        return color;
    }

    private Fragment fragmentForIndex(int index) {
        switch (index) {
            case 1:
                return liveFragment;
            case 2:
                return favoritesFragment;
            case 3:
                return settingsFragment;
            case 0:
            default:
                return wallpapersFragment;
        }
    }

    private void setupBackPress() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (selectedTab != 0) {
                    selectTab(0, true);
                } else {
                    DialogUtils.showExit(HomeActivity.this, HomeActivity.this::finishAffinity);
                }
            }
        });
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_SELECTED, selectedTab);
    }
}
