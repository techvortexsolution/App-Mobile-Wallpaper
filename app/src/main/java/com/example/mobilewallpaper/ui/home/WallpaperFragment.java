package com.example.mobilewallpaper.ui.home;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;

import com.example.mobilewallpaper.R;
import com.example.mobilewallpaper.data.model.Category;
import com.example.mobilewallpaper.data.model.Resource;
import com.example.mobilewallpaper.data.model.Wallpaper;
import com.example.mobilewallpaper.databinding.FragmentHomeBinding;
import com.example.mobilewallpaper.ui.common.GridSpacingItemDecoration;
import com.example.mobilewallpaper.ui.detail.WallpaperDetailActivity;
import com.example.mobilewallpaper.ui.list.WallpaperListActivity;
import com.example.mobilewallpaper.ui.search.SearchActivity;
import com.example.mobilewallpaper.util.AnalyticsHelper;
import com.example.mobilewallpaper.util.AppExecutors;
import com.example.mobilewallpaper.util.Constants;
import com.example.mobilewallpaper.util.DialogUtils;
import com.example.mobilewallpaper.util.HomeContentBuilder;
import com.example.mobilewallpaper.util.InsetUtils;
import com.example.mobilewallpaper.util.NetworkUtils;

import java.util.List;

/**
 * Home (Explore) tab — deliberately minimal: one auto-scrolling banner at the top,
 * then every category as a large portrait card in a two-column grid. No extra
 * sections or rails.
 */
public class WallpaperFragment extends Fragment implements HomeCategoriesAdapter.Listener {

    private static final int SPAN_COUNT = 2;

    private FragmentHomeBinding binding;
    private HomeViewModel viewModel;
    private HomeCategoriesAdapter adapter;
    private AnalyticsHelper analytics;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        InsetUtils.applyTopInset(binding.header);
        InsetUtils.applyBottomInset(binding.rvHome);

        analytics = new AnalyticsHelper(requireContext());
        viewModel = new ViewModelProvider(this).get(HomeViewModel.class);

        setupGrid();

        binding.btnSearch.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), SearchActivity.class)));

        binding.swipeRefresh.setColorSchemeResources(
                R.color.brand_primary, R.color.brand_secondary);
        binding.swipeRefresh.setOnRefreshListener(this::onRefresh);

        viewModel.getCategories().observe(getViewLifecycleOwner(), this::render);
        viewModel.loadIfNeeded();
    }

    private void setupGrid() {
        adapter = new HomeCategoriesAdapter(this);
        GridLayoutManager layoutManager = new GridLayoutManager(requireContext(), SPAN_COUNT);
        layoutManager.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() {
            @Override
            public int getSpanSize(int position) {
                return adapter.isFullSpan(position) ? SPAN_COUNT : 1;
            }
        });
        binding.rvHome.setLayoutManager(layoutManager);
        binding.rvHome.addItemDecoration(new GridSpacingItemDecoration(
                getResources().getDimensionPixelSize(R.dimen.space_lg)));
        binding.rvHome.setHasFixedSize(true);
        binding.rvHome.setAdapter(adapter);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (adapter != null) adapter.resumeBanner();
    }

    @Override
    public void onPause() {
        super.onPause();
        if (adapter != null) adapter.pauseBanner();
    }

    private void onRefresh() {
        if (!NetworkUtils.isConnected(requireContext())) {
            binding.swipeRefresh.setRefreshing(false);
            DialogUtils.showNoInternet(requireContext(), this::onRefresh);
            return;
        }
        viewModel.refresh();
    }

    private void render(@NonNull Resource<List<Category>> resource) {
        switch (resource.status) {
            case LOADING:
                boolean hasData = adapter.getItemCount() > 0;
                binding.progress.setVisibility(hasData ? View.GONE : View.VISIBLE);
                binding.stateView.getRoot().setVisibility(View.GONE);
                break;
            case SUCCESS:
                binding.progress.setVisibility(View.GONE);
                binding.swipeRefresh.setRefreshing(false);
                List<Category> data = resource.data;
                if (data == null || data.isEmpty()) {
                    showEmpty();
                } else {
                    binding.stateView.getRoot().setVisibility(View.GONE);
                    bindContent(data);
                }
                break;
            case ERROR:
                binding.progress.setVisibility(View.GONE);
                binding.swipeRefresh.setRefreshing(false);
                if (adapter.getItemCount() == 0) {
                    showError();
                }
                break;
        }
    }

    /** Builds the banner selection off the main thread, then binds the grid. */
    private void bindContent(@NonNull List<Category> categories) {
        AppExecutors.get().background().execute(() -> {
            List<Wallpaper> banner = HomeContentBuilder.build(categories).featured;
            AppExecutors.get().mainThread().execute(() -> {
                if (binding == null) return;
                adapter.setContent(banner, categories);
                adapter.resumeBanner();
            });
        });
    }

    private void showEmpty() {
        binding.stateView.getRoot().setVisibility(View.VISIBLE);
        binding.stateView.ivState.setImageResource(R.drawable.ic_wallpaper);
        binding.stateView.tvStateTitle.setText(R.string.error_no_categories);
        binding.stateView.tvStateMessage.setText(R.string.app_tagline);
        binding.stateView.btnStateAction.setText(R.string.action_retry);
        binding.stateView.btnStateAction.setVisibility(View.VISIBLE);
        binding.stateView.btnStateAction.setOnClickListener(v -> onRefresh());
    }

    private void showError() {
        binding.stateView.getRoot().setVisibility(View.VISIBLE);
        binding.stateView.ivState.setImageResource(R.drawable.ic_cloud_off);
        binding.stateView.tvStateTitle.setText(R.string.error_generic);
        binding.stateView.tvStateMessage.setText(R.string.error_load_failed);
        binding.stateView.btnStateAction.setText(R.string.action_retry);
        binding.stateView.btnStateAction.setVisibility(View.VISIBLE);
        binding.stateView.btnStateAction.setOnClickListener(v -> onRefresh());
    }

    // ---- HomeCategoriesAdapter.Listener ----

    @Override
    public void onWallpaperClick(@NonNull Wallpaper wallpaper) {
        Intent intent = new Intent(requireContext(), WallpaperDetailActivity.class);
        intent.putExtra(Constants.EXTRA_WALLPAPER, wallpaper);
        startActivity(intent);
    }

    @Override
    public void onCategoryClick(int index, @NonNull Category category) {
        analytics.logCategoryOpen(category.getCategoryName());
        Intent intent = new Intent(requireContext(), WallpaperListActivity.class);
        intent.putExtra(Constants.EXTRA_CATEGORY_INDEX, index);
        startActivity(intent);
    }

    @Override
    public void onDestroyView() {
        if (adapter != null) adapter.pauseBanner();
        super.onDestroyView();
        binding = null;
    }
}
