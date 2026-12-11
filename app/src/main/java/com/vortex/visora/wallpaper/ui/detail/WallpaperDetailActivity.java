package com.vortex.visora.wallpaper.ui.detail;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.target.Target;
import com.bumptech.glide.request.transition.Transition;
import com.vortex.visora.wallpaper.R;
import com.vortex.visora.wallpaper.data.local.DownloadsDbHelper;
import com.vortex.visora.wallpaper.data.local.FavoriteDbHelper;
import com.vortex.visora.wallpaper.data.local.RecentlyViewedStore;
import com.vortex.visora.wallpaper.data.model.Category;
import com.vortex.visora.wallpaper.data.model.Wallpaper;
import com.vortex.visora.wallpaper.data.repository.WallpaperRepository;
import com.vortex.visora.wallpaper.databinding.ActivityWallpaperDetailBinding;
import com.vortex.visora.wallpaper.databinding.SheetSetWallpaperBinding;
import com.vortex.visora.wallpaper.ui.base.BaseActivity;
import com.vortex.visora.wallpaper.ui.home.RailWallpaperAdapter;
import com.vortex.visora.wallpaper.ui.list.WallpaperAdapter;
import com.vortex.visora.wallpaper.util.AnalyticsHelper;
import com.vortex.visora.wallpaper.util.AppExecutors;
import com.vortex.visora.wallpaper.util.ColorPaletteUtil;
import com.vortex.visora.wallpaper.util.Constants;
import com.vortex.visora.wallpaper.util.DownloadHelper;
import com.vortex.visora.wallpaper.util.DriveUrl;
import com.vortex.visora.wallpaper.util.ImageLoader;
import com.vortex.visora.wallpaper.util.LoadingDialog;
import com.vortex.visora.wallpaper.util.NetworkUtils;
import com.vortex.visora.wallpaper.util.ShareHelper;
import com.vortex.visora.wallpaper.util.WallpaperSetter;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;

/**
 * Premium wallpaper detail: a sharp, framed preview over a blurred backdrop, with
 * the image's colour palette and resolution, primary actions (favorite / share /
 * download / set), a report action, and a "More like this" rail from the same
 * category.
 */
