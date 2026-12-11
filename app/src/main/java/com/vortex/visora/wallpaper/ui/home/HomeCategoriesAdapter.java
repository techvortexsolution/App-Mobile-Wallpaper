package com.vortex.visora.wallpaper.ui.home;

import android.content.res.Resources;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.CompositePageTransformer;
import androidx.viewpager2.widget.ViewPager2;

import com.vortex.visora.wallpaper.R;
import com.vortex.visora.wallpaper.data.model.Category;
import com.vortex.visora.wallpaper.data.model.HomeContent;
import com.vortex.visora.wallpaper.data.model.HomeRail;
import com.vortex.visora.wallpaper.data.model.Wallpaper;
import com.vortex.visora.wallpaper.databinding.ItemCategoryGridBinding;
import com.vortex.visora.wallpaper.databinding.ItemHomeBannerBinding;
import com.vortex.visora.wallpaper.databinding.ItemHomeRailBinding;
import com.vortex.visora.wallpaper.databinding.ItemHomeSectionHeaderBinding;
import com.vortex.visora.wallpaper.databinding.ItemWallpaperBinding;
import com.vortex.visora.wallpaper.ui.list.WallpaperAdapter;
import com.vortex.visora.wallpaper.util.ImageLoader;
import com.vortex.visora.wallpaper.util.RemoteConfigManager;

import java.util.ArrayList;
import java.util.List;

/**
 * Obsidian Glass Home adapter.
 *
 * <p>In "All" mode it renders: 3D-peek featured carousel -> curated horizontal rails
 * ("Trending now", "Fresh &amp; new") -> section header -> 2-column frosted category
 * grid. When a quick filter chip (Trending / Fresh / Popular) is active, it switches
 * to a 2-column portrait grid of that curated collection.</p>
 */
