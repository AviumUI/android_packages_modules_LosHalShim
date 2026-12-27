/*
 * Copyright (C) 2026 The AviumUI Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.loshalshim.settings.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.widget.LinearLayout;

import androidx.annotation.AttrRes;
import androidx.annotation.Nullable;
import androidx.annotation.StyleRes;

import java.util.Arrays;

/**
 * LinearLayout supporting extra drawable state sets ({@code state_single}, {@code state_first},
 * {@code state_middle}, {@code state_last}) for SettingsLib Expressive rounded preference cards.
 */
public class DrawableStateLinearLayout extends LinearLayout {
    @Nullable
    private int[] mExtraDrawableState;

    public DrawableStateLinearLayout(Context context) {
        super(context);
    }

    public DrawableStateLinearLayout(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    public DrawableStateLinearLayout(
            Context context, @Nullable AttributeSet attrs, @AttrRes int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    public DrawableStateLinearLayout(
            Context context,
            @Nullable AttributeSet attrs,
            @AttrRes int defStyleAttr,
            @StyleRes int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
    }

    public void setExtraDrawableState(@Nullable int[] state) {
        if (!Arrays.equals(mExtraDrawableState, state)) {
            mExtraDrawableState = state;
            refreshDrawableState();
        }
    }

    @Override
    protected int[] onCreateDrawableState(int extraSpace) {
        if (mExtraDrawableState == null || mExtraDrawableState.length == 0) {
            return super.onCreateDrawableState(extraSpace);
        }
        int[] drawableState = super.onCreateDrawableState(extraSpace + mExtraDrawableState.length);
        return mergeDrawableStates(drawableState, mExtraDrawableState);
    }
}
