package com.example.mobilewallpaper.data.local;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;

import com.example.mobilewallpaper.data.model.Wallpaper;
import com.example.mobilewallpaper.util.Constants;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Persists the wallpapers a user has recently opened, most-recent first, so the
 * home screen can surface a "Recently viewed" rail and "Continue browsing".
 *
 * <p>Backed by a small JSON blob in SharedPreferences (capped) rather than SQLite —
 * the list is short-lived, ordered, and cheap to serialize.</p>
 */
public final class RecentlyViewedStore {

    private static final int MAX_ITEMS = 40;

    private static volatile RecentlyViewedStore instance;
    private final SharedPreferences prefs;

    private RecentlyViewedStore(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static RecentlyViewedStore getInstance(Context context) {
        if (instance == null) {
            synchronized (RecentlyViewedStore.class) {
                if (instance == null) {
                    instance = new RecentlyViewedStore(context);
                }
            }
        }
        return instance;
    }

    /** Records a viewed wallpaper, moving it to the front and de-duplicating. */
    public void add(@NonNull Wallpaper wallpaper) {
        if (wallpaper.getImageUrl() == null) return;
        List<Wallpaper> items = getAll();
        String id = wallpaper.stableId();
        for (int i = items.size() - 1; i >= 0; i--) {
            if (id.equals(items.get(i).stableId())) {
                items.remove(i);
            }
        }
        items.add(0, wallpaper);
        while (items.size() > MAX_ITEMS) {
            items.remove(items.size() - 1);
        }
        persist(items);
    }

    /** Returns recently viewed wallpapers, most-recent first (possibly empty). */
    @NonNull
    public List<Wallpaper> getAll() {
        List<Wallpaper> result = new ArrayList<>();
        String raw = prefs.getString(Constants.KEY_RECENTLY_VIEWED, null);
        if (raw == null) return result;
        try {
            JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                String url = obj.optString("url", null);
                if (url == null) continue;
                result.add(new Wallpaper(url, obj.optBoolean("pro", false),
                        obj.optString("cat", null)));
            }
        } catch (Exception ignored) {
            // Corrupt blob — treat as empty.
        }
        return result;
    }

    public void clear() {
        prefs.edit().remove(Constants.KEY_RECENTLY_VIEWED).apply();
    }

    private void persist(@NonNull List<Wallpaper> items) {
        JSONArray array = new JSONArray();
        for (Wallpaper w : items) {
            try {
                JSONObject obj = new JSONObject();
                obj.put("url", w.getImageUrl());
                obj.put("pro", w.isPro());
                obj.put("cat", w.getCategoryName());
                array.put(obj);
            } catch (Exception ignored) {
                // Skip an entry that fails to serialize.
            }
        }
        prefs.edit().putString(Constants.KEY_RECENTLY_VIEWED, array.toString()).apply();
    }
}