public class HomeCategoriesAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    public interface Listener extends WallpaperAdapter.OnWallpaperClick {
        void onCategoryClick(int index, @NonNull Category category);
        void onSeeAllRail(@NonNull HomeRail rail);
    }

    private static final int TYPE_BANNER = 0;
    private static final int TYPE_RAIL = 1;
    private static final int TYPE_SECTION_HEADER = 2;
    private static final int TYPE_CATEGORY = 3;
    private static final int TYPE_WALLPAPER = 4;

    private static final long BANNER_INTERVAL_MS = 4200L;
    private static final float WALLPAPER_CELL_RATIO = 1.55f;

    private final Listener listener;
    private final boolean showProBadge;
    private final int wallpaperCellHeightPx;

    private final List<Wallpaper> banner = new ArrayList<>();
    private final List<HomeRail> rails = new ArrayList<>();
    private final List<Category> categories = new ArrayList<>();
    private final List<Wallpaper> filteredWallpapers = new ArrayList<>();
    private boolean showingFilteredGrid;

    private final Handler bannerHandler = new Handler(Looper.getMainLooper());
    private ViewPager2 activePager;
    private boolean paused;

    private final Runnable bannerTick = new Runnable() {
        @Override
        public void run() {
            if (activePager != null && banner.size() > 1) {
                int next = (activePager.getCurrentItem() + 1) % banner.size();
                activePager.setCurrentItem(next, true);
            }
            bannerHandler.postDelayed(this, BANNER_INTERVAL_MS);
        }
    };

    public HomeCategoriesAdapter(@NonNull Listener listener) {
        this.listener = listener;
        this.showProBadge = RemoteConfigManager.getInstance().showProBadge();
        int screenWidth = Resources.getSystem().getDisplayMetrics().widthPixels;
        this.wallpaperCellHeightPx = Math.round((screenWidth / 2f) * WALLPAPER_CELL_RATIO);
    }

    public void setContent(@NonNull HomeContent content) {
        banner.clear();
        banner.addAll(content.featured);

        rails.clear();
        for (HomeRail rail : content.rails) {
            if (rail.items != null && !rail.items.isEmpty()
                    && (HomeRail.ID_TRENDING.equals(rail.id)
                    || HomeRail.ID_LATEST.equals(rail.id))) {
                rails.add(rail);
            }
        }

        categories.clear();
        categories.addAll(content.categories);

        showingFilteredGrid = false;
        filteredWallpapers.clear();
        notifyDataSetChanged();
    }

    public void showAllMode() {
        if (!showingFilteredGrid) return;
        showingFilteredGrid = false;
        filteredWallpapers.clear();
        notifyDataSetChanged();
    }

    public void showFilteredWallpapers(@NonNull List<Wallpaper> items) {
        showingFilteredGrid = true;
        filteredWallpapers.clear();
        filteredWallpapers.addAll(items);
        pauseBanner();
        notifyDataSetChanged();
    }

    private boolean hasBanner() {
        return !showingFilteredGrid && !banner.isEmpty();
    }

    private int bannerCount() {
        return hasBanner() ? 1 : 0;
    }

    private int railsCount() {
        return showingFilteredGrid ? 0 : rails.size();
    }

    private int headerCount() {
        return (!showingFilteredGrid && !categories.isEmpty()) ? 1 : 0;
    }

    private int categoriesStartPosition() {
        return bannerCount() + railsCount() + headerCount();
    }

    public boolean isFullSpan(int position) {
        if (showingFilteredGrid) return false;
        return position < categoriesStartPosition();
    }

    public void resumeBanner() {
        paused = false;
        bannerHandler.removeCallbacks(bannerTick);
        if (!showingFilteredGrid && banner.size() > 1) {
            bannerHandler.postDelayed(bannerTick, BANNER_INTERVAL_MS);
        }
    }

    public void pauseBanner() {
        paused = true;
        bannerHandler.removeCallbacks(bannerTick);
    }

    @Override
    public int getItemViewType(int position) {
        if (showingFilteredGrid) {
            return TYPE_WALLPAPER;
        }
        int offset = 0;
        if (hasBanner()) {
            if (position == 0) return TYPE_BANNER;
            offset = 1;
        }
        if (position < offset + rails.size()) {
            return TYPE_RAIL;
        }
        offset += rails.size();
        if (headerCount() == 1 && position == offset) {
            return TYPE_SECTION_HEADER;
        }
        return TYPE_CATEGORY;
    }

    @Override
    public int getItemCount() {
        if (showingFilteredGrid) {
            return filteredWallpapers.size();
        }
        return categoriesStartPosition() + categories.size();
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        switch (viewType) {
            case TYPE_BANNER:
                return new BannerHolder(ItemHomeBannerBinding.inflate(inflater, parent, false));
            case TYPE_RAIL:
                return new RailHolder(ItemHomeRailBinding.inflate(inflater, parent, false));
            case TYPE_SECTION_HEADER:
                return new SectionHeaderHolder(
                        ItemHomeSectionHeaderBinding.inflate(inflater, parent, false));
            case TYPE_WALLPAPER:
                return new WallpaperHolder(ItemWallpaperBinding.inflate(inflater, parent, false));
            case TYPE_CATEGORY:
            default:
                return new CategoryHolder(ItemCategoryGridBinding.inflate(inflater, parent, false));
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (holder instanceof BannerHolder) {
            ((BannerHolder) holder).bind();
        } else if (holder instanceof RailHolder) {
            int railIndex = position - bannerCount();
            ((RailHolder) holder).bind(rails.get(railIndex));
        } else if (holder instanceof CategoryHolder) {
            int catIndex = position - categoriesStartPosition();
            ((CategoryHolder) holder).bind(categories.get(catIndex));
        } else if (holder instanceof WallpaperHolder) {
            ((WallpaperHolder) holder).bind(filteredWallpapers.get(position));
        }
    }

    @Override
    public void onViewAttachedToWindow(@NonNull RecyclerView.ViewHolder holder) {
        if (holder instanceof BannerHolder && !paused && !showingFilteredGrid) {
            resumeBanner();
        }
    }

    @Override
    public void onViewDetachedFromWindow(@NonNull RecyclerView.ViewHolder holder) {
        if (holder instanceof BannerHolder) {
            bannerHandler.removeCallbacks(bannerTick);
        }
    }

    // ---- Banner header (3D-peek ViewPager2) ----

    class BannerHolder extends RecyclerView.ViewHolder {
        private final ItemHomeBannerBinding binding;
        private final BannerAdapter pagerAdapter;

        BannerHolder(@NonNull ItemHomeBannerBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
            pagerAdapter = new BannerAdapter(listener);
            binding.bannerPager.setAdapter(pagerAdapter);
            binding.bannerPager.setOffscreenPageLimit(3);

            CompositePageTransformer transformer = new CompositePageTransformer();
            transformer.addTransformer((page, position) -> {
                float absPos = Math.abs(position);
                float scale = 0.92f + (1f - Math.min(1f, absPos)) * 0.08f;
                page.setScaleY(scale);
                page.setAlpha(0.70f + (1f - Math.min(1f, absPos)) * 0.30f);
            });
            binding.bannerPager.setPageTransformer(transformer);

            binding.bannerPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
                @Override
                public void onPageSelected(int position) {
                    updateDots(position);
                }

                @Override
                public void onPageScrollStateChanged(int state) {
                    if (state == ViewPager2.SCROLL_STATE_DRAGGING) {
                        bannerHandler.removeCallbacks(bannerTick);
                    } else if (state == ViewPager2.SCROLL_STATE_IDLE && !paused) {
                        resumeBanner();
                    }
                }
            });
        }

        void bind() {
            activePager = binding.bannerPager;
            pagerAdapter.submit(banner);
            buildDots(banner.size());
            updateDots(binding.bannerPager.getCurrentItem());
            if (!paused) resumeBanner();
        }

        private void buildDots(int count) {
            LinearLayout container = binding.bannerDots;
            container.removeAllViews();
            if (count <= 1) return;
            int size = dp(R.dimen.dot_size);
            int margin = dp(R.dimen.dot_margin);
            for (int i = 0; i < count; i++) {
                View dot = new View(container.getContext());
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
                lp.setMargins(margin, 0, margin, 0);
                dot.setLayoutParams(lp);
                dot.setBackgroundResource(R.drawable.bg_dot_inactive);
                container.addView(dot);
            }
        }

        private void updateDots(int active) {
            LinearLayout container = binding.bannerDots;
            int wide = dp(R.dimen.dot_active_width);
            int size = dp(R.dimen.dot_size);
            for (int i = 0; i < container.getChildCount(); i++) {
                View dot = container.getChildAt(i);
                LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) dot.getLayoutParams();
                lp.width = i == active ? wide : size;
                dot.setLayoutParams(lp);
                dot.setBackgroundResource(
                        i == active ? R.drawable.bg_dot_active : R.drawable.bg_dot_inactive);
            }
        }

        private int dp(int dimenRes) {
            return binding.getRoot().getResources().getDimensionPixelSize(dimenRes);
        }
    }

    // ---- Curated horizontal rail ----

    class RailHolder extends RecyclerView.ViewHolder {
        private final ItemHomeRailBinding binding;
        private final RailWallpaperAdapter railAdapter;
        private HomeRail currentRail;

        RailHolder(@NonNull ItemHomeRailBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
            this.railAdapter = new RailWallpaperAdapter(listener);
            binding.rvRail.setLayoutManager(new LinearLayoutManager(
                    binding.getRoot().getContext(), LinearLayoutManager.HORIZONTAL, false));
            binding.rvRail.setNestedScrollingEnabled(false);
            binding.rvRail.setAdapter(railAdapter);
            binding.tvSeeAll.setOnClickListener(v -> {
                if (currentRail != null) {
                    listener.onSeeAllRail(currentRail);
                }
            });
        }

        void bind(@NonNull HomeRail rail) {
            currentRail = rail;
            binding.tvRailTitle.setText(rail.titleRes);
            railAdapter.submit(rail.items);
        }
    }

    // ---- Section header ----

    static class SectionHeaderHolder extends RecyclerView.ViewHolder {
        SectionHeaderHolder(@NonNull ItemHomeSectionHeaderBinding binding) {
            super(binding.getRoot());
        }
    }

    // ---- Category card ----

    class CategoryHolder extends RecyclerView.ViewHolder {
        private final ItemCategoryGridBinding binding;

        CategoryHolder(@NonNull ItemCategoryGridBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
            binding.getRoot().setOnClickListener(v -> {
                int pos = getBindingAdapterPosition();
                if (pos == RecyclerView.NO_POSITION) return;
                int index = pos - categoriesStartPosition();
                if (index >= 0 && index < categories.size()) {
                    listener.onCategoryClick(index, categories.get(index));
                }
            });
        }

        void bind(@NonNull Category category) {
            binding.tvCategoryName.setText(category.getCategoryName());
            binding.tvCategoryCount.setText(binding.getRoot().getResources().getQuantityString(
                    R.plurals.wallpaper_count, category.getWallpaperCount(),
                    category.getWallpaperCount()));
            ImageLoader.load(binding.ivCategory, category.getCategoryImage());
        }
    }

    // ---- Filtered wallpaper cell ----

    class WallpaperHolder extends RecyclerView.ViewHolder {
        private final ItemWallpaperBinding binding;

        WallpaperHolder(@NonNull ItemWallpaperBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
            binding.getRoot().setOnClickListener(v -> {
                int pos = getBindingAdapterPosition();
                if (pos >= 0 && pos < filteredWallpapers.size()) {
                    listener.onWallpaperClick(filteredWallpapers.get(pos));
                }
            });
        }

        void bind(@NonNull Wallpaper wallpaper) {
            ViewGroup.LayoutParams lp = binding.ivWallpaper.getLayoutParams();
            if (lp.height != wallpaperCellHeightPx) {
                lp.height = wallpaperCellHeightPx;
                binding.ivWallpaper.setLayoutParams(lp);
            }
            binding.tvPro.setVisibility(showProBadge && wallpaper.isPro() ? View.VISIBLE : View.GONE);
            ImageLoader.loadWithProgress(
                    binding.ivWallpaper, wallpaper.getImageUrl(), binding.wallpaperLoading);
        }
    }
}
