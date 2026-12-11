package com.vortex.visora.wallpaper.data.local;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import androidx.annotation.NonNull;

import com.vortex.visora.wallpaper.util.Constants;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.List;

/**
 * Stores the user's recent search terms (most-recent first, de-duplicated, capped)
 * in SharedPreferences so the search screen can offer quick re-search.
 */
public final class SearchHistoryStore {

    private static final int MAX_ITEMS = 10;

    private static volatile SearchHistoryStore instance;
    private final SharedPreferences prefs;

    private SearchHistoryStore(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static SearchHistoryStore getInstance(Context context) {
        if (instance == null) {
            synchronized (SearchHistoryStore.class) {
                if (instance == null) {
                    instance = new SearchHistoryStore(context);
                }
            }
        }
        return instance;
    }

    public void add(String term) {
        if (term == null) return;
        String trimmed = term.trim();
        if (TextUtils.isEmpty(trimmed)) return;
        List<String> items = getAll();
        for (int i = items.size() - 1; i >= 0; i--) {
            if (items.get(i).equalsIgnoreCase(trimmed)) {
                items.remove(i);
            }
        }
        items.add(0, trimmed);
        while (items.size() > MAX_ITEMS) {
            items.remove(items.size() - 1);
        }
        persist(items);
    }

    @NonNull
    public List<String> getAll() {
        List<String> result = new ArrayList<>();
        String raw = prefs.getString(Constants.KEY_SEARCH_HISTORY, null);
        if (raw == null) return result;
        try {
            JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length(); i++) {
                String s = array.optString(i, null);
                if (s != null) result.add(s);
            }
        } catch (Exception ignored) {
            // Corrupt blob — treat as empty.
        }
        return result;
    }

    public void clear() {
        prefs.edit().remove(Constants.KEY_SEARCH_HISTORY).apply();
    }

    private void persist(@NonNull List<String> items) {
        JSONArray array = new JSONArray();
        for (String s : items) {
            array.put(s);
        }
        prefs.edit().putString(Constants.KEY_SEARCH_HISTORY, array.toString()).apply();
    }
}
