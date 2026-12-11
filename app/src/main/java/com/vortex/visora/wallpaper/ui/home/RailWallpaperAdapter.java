package com.vortex.visora.wallpaper.ui.home;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.vortex.visora.wallpaper.data.model.Wallpaper;
import com.vortex.visora.wallpaper.databinding.ItemRailWallpaperBinding;
import com.vortex.visora.wallpaper.ui.list.WallpaperAdapter;
import com.vortex.visora.wallpaper.util.ImageLoader;
import com.vortex.visora.wallpaper.util.RemoteConfigManager;

import java.util.ArrayList;
import java.util.List;

/**
 * Horizontal rail of wallpaper cards used by the home rails (Trending, Popular,
 * Latest, Editor's Choice, Recently viewed).
 */
public class RailWallpaperAdapter extends RecyclerView.Adapter<RailWallpaperAdapter.RailViewHolder> {

    private final WallpaperAdapter.OnWallpaperClick clickListener;
    private final boolean showProBadge;
    private final List<Wallpaper> items = new ArrayList<>();

    public RailWallpaperAdapter(@NonNull WallpaperAdapter.OnWallpaperClick clickListener) {
        this.clickListener = clickListener;
        this.showProBadge = RemoteConfigManager.getInstance().showProBadge();
    }

    public void submit(@NonNull List<Wallpaper> data) {
        items.clear();
        items.addAll(data);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public RailViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemRailWallpaperBinding binding = ItemRailWallpaperBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new RailViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull RailViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    class RailViewHolder extends RecyclerView.ViewHolder {
        private final ItemRailWallpaperBinding binding;

        RailViewHolder(@NonNull ItemRailWallpaperBinding binding) {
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
            binding.tvPro.setVisibility(
                    showProBadge && wallpaper.isPro() ? View.VISIBLE : View.GONE);
            ImageLoader.loadWithProgress(
                    binding.ivWallpaper, wallpaper.getImageUrl(), binding.wallpaperLoading);
        }
    }
}
