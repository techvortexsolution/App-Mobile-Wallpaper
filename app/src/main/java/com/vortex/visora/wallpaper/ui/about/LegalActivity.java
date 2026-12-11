package com.vortex.visora.wallpaper.ui.about;

import android.os.Bundle;

import com.vortex.visora.wallpaper.R;
import com.vortex.visora.wallpaper.databinding.ActivityLegalBinding;
import com.vortex.visora.wallpaper.ui.base.BaseActivity;

/** Displays the privacy policy or terms of use as scrollable text. */
public class LegalActivity extends BaseActivity {

    public static final String EXTRA_TYPE = "extra_legal_type";
    public static final int TYPE_PRIVACY = 0;
    public static final int TYPE_TERMS = 1;

    private ActivityLegalBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        enableEdgeToEdge();
        super.onCreate(savedInstanceState);
        binding = ActivityLegalBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        applyTopInset(binding.toolbar);
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        boolean terms = getIntent().getIntExtra(EXTRA_TYPE, TYPE_PRIVACY) == TYPE_TERMS;
        binding.toolbar.setTitle(terms ? R.string.legal_terms_title : R.string.legal_privacy_title);
        binding.tvBody.setText(terms ? R.string.legal_terms_body : R.string.legal_privacy_body);
    }
}
