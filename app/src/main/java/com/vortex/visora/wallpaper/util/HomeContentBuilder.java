package com.vortex.visora.wallpaper.util;

import androidx.annotation.NonNull;

import com.vortex.visora.wallpaper.R;
import com.vortex.visora.wallpaper.data.model.Category;
import com.vortex.visora.wallpaper.data.model.HomeContent;
import com.vortex.visora.wallpaper.data.model.HomeRail;
import com.vortex.visora.wallpaper.data.model.Wallpaper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Turns the flat catalog into the home screen's editorial sections.
 *
 * <p>The catalog carries no popularity/recency metadata, so instead of faking
 * counts we produce <em>stable, varied curated selections</em>: each rail is a
 * deterministic re-ordering of the catalog seeded by a per-rail salt (so the order
 * is consistent between launches but different per section). "Latest" honestly
 * reflects catalog order (newer entries are appended last upstream).</p>
 */
public final class HomeContentBuilder {

    private static final int FEATURED_COUNT = 6;
    private static final int RAIL_COUNT = 15;

    private HomeContentBuilder() {
    }

    @NonNull
    public static HomeContent build(@NonNull List<Category> categories) {
        List<Wallpaper> all = flatten(categories);

        List<Wallpaper> featured = deterministicOrder(all, HomeRail.ID_FEATURED, FEATURED_COUNT);

        List<HomeRail> rails = new ArrayList<>();
        rails.add(new HomeRail(HomeRail.ID_TRENDING, R.string.home_trending,
                deterministicOrder(all, HomeRail.ID_TRENDING, RAIL_COUNT)));
        rails.add(new HomeRail(HomeRail.ID_LATEST, R.string.home_latest,
                latest(all, RAIL_COUNT)));
        rails.add(new HomeRail(HomeRail.ID_POPULAR, R.string.home_popular,
                deterministicOrder(all, HomeRail.ID_POPULAR, RAIL_COUNT)));
        rails.add(new HomeRail(HomeRail.ID_EDITORS, R.string.home_editors,
                deterministicOrder(all, HomeRail.ID_EDITORS, RAIL_COUNT)));

        return new HomeContent(featured, rails, new ArrayList<>(categories));
    }

    /** Rebuilds a single rail's full (uncapped) list, for the "See all" screen. */
    @NonNull
    public static List<Wallpaper> fullRail(@NonNull List<Category> categories, String railId) {
        List<Wallpaper> all = flatten(categories);
        if (HomeRail.ID_LATEST.equals(railId)) {
            return latest(all, all.size());
        }
        return deterministicOrder(all, railId, all.size());
    }

    @NonNull
    private static List<Wallpaper> flatten(@NonNull List<Category> categories) {
        List<Wallpaper> all = new ArrayList<>();
        for (Category category : categories) {
            if (category.getWallpapers() == null) continue;
            for (Wallpaper w : category.getWallpapers()) {
                if (w != null && w.getImageUrl() != null) {
                    all.add(w);
                }
            }
        }
        return all;
    }

    /** Newest-first: the flatten order follows catalog order, so reverse it. */
    @NonNull
    private static List<Wallpaper> latest(@NonNull List<Wallpaper> all, int limit) {
        List<Wallpaper> copy = new ArrayList<>(all);
        Collections.reverse(copy);
        return cap(copy, limit);
    }

    /**
     * Stable pseudo-random ordering seeded by a per-rail salt. Uses the hash of
     * (salt + stableId) so the sequence is deterministic across launches but
     * distinct for each rail.
     */
    @NonNull
    private static List<Wallpaper> deterministicOrder(@NonNull List<Wallpaper> all,
                                                      String salt, int limit) {
        List<Wallpaper> copy = new ArrayList<>(all);
        Comparator<Wallpaper> byHash = Comparator.comparingInt(
                w -> (salt + '#' + w.stableId()).hashCode());
        Collections.sort(copy, byHash);
        return cap(copy, limit);
    }

    @NonNull
    private static List<Wallpaper> cap(@NonNull List<Wallpaper> list, int limit) {
        if (limit >= list.size()) return list;
        return new ArrayList<>(list.subList(0, Math.max(0, limit)));
    }
}
