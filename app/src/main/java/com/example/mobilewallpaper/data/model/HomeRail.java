package com.example.mobilewallpaper.data.model;

import androidx.annotation.StringRes;

import java.util.List;

/**
 * A titled horizontal rail of wallpapers on the home screen (Trending, Popular,
 * Latest, Editor's Choice, …). The {@link #id} lets a "See all" tap rebuild the
 * exact same selection on the collection screen from the cached catalog.
 */
public class HomeRail {

    public static final String ID_FEATURED = "featured";
    public static final String ID_TRENDING = "trending";
    public static final String ID_POPULAR = "popular";
    public static final String ID_LATEST = "latest";
    public static final String ID_EDITORS = "editors";

    public final String id;
    @StringRes
    public final int titleRes;
    public final List<Wallpaper> items;

    public HomeRail(String id, @StringRes int titleRes, List<Wallpaper> items) {
        this.id = id;
        this.titleRes = titleRes;
        this.items = items;
    }
}
