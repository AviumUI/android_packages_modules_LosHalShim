/*
 * Copyright (C) 2026 The AviumUI Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.loshalshim.settings.widget;

import android.content.Context;
import android.text.TextUtils;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.preference.Preference;
import androidx.preference.PreferenceViewHolder;

import com.google.android.material.slider.Slider;

import org.avium.loshalshim.settings.R;

import java.util.function.IntFunction;

/**
 * Expressive Material 3 {@link Slider} preference card with a live formatted value readout
 * and subtle haptic tick feedback on step changes.
 */
public class ExpressiveSliderPreference extends Preference {
    private int mMin = 0;
    private int mMax = 100;
    private int mStep = 1;
    private int mValue = 0;
    private boolean mTickVisible = false;
    private boolean mUpdatingSlider = false;
    @Nullable
    private IntFunction<String> mValueFormatter;
    @Nullable
    private TextView mValueLabelView;
    @Nullable
    private Slider mSliderView;

    public ExpressiveSliderPreference(@NonNull Context context) {
        super(context);
        setLayoutResource(R.layout.los_preference_slider);
        setPersistent(false);
        setSelectable(false);
    }

    public void setRange(int min, int max, int step) {
        mStep = Math.max(1, step);
        mMin = min;
        int span = Math.max(mStep, max - min);
        mMax = min + (span / mStep) * mStep;
        mValue = snapToRange(mValue);
        notifyChanged();
    }

    public void setValue(int value) {
        int snapped = snapToRange(value);
        if (mValue != snapped) {
            mValue = snapped;
            updateBoundViews();
        }
    }

    public int getValue() {
        return mValue;
    }

    public void setTickVisible(boolean visible) {
        mTickVisible = visible;
    }

    public void setValueFormatter(@Nullable IntFunction<String> formatter) {
        mValueFormatter = formatter;
        updateBoundViews();
    }

    private int snapToRange(int raw) {
        int clamped = Math.max(mMin, Math.min(mMax, raw));
        int offset = Math.round((float) (clamped - mMin) / mStep) * mStep;
        return Math.max(mMin, Math.min(mMax, mMin + offset));
    }

    private String formatValue(int value) {
        if (mValueFormatter != null) {
            return mValueFormatter.apply(value);
        }
        return String.valueOf(value);
    }

    private void updateBoundViews() {
        if (mValueLabelView != null) {
            mValueLabelView.setText(formatValue(mValue));
        }
        if (mSliderView != null) {
            mUpdatingSlider = true;
            try {
                float target = mValue;
                if (Float.compare(mSliderView.getValue(), target) != 0) {
                    mSliderView.setValue(target);
                }
            } finally {
                mUpdatingSlider = false;
            }
        }
    }

    @Override
    public void onBindViewHolder(@NonNull PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        holder.itemView.setClickable(false);

        TextView summaryView = (TextView) holder.findViewById(android.R.id.summary);
        if (summaryView != null) {
            CharSequence summary = getSummary();
            summaryView.setVisibility(TextUtils.isEmpty(summary) ? View.GONE : View.VISIBLE);
        }

        mValueLabelView = (TextView) holder.findViewById(R.id.slider_value_label);
        if (mValueLabelView != null) {
            mValueLabelView.setText(formatValue(mValue));
            mValueLabelView.setEnabled(isEnabled());
        }

        Slider slider = (Slider) holder.findViewById(R.id.expressive_slider);
        mSliderView = slider;
        if (slider != null) {
            slider.clearOnChangeListeners();
            mUpdatingSlider = true;
            try {
                slider.setValueFrom(mMin);
                slider.setValueTo(mMax);
                slider.setStepSize(mStep);
                slider.setTickVisible(mTickVisible);
                slider.setLabelFormatter(v -> formatValue(Math.round(v)));
                slider.setValue(snapToRange(mValue));
                slider.setEnabled(isEnabled());
            } finally {
                mUpdatingSlider = false;
            }

            slider.addOnChangeListener((s, rawValue, fromUser) -> {
                if (!fromUser || mUpdatingSlider) {
                    return;
                }
                int next = snapToRange(Math.round(rawValue));
                if (next == mValue) {
                    return;
                }
                if (callChangeListener(next)) {
                    mValue = next;
                    if (mValueLabelView != null) {
                        mValueLabelView.setText(formatValue(next));
                    }
                    s.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                } else {
                    mUpdatingSlider = true;
                    try {
                        s.setValue(mValue);
                    } finally {
                        mUpdatingSlider = false;
                    }
                }
            });
        }
    }
}
