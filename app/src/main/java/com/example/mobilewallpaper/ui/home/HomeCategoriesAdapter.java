package com.example.mobilewallpaper.ui.home;

import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.example.mobilewallpaper.R;
import com.example.mobilewallpaper.data.model.Category;
import com.example.mobilewallpaper.data.model.Wallpaper;
import com.example.mobilewallpaper.databinding.ItemCategoryGridBinding;
import com.example.mobilewallpaper.databinding.ItemHomeBannerBinding;
import com.example.mobilewallpaper.ui.list.WallpaperAdapter;
import com.example.mobilewallpaper.util.ImageLoader;

import java.util.ArrayList;
import java.util.List;

/**
 * Minimal home grid: a full-span auto-scrolling banner header followed by a
 * portrait (2:3) grid of every category. No extra sections.
 */
public class HomeCategoriesAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    public interface Listener extends WallpaperAdapter.OnWallpaperClick {
        void onCategoryClick(int index, @NonNull Category category);
    }

    private static final int TYPE_BANNER = 0;
    private static final int TYPE_CATEGORY = 1;
    private static final long BANNER_INTERVAL_MS = 4200L;

    private final Listener listener;
    private final List<Wallpaper> banner = new ArrayList<>();
    private final List<Category> categories = new ArrayList<>();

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
    }

    public void setContent(@NonNull List<Wallpaper> bannerItems, @NonNull List<Category> cats) {
        banner.clear();
        banner.addAll(bannerItems);
        categories.clear();
        categories.addAll(cats);
        notifyDataSetChanged();
    }

    private boolean hasBanner() {
        return !banner.isEmpty();
    }

    public boolean isFullSpan(int position) {
        return hasBanner() && position == 0;
    }

    public void resumeBanner() {
        paused = false;
        bannerHandler.removeCallbacks(bannerTick);
        if (banner.size() > 1) {
            bannerHandler.postDelayed(bannerTick, BANNER_INTERVAL_MS);
        }
    }

    public void pauseBanner() {
        paused = true;
        bannerHandler.removeCallbacks(bannerTick);
    }

    @Override
    public int getItemViewType(int position) {
        return isFullSpan(position) ? TYPE_BANNER : TYPE_CATEGORY;
    }

    @Override
    public int getItemCount() {
        return (hasBanner() ? 1 : 0) + categories.size();
    }

    private Category categoryAt(int position) {
        return categories.get(position - (hasBanner() ? 1 : 0));
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_BANNER) {
            return new BannerHolder(ItemHomeBannerBinding.inflate(inflater, parent, false));
        }
        return new CategoryHolder(ItemCategoryGridBinding.inflate(inflater, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (holder instanceof BannerHolder) {
            ((BannerHolder) holder).bind();
        } else {
            ((CategoryHolder) holder).bind(categoryAt(position), position - (hasBanner() ? 1 : 0));
        }
    }

    @Override
    public void onViewAttachedToWindow(@NonNull RecyclerView.ViewHolder holder) {
        if (holder instanceof BannerHolder && !paused) {
            resumeBanner();
        }
    }

    @Override
    public void onViewDetachedFromWindow(@NonNull RecyclerView.ViewHolder holder) {
        if (holder instanceof BannerHolder) {
            bannerHandler.removeCallbacks(bannerTick);
        }
    }

    // ---- Banner header ----

    class BannerHolder extends RecyclerView.ViewHolder {
        private final ItemHomeBannerBinding binding;
        private final BannerAdapter pagerAdapter;

        BannerHolder(@NonNull ItemHomeBannerBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
            pagerAdapter = new BannerAdapter(listener);
            binding.bannerPager.setAdapter(pagerAdapter);
            binding.bannerPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
                @Override
                public void onPageSelected(int position) {
                    updateDots(position);
                }

                @Override
                public void onPageScrollStateChanged(int state) {
                    // Pause auto-advance while the user is dragging.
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

    // ---- Category card ----

    class CategoryHolder extends RecyclerView.ViewHolder {
        private final ItemCategoryGridBinding binding;

        CategoryHolder(@NonNull ItemCategoryGridBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
            binding.getRoot().setOnClickListener(v -> {
                int pos = getBindingAdapterPosition();
                if (pos == RecyclerView.NO_POSITION) return;
                int index = pos - (hasBanner() ? 1 : 0);
                if (index >= 0 && index < categories.size()) {
                    listener.onCategoryClick(index, categories.get(index));
                }
            });
        }

        void bind(@NonNull Category category, int index) {
            binding.tvCategoryName.setText(category.getCategoryName());
            binding.tvCategoryCount.setText(binding.getRoot().getResources().getQuantityString(
                    R.plurals.wallpaper_count, category.getWallpaperCount(),
                    category.getWallpaperCount()));
            ImageLoader.load(binding.ivCategory, category.getCategoryImage());
        }
    }
}
