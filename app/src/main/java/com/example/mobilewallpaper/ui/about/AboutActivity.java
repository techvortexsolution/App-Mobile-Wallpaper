package com.example.mobilewallpaper.ui.about;

import android.os.Bundle;

import com.example.mobilewallpaper.BuildConfig;
import com.example.mobilewallpaper.R;
import com.example.mobilewallpaper.databinding.ActivityAboutBinding;
import com.example.mobilewallpaper.ui.base.BaseActivity;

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
