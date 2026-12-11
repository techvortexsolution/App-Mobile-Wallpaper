package com.vortex.visora.wallpaper.ui.favorite;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;

import com.vortex.visora.wallpaper.R;
import com.vortex.visora.wallpaper.data.local.DownloadsDbHelper;
import com.vortex.visora.wallpaper.data.local.FavoriteDbHelper;
import com.vortex.visora.wallpaper.data.model.Wallpaper;
import com.vortex.visora.wallpaper.databinding.FragmentFavoriteBinding;
import com.vortex.visora.wallpaper.ui.common.GridSpacingItemDecoration;
import com.vortex.visora.wallpaper.ui.detail.WallpaperDetailActivity;
import com.vortex.visora.wallpaper.ui.list.WallpaperAdapter;
import com.vortex.visora.wallpaper.util.AppExecutors;
import com.vortex.visora.wallpaper.util.Constants;
import com.vortex.visora.wallpaper.util.InsetUtils;
import com.vortex.visora.wallpaper.util.RemoteConfigManager;

import java.util.List;

/**
 * Library tab: the user's Saved (favorited) and Downloaded wallpapers, switched with
 * a segmented control. Both are persisted locally (SQLite) and queried off the main
 * thread. Reloads on resume so changes made elsewhere are reflected.
 */
public class FavoriteFragment extends Fragment implements WallpaperAdapter.OnWallpaperClick {

    private FragmentFavoriteBinding binding;
    private WallpaperAdapter adapter;
    private FavoriteDbHelper favoriteDb;
    private DownloadsDbHelper downloadsDb;
    private boolean showingDownloads;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentFavoriteBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        InsetUtils.applyTopInset(binding.toolbar);
        InsetUtils.applyBottomInset(binding.rvFavorites);

        favoriteDb = FavoriteDbHelper.getInstance(requireContext());
        downloadsDb = DownloadsDbHelper.getInstance(requireContext());

        int spanCount = RemoteConfigManager.getInstance().getGridSpanCount();
        adapter = new WallpaperAdapter(this);
        binding.rvFavorites.setLayoutManager(
                new StaggeredGridLayoutManager(spanCount, StaggeredGridLayoutManager.VERTICAL));
        binding.rvFavorites.addItemDecoration(new GridSpacingItemDecoration(
                getResources().getDimensionPixelSize(R.dimen.grid_gap)));
        binding.rvFavorites.setAdapter(adapter);

        binding.segment.check(R.id.btnSaved);
        binding.segment.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            showingDownloads = checkedId == R.id.btnDownloads;
            load();
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        final boolean downloads = showingDownloads;
        AppExecutors.get().background().execute(() -> {
            List<Wallpaper> items = downloads
                    ? downloadsDb.getAllDownloads()
                    : favoriteDb.getAllFavorites();
            AppExecutors.get().mainThread().execute(() -> {
                if (binding == null || downloads != showingDownloads) return;
                if (items.isEmpty()) {
                    showEmpty(downloads);
                } else {
                    binding.stateView.getRoot().setVisibility(View.GONE);
                    binding.rvFavorites.setVisibility(View.VISIBLE);
                }
                adapter.submitList(items);
            });
        });
    }

    private void showEmpty(boolean downloads) {
        binding.rvFavorites.setVisibility(View.GONE);
        binding.stateView.getRoot().setVisibility(View.VISIBLE);
        binding.stateView.ivState.setImageResource(
                downloads ? R.drawable.ic_download : R.drawable.ic_favorite_border);
        binding.stateView.tvStateTitle.setText(
                downloads ? R.string.empty_downloads_title : R.string.empty_favorites_title);
        binding.stateView.tvStateMessage.setText(
                downloads ? R.string.empty_downloads_message : R.string.empty_favorites_message);
        binding.stateView.btnStateAction.setVisibility(View.GONE);
    }

    @Override
    public void onWallpaperClick(@NonNull Wallpaper wallpaper) {
        Intent intent = new Intent(requireContext(), WallpaperDetailActivity.class);
        intent.putExtra(Constants.EXTRA_WALLPAPER, wallpaper);
        startActivity(intent);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
