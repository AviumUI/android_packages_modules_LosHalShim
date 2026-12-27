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
    @Nullable
    private IntFunction<String> mValueFormatter;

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
            notifyChanged();
        }
    }

    public int getValue() {
        return mValue;
    }

    public void setTickVisible(boolean visible) {
        if (mTickVisible != visible) {
            mTickVisible = visible;
            notifyChanged();
        }
    }

    public void setValueFormatter(@Nullable IntFunction<String> formatter) {
        mValueFormatter = formatter;
        notifyChanged();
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

    @Override
    public void onBindViewHolder(@NonNull PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        holder.itemView.setClickable(false);

        TextView summaryView = (TextView) holder.findViewById(android.R.id.summary);
        if (summaryView != null) {
            CharSequence summary = getSummary();
            summaryView.setVisibility(TextUtils.isEmpty(summary) ? View.GONE : View.VISIBLE);
        }

        final TextView valueLabelView = (TextView) holder.findViewById(R.id.slider_value_label);
        if (valueLabelView != null) {
            valueLabelView.setText(formatValue(mValue));
            valueLabelView.setEnabled(isEnabled());
        }

        final Slider slider = (Slider) holder.findViewById(R.id.expressive_slider);
        if (slider != null) {
            slider.clearOnChangeListeners();
            final boolean[] updating = new boolean[]{true};
            try {
                slider.setStepSize(0f);
                if (mMin >= slider.getValueTo()) {
                    slider.setValueTo(mMax);
                    slider.setValueFrom(mMin);
                } else {
                    slider.setValueFrom(mMin);
                    slider.setValueTo(mMax);
                }
                slider.setStepSize(mStep);
                slider.setTickVisible(mTickVisible);
                slider.setLabelFormatter(v -> formatValue(Math.round(v)));
                slider.setValue(snapToRange(mValue));
                slider.setEnabled(isEnabled());
            } finally {
                updating[0] = false;
            }

            slider.addOnChangeListener((s, rawValue, fromUser) -> {
                if (!fromUser || updating[0]) {
                    return;
                }
                int next = snapToRange(Math.round(rawValue));
                if (next == mValue) {
                    return;
                }
                if (callChangeListener(next)) {
                    mValue = next;
                    if (valueLabelView != null) {
                        valueLabelView.setText(formatValue(next));
                    }
                    s.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                } else {
                    updating[0] = true;
                    try {
                        s.setValue(snapToRange(mValue));
                    } finally {
                        updating[0] = false;
                    }
                }
            });
        }
    }
}
