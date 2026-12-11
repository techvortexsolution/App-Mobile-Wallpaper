package com.vortex.visora.wallpaper.ui.home;

import android.content.Intent;
import android.content.res.TypedArray;
import android.graphics.Rect;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.vortex.visora.wallpaper.R;
import com.vortex.visora.wallpaper.data.model.Category;
import com.vortex.visora.wallpaper.data.model.HomeContent;
import com.vortex.visora.wallpaper.data.model.HomeRail;
import com.vortex.visora.wallpaper.data.model.Resource;
import com.vortex.visora.wallpaper.data.model.Wallpaper;
import com.vortex.visora.wallpaper.databinding.FragmentHomeBinding;
import com.vortex.visora.wallpaper.ui.detail.WallpaperDetailActivity;
import com.vortex.visora.wallpaper.ui.list.WallpaperCollectionActivity;
import com.vortex.visora.wallpaper.ui.list.WallpaperListActivity;
import com.vortex.visora.wallpaper.ui.search.SearchActivity;
import com.vortex.visora.wallpaper.util.AnalyticsHelper;
import com.vortex.visora.wallpaper.util.AppExecutors;
import com.vortex.visora.wallpaper.util.Constants;
import com.vortex.visora.wallpaper.util.DialogUtils;
import com.vortex.visora.wallpaper.util.HomeContentBuilder;
import com.vortex.visora.wallpaper.util.InsetUtils;
import com.vortex.visora.wallpaper.util.NetworkUtils;

import java.util.List;

/**
 * Obsidian Glass Explore tab: Studio header, inline glass search pill, quick mood/filter
 * chips, 3D-peek featured carousel, curated horizontal rails, and frosted category grid.
 */
public class WallpaperFragment extends Fragment implements HomeCategoriesAdapter.Listener {

    private static final int SPAN_COUNT = 2;

    private FragmentHomeBinding binding;
    private HomeViewModel viewModel;
    private HomeCategoriesAdapter adapter;
    private AnalyticsHelper analytics;

    private List<Category> cachedCategories;
    private String activeFilter = "all";
    private TextView[] filterChips;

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
        setupFilterChips();

        binding.btnSearch.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), SearchActivity.class)));

        binding.btnStudioBadge.setOnClickListener(v -> selectFilter("trending", binding.chipTrending));

        binding.swipeRefresh.setColorSchemeColors(
                resolveAttrColor(androidx.appcompat.R.attr.colorPrimary));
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
        int spacing = getResources().getDimensionPixelSize(R.dimen.space_md);
        int half = spacing / 2;
        binding.rvHome.addItemDecoration(new RecyclerView.ItemDecoration() {
            @Override
            public void getItemOffsets(@NonNull Rect outRect, @NonNull View view,
                                       @NonNull RecyclerView parent,
                                       @NonNull RecyclerView.State state) {
                int pos = parent.getChildAdapterPosition(view);
                if (pos == RecyclerView.NO_POSITION || adapter.isFullSpan(pos)) {
                    outRect.set(0, 0, 0, 0);
                } else {
                    outRect.set(half, half, half, half);
                }
            }
        });
        binding.rvHome.setAdapter(adapter);
    }

    private void setupFilterChips() {
        filterChips = new TextView[]{
                binding.chipAll, binding.chipTrending, binding.chipLatest, binding.chipPopular
        };
        binding.chipAll.setOnClickListener(v -> selectFilter("all", binding.chipAll));
        binding.chipTrending.setOnClickListener(v -> selectFilter("trending", binding.chipTrending));
        binding.chipLatest.setOnClickListener(v -> selectFilter("latest", binding.chipLatest));
        binding.chipPopular.setOnClickListener(v -> selectFilter("popular", binding.chipPopular));
        binding.chipLive.setOnClickListener(v -> {
            if (getActivity() instanceof HomeActivity) {
                ((HomeActivity) getActivity()).openTab(1);
            }
        });
    }

    private void selectFilter(@NonNull String filter, @NonNull TextView selectedChip) {
        activeFilter = filter;
        if (analytics != null) {
            analytics.logFilterSelect(filter);
        }
        int inactiveTextColor = resolveAttrColor(com.google.android.material.R.attr.colorOnSurfaceVariant);
        int activeTextColor = ContextCompat.getColor(requireContext(), R.color.white);

        for (TextView chip : filterChips) {
            boolean isSelected = chip == selectedChip;
            chip.setBackgroundResource(
                    isSelected ? R.drawable.bg_chip_selected : R.drawable.bg_chip_unselected);
            chip.setTextColor(isSelected ? activeTextColor : inactiveTextColor);
        }

        if (cachedCategories == null || cachedCategories.isEmpty()) return;

        if ("all".equals(filter)) {
            adapter.showAllMode();
            adapter.resumeBanner();
            binding.rvHome.scrollToPosition(0);
        } else {
            final String railId = railIdForFilter(filter);
            AppExecutors.get().background().execute(() -> {
                List<Wallpaper> items = HomeContentBuilder.fullRail(cachedCategories, railId);
                AppExecutors.get().mainThread().execute(() -> {
                    if (binding == null || !filter.equals(activeFilter)) return;
                    adapter.showFilteredWallpapers(items);
                    binding.rvHome.scrollToPosition(0);
                });
            });
        }
    }

    private String railIdForFilter(String filter) {
        switch (filter) {
            case "latest":
                return HomeRail.ID_LATEST;
            case "popular":
                return HomeRail.ID_POPULAR;
            case "trending":
            default:
                return HomeRail.ID_TRENDING;
        }
    }

    private int resolveAttrColor(int attr) {
        TypedArray a = requireContext().obtainStyledAttributes(new int[]{attr});
        int color = a.getColor(0, 0);
        a.recycle();
        return color;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (adapter != null && "all".equals(activeFilter)) {
            adapter.resumeBanner();
        }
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
                    cachedCategories = data;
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

    /** Builds the featured banner + curated rails off the main thread, then binds Home. */
    private void bindContent(@NonNull List<Category> categories) {
        AppExecutors.get().background().execute(() -> {
            HomeContent content = HomeContentBuilder.build(categories);
            AppExecutors.get().mainThread().execute(() -> {
                if (binding == null) return;
                adapter.setContent(content);
                if (!"all".equals(activeFilter)) {
                    selectFilter(activeFilter, chipForFilter(activeFilter));
                } else {
                    adapter.resumeBanner();
                }
            });
        });
    }

    private TextView chipForFilter(String filter) {
        switch (filter) {
            case "trending":
                return binding.chipTrending;
            case "latest":
                return binding.chipLatest;
            case "popular":
                return binding.chipPopular;
            default:
                return binding.chipAll;
        }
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
    public void onSeeAllRail(@NonNull HomeRail rail) {
        Intent intent = new Intent(requireContext(), WallpaperCollectionActivity.class);
        intent.putExtra(Constants.EXTRA_SECTION_ID, rail.id);
        intent.putExtra(Constants.EXTRA_COLLECTION_TITLE, getString(rail.titleRes));
        startActivity(intent);
    }

    @Override
    public void onDestroyView() {
        if (adapter != null) adapter.pauseBanner();
        super.onDestroyView();
        binding = null;
    }
}
