/*
 * Copyright (C) 2026 The AviumUI Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.loshalshim.settings;

import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.appbar.CollapsingToolbarLayout;
import com.google.android.material.appbar.MaterialToolbar;

/**
 * Shared expressive settings host providing an Android 17 {@link CollapsingToolbarLayout},
 * edge-to-edge system bar insets, dynamic Monet / light / dark / pure-black surfaces, and a
 * back navigation affordance identical to {@code packages/apps/Settings}.
 */
public abstract class BaseLosSettingsActivity extends AppCompatActivity {
    protected abstract int getTitleResId();
    protected abstract Fragment createFragment();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_los_settings);

        final CharSequence pageTitle = getText(getTitleResId());
        setTitle(pageTitle);

        final AppBarLayout appBar = findViewById(R.id.app_bar);
        final CollapsingToolbarLayout collapsingToolbar = findViewById(R.id.collapsing_toolbar);
        final MaterialToolbar toolbar = findViewById(R.id.toolbar);
        final View contentFrame = findViewById(R.id.content_frame);

        collapsingToolbar.setTitle(pageTitle);
        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());

        ViewCompat.setOnApplyWindowInsetsListener(appBar, (v, insets) -> {
            Insets sys = insets.getInsets(
                    WindowInsetsCompat.Type.statusBars()
                            | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(sys.left, sys.top, sys.right, 0);
            return insets;
        });

        ViewCompat.setOnApplyWindowInsetsListener(contentFrame, (v, insets) -> {
            Insets side = insets.getInsets(
                    WindowInsetsCompat.Type.navigationBars()
                            | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(side.left, 0, side.right, 0);
            return insets;
        });

        if (savedInstanceState == null) {
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.content_frame, createFragment())
                    .commit();
        }
    }
}
