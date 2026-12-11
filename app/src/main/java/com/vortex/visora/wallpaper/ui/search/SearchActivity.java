package com.vortex.visora.wallpaper.ui.search;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;

import com.vortex.visora.wallpaper.R;
import com.vortex.visora.wallpaper.data.local.SearchHistoryStore;
import com.vortex.visora.wallpaper.data.model.Category;
import com.vortex.visora.wallpaper.data.model.Resource;
import com.vortex.visora.wallpaper.data.model.Wallpaper;
import com.vortex.visora.wallpaper.data.repository.WallpaperRepository;
import com.vortex.visora.wallpaper.databinding.ActivitySearchBinding;
import com.vortex.visora.wallpaper.ui.base.BaseActivity;
import com.vortex.visora.wallpaper.ui.common.GridSpacingItemDecoration;
import com.vortex.visora.wallpaper.ui.detail.WallpaperDetailActivity;
import com.vortex.visora.wallpaper.ui.list.WallpaperAdapter;
import com.vortex.visora.wallpaper.util.AnalyticsHelper;
import com.vortex.visora.wallpaper.util.Constants;
import com.vortex.visora.wallpaper.util.RemoteConfigManager;
import com.google.android.material.chip.Chip;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Search screen. The catalog carries no per-wallpaper titles, so search matches the
 * query against category names and surfaces those wallpapers. Shows recent searches
 * and category suggestions when idle, with debounced live filtering.
 */
public class SearchActivity extends BaseActivity implements WallpaperAdapter.OnWallpaperClick {

    private static final long DEBOUNCE_MS = 220L;

    private ActivitySearchBinding binding;
    private WallpaperAdapter resultsAdapter;
    private SearchHistoryStore history;
    private AnalyticsHelper analytics;

    private final WallpaperRepository repository = WallpaperRepository.getInstance();
    private final List<Wallpaper> index = new ArrayList<>();
    private final Handler debounce = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        enableEdgeToEdge();
        super.onCreate(savedInstanceState);
        binding = ActivitySearchBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        applyTopInsetMargin(binding.searchBar);
        applyBottomInset(binding.rvResults);
        applyBottomInset(binding.emptyPane);

        history = SearchHistoryStore.getInstance(this);
        analytics = new AnalyticsHelper(this);
        analytics.logScreenView("search");

        setupResults();
        setupSearchField();

        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnClear.setOnClickListener(v -> binding.etSearch.setText(""));
        binding.btnClearRecent.setOnClickListener(v -> {
            history.clear();
            renderIdle();
        });

