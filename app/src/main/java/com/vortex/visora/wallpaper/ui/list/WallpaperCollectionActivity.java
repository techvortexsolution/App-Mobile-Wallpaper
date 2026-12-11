package com.vortex.visora.wallpaper.ui.list;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;

import com.vortex.visora.wallpaper.R;
import com.vortex.visora.wallpaper.data.model.Wallpaper;
import com.vortex.visora.wallpaper.data.repository.WallpaperRepository;
import com.vortex.visora.wallpaper.databinding.ActivityWallpaperCollectionBinding;
import com.vortex.visora.wallpaper.ui.base.BaseActivity;
import com.vortex.visora.wallpaper.ui.common.GridSpacingItemDecoration;
import com.vortex.visora.wallpaper.ui.detail.WallpaperDetailActivity;
import com.vortex.visora.wallpaper.util.Constants;
import com.vortex.visora.wallpaper.util.HomeContentBuilder;
import com.vortex.visora.wallpaper.util.RemoteConfigManager;

import java.util.ArrayList;
import java.util.List;

/**
 * A titled grid of wallpapers for a home "See all" tap. The list is supplied either
 * directly (e.g. recently viewed) or rebuilt from the cached catalog by section id,
 * so no large payload is passed through the intent for derived rails.
 */
public class WallpaperCollectionActivity extends BaseActivity
        implements WallpaperAdapter.OnWallpaperClick {

    private ActivityWallpaperCollectionBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        enableEdgeToEdge();
        super.onCreate(savedInstanceState);
        binding = ActivityWallpaperCollectionBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        applyTopInset(binding.toolbar);
        applyBottomInset(binding.rvWallpapers);
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        String title = getIntent().getStringExtra(Constants.EXTRA_COLLECTION_TITLE);
        binding.toolbar.setTitle(title == null ? getString(R.string.app_name) : title);

        setupRecycler();

        List<Wallpaper> data = resolveList();
        if (data.isEmpty()) {
            showEmpty();
        } else {
            ((WallpaperAdapter) binding.rvWallpapers.getAdapter()).submitList(data);
        }
    }

    private void setupRecycler() {
        int spanCount = RemoteConfigManager.getInstance().getGridSpanCount();
        WallpaperAdapter adapter = new WallpaperAdapter(this);
        binding.rvWallpapers.setLayoutManager(
                new StaggeredGridLayoutManager(spanCount, StaggeredGridLayoutManager.VERTICAL));
        binding.rvWallpapers.addItemDecoration(new GridSpacingItemDecoration(
                getResources().getDimensionPixelSize(R.dimen.grid_gap)));
        binding.rvWallpapers.setHasFixedSize(true);
        binding.rvWallpapers.setAdapter(adapter);
    }

    @NonNull
    private List<Wallpaper> resolveList() {
        ArrayList<Wallpaper> passed =
                getIntent().getParcelableArrayListExtra(Constants.EXTRA_WALLPAPERS);
        if (passed != null && !passed.isEmpty()) {
            return passed;
        }
        String section = getIntent().getStringExtra(Constants.EXTRA_SECTION_ID);
        if (section != null) {
            return HomeContentBuilder.fullRail(
                    WallpaperRepository.getInstance().getCachedCategories(), section);
        }
        return new ArrayList<>();
    }

    private void showEmpty() {
        binding.rvWallpapers.setVisibility(View.GONE);
        binding.stateView.getRoot().setVisibility(View.VISIBLE);
        binding.stateView.ivState.setImageResource(R.drawable.ic_wallpaper);
        binding.stateView.tvStateTitle.setText(R.string.error_no_categories);
        binding.stateView.tvStateMessage.setText(R.string.app_tagline);
        binding.stateView.btnStateAction.setVisibility(View.GONE);
    }

    @Override
    public void onWallpaperClick(@NonNull Wallpaper wallpaper) {
        Intent intent = new Intent(this, WallpaperDetailActivity.class);
        intent.putExtra(Constants.EXTRA_WALLPAPER, wallpaper);
        startActivity(intent);
    }
}
