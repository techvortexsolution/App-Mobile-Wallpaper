package com.vortex.visora.wallpaper.data.model;

import java.util.List;

/**
 * The full data payload for the redesigned home screen: a featured hero set, a
 * list of titled rails, and the category list. Built deterministically from the
 * cached catalog by {@link com.vortex.visora.wallpaper.util.HomeContentBuilder}.
 */
public class HomeContent {

    public final List<Wallpaper> featured;
    public final List<HomeRail> rails;
    public final List<Category> categories;

    public HomeContent(List<Wallpaper> featured, List<HomeRail> rails, List<Category> categories) {
        this.featured = featured;
        this.rails = rails;
        this.categories = categories;
    }

    public boolean isEmpty() {
        return featured.isEmpty() && rails.isEmpty() && categories.isEmpty();
    }
}
