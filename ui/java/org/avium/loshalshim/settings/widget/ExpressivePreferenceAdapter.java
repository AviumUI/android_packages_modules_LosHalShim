/*
 * Copyright (C) 2026 The AviumUI Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.loshalshim.settings.widget;

import android.annotation.SuppressLint;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceGroup;
import androidx.preference.PreferenceGroupAdapter;
import androidx.preference.PreferenceViewHolder;

import org.avium.loshalshim.settings.R;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * {@link PreferenceGroupAdapter} implementing Android 17 SettingsLib Expressive card grouping:
 * assigns {@code state_single}, {@code state_first}, {@code state_middle}, and {@code state_last}
 * to {@link DrawableStateLinearLayout} preference rows so adjacent items in a section share inner
 * 4dp corners and outer 20dp corners.
 */
@SuppressLint("RestrictedApi")
public class ExpressivePreferenceAdapter extends PreferenceGroupAdapter {
    private static final int[] STATE_SINGLE = new int[]{android.R.attr.state_single};
    private static final int[] STATE_FIRST = new int[]{android.R.attr.state_first};
    private static final int[] STATE_MIDDLE = new int[]{android.R.attr.state_middle};
    private static final int[] STATE_LAST = new int[]{android.R.attr.state_last};

    private int[] mItemPositionStates = new int[0];
    private Map<Preference, Integer> mPreferenceToState = new HashMap<>();
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final Runnable mSyncRunnable = this::updatePreferencesList;

    public ExpressivePreferenceAdapter(@NonNull PreferenceGroup preferenceGroup) {
        super(preferenceGroup);
        updatePreferencesList();
    }

    @Override
    public void onPreferenceHierarchyChange(@NonNull Preference preference) {
        super.onPreferenceHierarchyChange(preference);
        mHandler.removeCallbacks(mSyncRunnable);
        mHandler.post(mSyncRunnable);
    }

    @Override
    public void onBindViewHolder(@NonNull PreferenceViewHolder holder, int position) {
        super.onBindViewHolder(holder, position);
        updateBackground(holder, position);
    }

    public boolean isGroupItem(int position) {
        return position >= 0 && position < mItemPositionStates.length
                && mItemPositionStates[position] != 0;
    }

    private void updatePreferencesList() {
        Map<Preference, Integer> oldMap = mPreferenceToState;
        mItemPositionStates = buildItemPositionStates();

        Map<Preference, Integer> newMap = new HashMap<>();
        int count = getItemCount();
        for (int i = 0; i < count; i++) {
            Preference pref = getItem(i);
            if (pref != null && i < mItemPositionStates.length) {
                newMap.put(pref, mItemPositionStates[i]);
            }
        }
        mPreferenceToState = newMap;

        for (int i = 0; i < count; i++) {
            Preference pref = getItem(i);
            if (pref == null) continue;
            Integer newState = newMap.get(pref);
            Integer oldState = oldMap.get(pref);
            if (!Objects.equals(oldState, newState)) {
                notifyItemChanged(i);
            }
        }
    }

    private int[] buildItemPositionStates() {
        int count = getItemCount();
        int[] states = new int[count];

        int prevItemIndex = -2;
        Preference previousParent = null;
        Preference currentParent = null;
        boolean itemSkipped = true;

        for (int i = 0; i < count; i++) {
            Preference pref = getItem(i);
            if (pref == null || isGroupDivider(pref)) {
                states[i] = 0;
                itemSkipped = true;
                continue;
            }

            previousParent = currentParent;
            currentParent = pref.getParent();
            boolean changedParent = previousParent != currentParent && currentParent != null;

            if (itemSkipped || changedParent) {
                closeGroup(states, prevItemIndex);
                states[i] = android.R.attr.state_first;
            } else {
                states[i] = android.R.attr.state_middle;
            }
            prevItemIndex = i;
            itemSkipped = false;
        }
        closeGroup(states, prevItemIndex);
        return states;
    }

    private static void closeGroup(int[] states, int index) {
        if (index >= 0 && index < states.length) {
            if (states[index] == android.R.attr.state_first) {
                states[index] = android.R.attr.state_single;
            } else if (states[index] != 0) {
                states[index] = android.R.attr.state_last;
            }
        }
    }

    private static boolean isGroupDivider(Preference preference) {
        return preference instanceof ExpressiveGroupDivider
                || preference instanceof PreferenceCategory;
    }

    private void updateBackground(@NonNull PreferenceViewHolder holder, int position) {
        View view = holder.itemView;
        if (!(view instanceof DrawableStateLinearLayout)) {
            return;
        }
        DrawableStateLinearLayout layout = (DrawableStateLinearLayout) view;
        if (position < 0 || position >= mItemPositionStates.length
                || mItemPositionStates[position] == 0) {
            layout.setExtraDrawableState(null);
            return;
        }

        if (layout.getBackground() == null) {
            layout.setBackgroundResource(R.drawable.los_round_background_stateful);
        }
        Drawable bg = layout.getBackground();
        if (bg != null) {
            Rect pad = new Rect();
            bg.getPadding(pad);
            layout.setPadding(pad.left, pad.top, pad.right, pad.bottom);
        }

        layout.setExtraDrawableState(stateSetFor(mItemPositionStates[position]));
    }

    private static int[] stateSetFor(int positionState) {
        if (positionState == android.R.attr.state_single) return STATE_SINGLE;
        if (positionState == android.R.attr.state_first) return STATE_FIRST;
        if (positionState == android.R.attr.state_middle) return STATE_MIDDLE;
        return STATE_LAST;
    }
}