        loadIndex();
    }

    private void setupResults() {
        int spanCount = RemoteConfigManager.getInstance().getGridSpanCount();
        resultsAdapter = new WallpaperAdapter(this);
        binding.rvResults.setLayoutManager(
                new StaggeredGridLayoutManager(spanCount, StaggeredGridLayoutManager.VERTICAL));
        binding.rvResults.addItemDecoration(new GridSpacingItemDecoration(
                getResources().getDimensionPixelSize(R.dimen.grid_gap)));
        binding.rvResults.setHasFixedSize(true);
        binding.rvResults.setAdapter(resultsAdapter);
    }

    private void setupSearchField() {
        binding.etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                binding.btnClear.setVisibility(s.length() > 0 ? View.VISIBLE : View.GONE);
                debounce.removeCallbacksAndMessages(null);
                debounce.postDelayed(() -> runSearch(s.toString()), DEBOUNCE_MS);
            }
        });
        binding.etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                String q = binding.etSearch.getText().toString().trim();
                if (!TextUtils.isEmpty(q)) {
                    history.add(q);
                    analytics.logSearch(q);
                    runSearch(q);
                    hideKeyboard();
                }
                return true;
            }
            return false;
        });
    }

    private void loadIndex() {
        List<Category> cached = repository.getCachedCategories();
        if (!cached.isEmpty()) {
            buildIndex(cached);
            renderIdle();
            return;
        }
        // Reached search directly after process death — fetch once.
        repository.getCategories().observe(this, new androidx.lifecycle.Observer<Resource<List<Category>>>() {
            @Override
            public void onChanged(Resource<List<Category>> resource) {
                if (resource.status == Resource.Status.SUCCESS) {
                    repository.getCategories().removeObserver(this);
                    buildIndex(repository.getCachedCategories());
                    renderIdle();
                } else if (resource.status == Resource.Status.ERROR) {
                    repository.getCategories().removeObserver(this);
                    renderIdle();
                }
            }
        });
        repository.load(RemoteConfigManager.getInstance().getDbRootPath());
    }

    private void buildIndex(@NonNull List<Category> categories) {
        index.clear();
        for (Category c : categories) {
            if (c.getWallpapers() == null) continue;
            index.addAll(c.getWallpapers());
        }
    }

    private void runSearch(String rawQuery) {
        String query = rawQuery == null ? "" : rawQuery.trim().toLowerCase(Locale.getDefault());
        if (query.isEmpty()) {
            renderIdle();
            return;
        }
        List<Wallpaper> results = new ArrayList<>();
        for (Wallpaper w : index) {
            String cat = w.getCategoryName();
            if (cat != null && cat.toLowerCase(Locale.getDefault()).contains(query)) {
                results.add(w);
            }
        }
        renderResults(results);
    }

    private void renderIdle() {
        binding.rvResults.setVisibility(View.GONE);
        binding.stateView.getRoot().setVisibility(View.GONE);
        binding.emptyPane.setVisibility(View.VISIBLE);
        bindRecentChips();
        bindSuggestionChips();
    }

    private void renderResults(@NonNull List<Wallpaper> results) {
        binding.emptyPane.setVisibility(View.GONE);
        if (results.isEmpty()) {
            binding.rvResults.setVisibility(View.GONE);
            binding.stateView.getRoot().setVisibility(View.VISIBLE);
            binding.stateView.ivState.setImageResource(R.drawable.ic_search);
            binding.stateView.tvStateTitle.setText(R.string.search_no_results_title);
            binding.stateView.tvStateMessage.setText(R.string.search_no_results_message);
            binding.stateView.btnStateAction.setVisibility(View.GONE);
        } else {
            binding.stateView.getRoot().setVisibility(View.GONE);
            binding.rvResults.setVisibility(View.VISIBLE);
            resultsAdapter.submitList(results);
        }
    }

    private void bindRecentChips() {
        List<String> recents = history.getAll();
        boolean has = !recents.isEmpty();
        binding.recentHeader.setVisibility(has ? View.VISIBLE : View.GONE);
        binding.chipsRecent.setVisibility(has ? View.VISIBLE : View.GONE);
        binding.chipsRecent.removeAllViews();
        for (String term : recents) {
            binding.chipsRecent.addView(makeChip(term, R.drawable.ic_history));
        }
    }

    private void bindSuggestionChips() {
        binding.chipsSuggestions.removeAllViews();
        for (Category c : repository.getCachedCategories()) {
            if (c.getCategoryName() != null) {
                binding.chipsSuggestions.addView(makeChip(c.getCategoryName(), 0));
            }
        }
    }

    private Chip makeChip(String text, int iconRes) {
        Chip chip = new Chip(this);
        chip.setText(text);
        chip.setCheckable(false);
        if (iconRes != 0) {
            chip.setChipIconResource(iconRes);
            chip.setChipIconVisible(true);
        }
        chip.setOnClickListener(v -> {
            history.add(text);
            analytics.logSearch(text);
            binding.etSearch.setText(text);
            binding.etSearch.setSelection(text.length());
            runSearch(text);
            hideKeyboard();
        });
        return chip;
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(binding.etSearch.getWindowToken(), 0);
        }
    }

    @Override
    public void onWallpaperClick(@NonNull Wallpaper wallpaper) {
        Intent intent = new Intent(this, WallpaperDetailActivity.class);
        intent.putExtra(Constants.EXTRA_WALLPAPER, wallpaper);
        startActivity(intent);
    }

    @Override
    protected void onDestroy() {
        debounce.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
