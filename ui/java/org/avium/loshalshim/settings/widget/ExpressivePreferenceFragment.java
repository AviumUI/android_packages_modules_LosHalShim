/*
 * Copyright (C) 2026 The AviumUI Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.loshalshim.settings.widget;

import android.graphics.Rect;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceScreen;
import androidx.recyclerview.widget.RecyclerView;

import org.avium.loshalshim.settings.R;

/**
 * Base {@link PreferenceFragmentCompat} that enables SettingsLib Expressive card grouping,
 * 2dp stacked card spacing, zero legacy dividers, and edge-to-edge bottom navigation insets.
 */
public abstract class ExpressivePreferenceFragment extends PreferenceFragmentCompat {

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        final RecyclerView list = getListView();
        if (list != null) {
            setDivider(null);
            setDividerHeight(0);
            list.setClipToPadding(false);
            list.setClipChildren(false);
            list.addItemDecoration(new CardSpacingItemDecoration());

            final int baseBottomPadding =
                    getResources().getDimensionPixelSize(R.dimen.los_space_24);
            ViewCompat.setOnApplyWindowInsetsListener(list, (v, insets) -> {
                Insets bars = insets.getInsets(WindowInsetsCompat.Type.navigationBars());
                v.setPadding(
                        v.getPaddingLeft(),
                        v.getPaddingTop(),
                        v.getPaddingRight(),
                        bars.bottom + baseBottomPadding);
                return insets;
            });
            ViewCompat.requestApplyInsets(list);
        }
    }

    @NonNull
    @Override
    protected RecyclerView.Adapter<?> onCreateAdapter(@NonNull PreferenceScreen preferenceScreen) {
        return new ExpressivePreferenceAdapter(preferenceScreen);
    }

    private static final class CardSpacingItemDecoration extends RecyclerView.ItemDecoration {
        @Override
        public void getItemOffsets(
                @NonNull Rect outRect,
                @NonNull View view,
                @NonNull RecyclerView parent,
                @NonNull RecyclerView.State state) {
            RecyclerView.Adapter<?> adapter = parent.getAdapter();
            if (!(adapter instanceof ExpressivePreferenceAdapter)) {
                return;
            }
            int pos = parent.getChildAdapterPosition(view);
            if (pos == RecyclerView.NO_POSITION) {
                return;
            }
            if (((ExpressivePreferenceAdapter) adapter).isGroupItem(pos)) {
                outRect.bottom = view.getResources().getDimensionPixelSize(R.dimen.los_space_2);
            }
        }
    }
}