public class WallpaperDetailActivity extends BaseActivity
        implements WallpaperAdapter.OnWallpaperClick {

    private static final int MAX_SWATCHES = 4;
    private static final int MAX_RELATED = 12;

    private ActivityWallpaperDetailBinding binding;
    private Wallpaper wallpaper;
    private FavoriteDbHelper favoriteDb;
    private AnalyticsHelper analytics;
    private LoadingDialog loadingDialog;
    private boolean isFavorite;

    private final ActivityResultLauncher<String> storagePermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    startDownload();
                } else {
                    toast(R.string.error_permission_needed);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        enableEdgeToEdge();
        super.onCreate(savedInstanceState);
        binding = ActivityWallpaperDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        wallpaper = getIntent().getParcelableExtra(Constants.EXTRA_WALLPAPER);
        if (wallpaper == null || wallpaper.getImageUrl() == null) {
            finish();
            return;
        }

        favoriteDb = FavoriteDbHelper.getInstance(this);
        analytics = new AnalyticsHelper(this);
        analytics.logScreenView("wallpaper_detail");
        loadingDialog = new LoadingDialog(this);

        applyTopInsetMargin(binding.btnBack);
        applyTopInsetMargin(binding.btnReport);
        applyTopInsetMargin(binding.btnPreview);
        applyBottomInsetMargin(binding.panel);

        binding.tvTitle.setText(wallpaper.getCategoryName() == null
                ? getString(R.string.app_name) : wallpaper.getCategoryName());

        final Wallpaper viewed = wallpaper;
        AppExecutors.get().background().execute(() ->
                RecentlyViewedStore.getInstance(getApplicationContext()).add(viewed));

        loadImages();
        loadColors();
        setupActions();
        setupGestures();
        setupRelated();
        refreshFavoriteState();
        animateIn();
    }

    /** Single tap opens the full-screen preview; double tap favorites the wallpaper. */
    @SuppressWarnings("ClickableViewAccessibility")
    private void setupGestures() {
        android.view.GestureDetector detector = new android.view.GestureDetector(this,
                new android.view.GestureDetector.SimpleOnGestureListener() {
                    @Override
                    public boolean onSingleTapConfirmed(android.view.MotionEvent e) {
                        onPreview();
                        return true;
                    }

                    @Override
                    public boolean onDoubleTap(android.view.MotionEvent e) {
                        if (!isFavorite) {
                            onToggleFavorite();
                        }
                        return true;
                    }
                });
        binding.ivWallpaper.setOnTouchListener((v, event) -> {
            detector.onTouchEvent(event);
            return true;
        });
    }

    private void loadImages() {
        ImageLoader.loadBlurredBackground(binding.ivBlurBg, wallpaper.getImageUrl());
        binding.imageProgress.setVisibility(View.VISIBLE);
        Glide.with(this)
                .load(DriveUrl.normalize(wallpaper.getImageUrl(), DriveUrl.WIDTH_FULL))
                .listener(new RequestListener<Drawable>() {
                    @Override
                    public boolean onLoadFailed(@Nullable GlideException e, Object model,
                                                Target<Drawable> target, boolean first) {
                        binding.imageProgress.setVisibility(View.GONE);
                        return false;
                    }

                    @Override
                    public boolean onResourceReady(Drawable resource, Object model,
                                                   Target<Drawable> target, DataSource source,
                                                   boolean first) {
                        binding.imageProgress.setVisibility(View.GONE);
                        showResolution(resource.getIntrinsicWidth(), resource.getIntrinsicHeight());
                        return false;
                    }
                })
                .into(binding.ivWallpaper);
    }

    private void showResolution(int width, int height) {
        if (width <= 0 || height <= 0) return;
        String label = getString(R.string.detail_resolution, width, height);
        binding.tvResolution.setText(label);
    }

    /** Extracts the dominant colours from a small copy of the image for the swatches. */
    private void loadColors() {
        Glide.with(this)
                .asBitmap()
                .load(DriveUrl.normalize(wallpaper.getImageUrl(), DriveUrl.WIDTH_GRID))
                .override(160)
                .into(new CustomTarget<Bitmap>() {
                    @Override
                    public void onResourceReady(@NonNull Bitmap resource,
                                                @Nullable Transition<? super Bitmap> t) {
                        ColorPaletteUtil.extract(resource, WallpaperDetailActivity.this::renderSwatches);
                    }

                    @Override
                    public void onLoadCleared(@Nullable Drawable placeholder) {
                    }
                });
    }

    private void renderSwatches(@NonNull List<Integer> colors) {
        if (binding == null) return;
        LinearLayout container = binding.colorSwatches;
        container.removeAllViews();
        int size = getResources().getDimensionPixelSize(R.dimen.icon_sm);
        int margin = getResources().getDimensionPixelSize(R.dimen.space_xs);
        int count = Math.min(MAX_SWATCHES, colors.size());
        for (int i = 0; i < count; i++) {
            View dot = new View(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
            lp.setMarginStart(margin);
            dot.setLayoutParams(lp);
            GradientDrawable circle = new GradientDrawable();
            circle.setShape(GradientDrawable.OVAL);
            circle.setColor(colors.get(i));
            circle.setStroke(2, 0x33000000);
            dot.setBackground(circle);
            container.addView(dot);
        }
    }

    private void setupActions() {
        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnPreview.setOnClickListener(v -> onPreview());
        binding.btnReport.setOnClickListener(v -> onReport());
        binding.actionShare.setOnClickListener(v -> onShare());
        binding.actionDownload.setOnClickListener(v -> onDownload());
        binding.actionFavorite.setOnClickListener(v -> onToggleFavorite());
        binding.actionSet.setOnClickListener(v -> onSetWallpaper());
    }

    private void setupRelated() {
        List<Wallpaper> related = buildRelated();
        if (related.isEmpty()) return;
        binding.tvRelatedLabel.setVisibility(View.VISIBLE);
        binding.rvRelated.setVisibility(View.VISIBLE);
        binding.rvRelated.setLayoutManager(
                new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        binding.rvRelated.setHasFixedSize(true);
        RailWallpaperAdapter adapter = new RailWallpaperAdapter(this);
        binding.rvRelated.setAdapter(adapter);
        adapter.submit(related);
    }

    /** Wallpapers from the same category, excluding the current one. */
    private List<Wallpaper> buildRelated() {
        List<Wallpaper> result = new ArrayList<>();
        String categoryName = wallpaper.getCategoryName();
        if (categoryName == null) return result;
        String currentId = wallpaper.stableId();
        for (Category category : WallpaperRepository.getInstance().getCachedCategories()) {
            if (!categoryName.equals(category.getCategoryName())) continue;
            if (category.getWallpapers() == null) break;
            for (Wallpaper w : category.getWallpapers()) {
                if (w == null || w.getImageUrl() == null) continue;
                if (w.stableId().equals(currentId)) continue;
                result.add(w);
                if (result.size() >= MAX_RELATED) return result;
            }
        }
        return result;
    }

    private void animateIn() {
        binding.previewCard.setAlpha(0f);
        binding.previewCard.setScaleX(0.94f);
        binding.previewCard.setScaleY(0.94f);
        binding.previewCard.animate()
                .alpha(1f).scaleX(1f).scaleY(1f).setDuration(320).start();
    }

    private void onPreview() {
        Intent intent = new Intent(this, WallpaperPreviewActivity.class);
        intent.putExtra(Constants.EXTRA_WALLPAPER, wallpaper);
        startActivity(intent);
    }

    private void onReport() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.report_dialog_title)
                .setMessage(R.string.report_dialog_message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_report, (d, w) ->
                        toast(R.string.report_submitted))
                .show();
    }

    private void onDownload() {
        if (!NetworkUtils.isConnected(this)) {
            toast(R.string.no_internet_message);
            return;
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && !hasStoragePermission()) {
            storagePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE);
            return;
        }
        startDownload();
    }

    private boolean hasStoragePermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void startDownload() {
        loadingDialog.show(R.string.progress_downloading);
        DownloadHelper.download(this, wallpaper.getImageUrl(), new DownloadHelper.Callback() {
            @Override
            public void onSuccess() {
                loadingDialog.dismiss();
                analytics.logDownload(wallpaper.getCategoryName());
                toast(R.string.msg_downloaded);
                final Wallpaper downloaded = wallpaper;
                AppExecutors.get().background().execute(() ->
                        DownloadsDbHelper.getInstance(getApplicationContext()).addDownload(downloaded));
            }

            @Override
            public void onError() {
                loadingDialog.dismiss();
                toast(R.string.error_download_failed);
            }
        });
    }

    private void refreshFavoriteState() {
        AppExecutors.get().background().execute(() -> {
            boolean fav = favoriteDb.isFavorite(wallpaper.getImageUrl());
            AppExecutors.get().mainThread().execute(() -> {
                if (isFinishing()) return;
                isFavorite = fav;
                updateFavoriteIcon();
            });
        });
    }

    private void updateFavoriteIcon() {
        binding.ivFavorite.setImageResource(
                isFavorite ? R.drawable.ic_favorite : R.drawable.ic_favorite_border);
        int defaultColor;
        android.content.res.TypedArray a = obtainStyledAttributes(
                new int[]{com.google.android.material.R.attr.colorOnSurface});
        defaultColor = a.getColor(0, getColor(R.color.md_on_surface));
        a.recycle();
        binding.ivFavorite.setColorFilter(
                isFavorite ? getColor(R.color.favorite_active) : defaultColor);
    }

    private void onToggleFavorite() {
        isFavorite = !isFavorite;
        updateFavoriteIcon();
        animateFavoriteBump();
        analytics.logFavoriteToggle(isFavorite);
        toast(isFavorite ? R.string.msg_added_favorite : R.string.msg_removed_favorite);

        final Wallpaper target = wallpaper;
        final boolean nowFavorite = isFavorite;
        AppExecutors.get().background().execute(() -> {
            if (nowFavorite) {
                favoriteDb.addFavorite(target);
            } else {
                favoriteDb.removeFavorite(target.getImageUrl());
            }
        });
    }

    private void animateFavoriteBump() {
        binding.ivFavorite.animate().cancel();
        binding.ivFavorite.setScaleX(0.7f);
        binding.ivFavorite.setScaleY(0.7f);
        binding.ivFavorite.animate().scaleX(1f).scaleY(1f).setDuration(220).start();
    }

    private void onShare() {
        if (!NetworkUtils.isConnected(this)) {
            toast(R.string.no_internet_message);
            return;
        }
        loadingDialog.show(R.string.progress_preparing_share);
        ShareHelper.share(this, wallpaper.getImageUrl(), new ShareHelper.Callback() {
            @Override
            public void onReady(@NonNull Intent chooser) {
                loadingDialog.dismiss();
                analytics.logShare(wallpaper.getCategoryName());
                startActivity(chooser);
            }

            @Override
            public void onError() {
                loadingDialog.dismiss();
                toast(R.string.error_share_failed);
            }
        });
    }

    private void onSetWallpaper() {
        SheetSetWallpaperBinding sheetBinding =
                SheetSetWallpaperBinding.inflate(LayoutInflater.from(this));
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        dialog.setContentView(sheetBinding.getRoot());

        sheetBinding.optionStatic.setSelected(true);
        sheetBinding.optionMoving.setSelected(false);
        sheetBinding.optionStatic.setOnClickListener(v -> {
            sheetBinding.optionStatic.setSelected(true);
            sheetBinding.optionMoving.setSelected(false);
        });
        sheetBinding.optionMoving.setOnClickListener(v -> {
            sheetBinding.optionMoving.setSelected(true);
            sheetBinding.optionStatic.setSelected(false);
        });

        sheetBinding.rowHome.setOnClickListener(v -> {
            dialog.dismiss();
            applyWallpaper(WallpaperSetter.Target.HOME, selectedMode(sheetBinding));
        });
        sheetBinding.rowLock.setOnClickListener(v -> {
            dialog.dismiss();
            applyWallpaper(WallpaperSetter.Target.LOCK, selectedMode(sheetBinding));
        });
        sheetBinding.rowBoth.setOnClickListener(v -> {
            dialog.dismiss();
            applyWallpaper(WallpaperSetter.Target.BOTH, selectedMode(sheetBinding));
        });
        dialog.show();
    }

    private WallpaperSetter.Mode selectedMode(SheetSetWallpaperBinding sheetBinding) {
        return sheetBinding.optionMoving.isSelected()
                ? WallpaperSetter.Mode.MOVING
                : WallpaperSetter.Mode.STATIC;
    }

    private void applyWallpaper(WallpaperSetter.Target target, WallpaperSetter.Mode mode) {
        if (!NetworkUtils.isConnected(this)) {
            toast(R.string.no_internet_message);
            return;
        }
        loadingDialog.show(R.string.progress_applying_wallpaper);
        WallpaperSetter.apply(this, wallpaper.getImageUrl(), target, mode, new WallpaperSetter.Callback() {
            @Override
            public void onSuccess(@NonNull WallpaperSetter.Target target) {
                loadingDialog.dismiss();
                analytics.logWallpaperSet(target.name());
                toast(R.string.msg_wallpaper_set);
            }

            @Override
            public void onError() {
                loadingDialog.dismiss();
                toast(R.string.error_wallpaper_set);
            }
        });
    }

    @Override
    public void onWallpaperClick(@NonNull Wallpaper related) {
        Intent intent = new Intent(this, WallpaperDetailActivity.class);
        intent.putExtra(Constants.EXTRA_WALLPAPER, related);
        startActivity(intent);
    }

    @Override
    protected void onDestroy() {
        if (loadingDialog != null) {
            loadingDialog.dismiss();
        }
        super.onDestroy();
    }
}
