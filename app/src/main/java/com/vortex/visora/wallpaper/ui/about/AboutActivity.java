package com.vortex.visora.wallpaper.ui.about;

import android.os.Bundle;

import com.vortex.visora.wallpaper.BuildConfig;
import com.vortex.visora.wallpaper.R;
import com.vortex.visora.wallpaper.databinding.ActivityAboutBinding;
import com.vortex.visora.wallpaper.ui.base.BaseActivity;

/** Simple About screen: app identity, version and a short description. */
public class AboutActivity extends BaseActivity {

    private ActivityAboutBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        enableEdgeToEdge();
        super.onCreate(savedInstanceState);
        binding = ActivityAboutBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        applyTopInset(binding.toolbar);
        binding.toolbar.setNavigationOnClickListener(v -> finish());
        binding.tvVersion.setText(getString(R.string.about_version, BuildConfig.VERSION_NAME));
    }
}
