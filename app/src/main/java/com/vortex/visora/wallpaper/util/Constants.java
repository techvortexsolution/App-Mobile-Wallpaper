package com.vortex.visora.wallpaper.util;

/**
 * Centralized keys and constants. Keeps magic strings out of the rest of the code.
 */
public final class Constants {

    private Constants() {
    }

    // SharedPreferences
    public static final String PREFS_NAME = "mobile_wallpaper_prefs";
    public static final String KEY_LAST_CATEGORY = "last_selected_category";
    public static final String KEY_ONBOARDED = "has_onboarded";
    public static final String KEY_LIVE_VIDEO_PATH = "live_video_path";
    public static final String KEY_LIVE_VERSION = "live_version";
    public static final String KEY_THEME_MODE = "theme_mode";
    public static final String KEY_DYNAMIC_COLOR = "dynamic_color";
    public static final String KEY_DOWNLOAD_QUALITY = "download_quality";
    public static final String KEY_RECENTLY_VIEWED = "recently_viewed";
    public static final String KEY_SEARCH_HISTORY = "search_history";
    public static final String KEY_DAILY_NOTIFICATIONS = "daily_notifications_enabled";
    public static final String KEY_NOTIF_PERMISSION_ASKED = "notif_permission_asked";
    public static final String KEY_FCM_TOPIC_SUBSCRIBED = "fcm_topic_subscribed";

    // Remote Config keys (defaults in res/xml/remote_config_defaults.xml)
    public static final String RC_DB_ROOT_PATH = "db_root_path";
    public static final String RC_GRID_SPAN_COUNT = "grid_span_count";
    public static final String RC_SHOW_PRO_BADGE = "show_pro_badge";
    public static final String RC_SPLASH_MIN_DURATION = "splash_min_duration_ms";

    // Fallback DB root if Remote Config is unavailable
    public static final String DEFAULT_DB_ROOT = "categories";

    // How long the splash stays on screen before navigating to Home (milliseconds).
    public static final long SPLASH_DURATION_MS = 4000L;

    // Intent extras
    public static final String EXTRA_CATEGORY_INDEX = "extra_category_index";
    public static final String EXTRA_WALLPAPER = "extra_wallpaper";
    public static final String EXTRA_LIVE_WALLPAPER = "extra_live_wallpaper";
    public static final String EXTRA_COLLECTION_TITLE = "extra_collection_title";
    public static final String EXTRA_SECTION_ID = "extra_section_id";
    public static final String EXTRA_WALLPAPERS = "extra_wallpapers";
    public static final String EXTRA_FROM_NOTIFICATION = "extra_from_notification";

    // Notifications & FCM
    public static final String CHANNEL_DAILY_PICKS = "visora_daily_picks";
    public static final String CHANNEL_PUSH_UPDATES = "visora_push_updates";
    public static final String FCM_TOPIC_ALL = "all_wallpapers";

    // Analytics events
    public static final String EVENT_CATEGORY_OPEN = "category_open";
    public static final String EVENT_WALLPAPER_OPEN = "wallpaper_open";
    public static final String EVENT_WALLPAPER_SET = "wallpaper_set";
    public static final String EVENT_WALLPAPER_SHARE = "wallpaper_share";
    public static final String EVENT_WALLPAPER_DOWNLOAD = "wallpaper_download";
    public static final String EVENT_FAVORITE_TOGGLE = "favorite_toggle";
    public static final String EVENT_LIVE_OPEN = "live_wallpaper_open";
    public static final String EVENT_LIVE_SET = "live_wallpaper_set";
    public static final String EVENT_LIVE_SHARE = "live_wallpaper_share";
    public static final String EVENT_LIVE_DOWNLOAD = "live_wallpaper_download";
    public static final String EVENT_FILTER_SELECT = "home_filter_select";
    public static final String EVENT_THEME_CHANGE = "theme_change";
    public static final String EVENT_NOTIFICATION_TOGGLE = "notification_toggle";
    public static final String EVENT_NOTIFICATION_OPEN = "notification_open";
    public static final String EVENT_IN_APP_UPDATE = "in_app_update";
    public static final String EVENT_EXIT_CONFIRMED = "app_exit_confirmed";

    // Analytics params
    public static final String PARAM_CATEGORY = "category_name";
    public static final String PARAM_TARGET = "target";
    public static final String PARAM_IS_FAVORITE = "is_favorite";
    public static final String PARAM_LIVE_NAME = "live_name";
    public static final String PARAM_FILTER = "filter";
    public static final String PARAM_THEME_MODE = "theme_mode";
    public static final String PARAM_ENABLED = "enabled";
    public static final String PARAM_UPDATE_STATUS = "status";
    public static final String PARAM_NOTIFICATION_TYPE = "notification_type";
}
