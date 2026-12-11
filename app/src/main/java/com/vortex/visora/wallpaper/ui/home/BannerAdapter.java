package com.vortex.visora.wallpaper.ui.home;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.vortex.visora.wallpaper.data.model.Wallpaper;
import com.vortex.visora.wallpaper.databinding.ItemBannerPageBinding;
import com.vortex.visora.wallpaper.ui.list.WallpaperAdapter;
import com.vortex.visora.wallpaper.util.ImageLoader;

import java.util.ArrayList;
import java.util.List;

/**
 * ViewPager2 adapter for the single home banner carousel. Each page is one featured
 * wallpaper with its category name; tapping opens the wallpaper.
 */
public class BannerAdapter extends RecyclerView.Adapter<BannerAdapter.BannerViewHolder> {

    private final WallpaperAdapter.OnWallpaperClick clickListener;
    private final List<Wallpaper> items = new ArrayList<>();

    public BannerAdapter(@NonNull WallpaperAdapter.OnWallpaperClick clickListener) {
        this.clickListener = clickListener;
    }

    public void submit(@NonNull List<Wallpaper> data) {
        items.clear();
        items.addAll(data);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public BannerViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemBannerPageBinding binding = ItemBannerPageBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new BannerViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull BannerViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    class BannerViewHolder extends RecyclerView.ViewHolder {
        private final ItemBannerPageBinding binding;

        BannerViewHolder(@NonNull ItemBannerPageBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
            binding.getRoot().setOnClickListener(v -> {
                int pos = getBindingAdapterPosition();
                if (pos != RecyclerView.NO_POSITION) {
                    clickListener.onWallpaperClick(items.get(pos));
                }
            });
        }

        void bind(@NonNull Wallpaper wallpaper) {
            String category = wallpaper.getCategoryName();
            binding.tvBannerTitle.setText(category == null ? "" : category);
            ImageLoader.loadBlurredBackground(binding.ivBannerBg, wallpaper.getImageUrl());
            ImageLoader.loadTransparent(binding.ivBanner, wallpaper.getImageUrl());
        }
    }
}
