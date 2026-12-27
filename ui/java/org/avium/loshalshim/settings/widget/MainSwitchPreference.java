/*
 * Copyright (C) 2026 The AviumUI Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.loshalshim.settings.widget;

import android.content.Context;
import android.text.TextUtils;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.preference.PreferenceViewHolder;
import androidx.preference.TwoStatePreference;

import com.google.android.material.materialswitch.MaterialSwitch;

import org.avium.loshalshim.settings.R;

/**
 * Expressive tonal pill master toggle matching {@code SettingsLibMainSwitchPreference}.
 */
public class MainSwitchPreference extends TwoStatePreference implements ExpressiveGroupDivider {

    public MainSwitchPreference(@NonNull Context context) {
        super(context);
        setLayoutResource(R.layout.los_preference_main_switch);
        setPersistent(false);
    }

    @Override
    public void onBindViewHolder(@NonNull PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        View frame = holder.findViewById(R.id.main_switch_frame);
        if (frame != null) {
            frame.setEnabled(isEnabled());
        }
        TextView summaryView = (TextView) holder.findViewById(android.R.id.summary);
        if (summaryView != null) {
            CharSequence summary = getSummary();
            summaryView.setText(summary);
            summaryView.setVisibility(TextUtils.isEmpty(summary) ? View.GONE : View.VISIBLE);
        }
        MaterialSwitch switchWidget = (MaterialSwitch) holder.findViewById(R.id.main_switch_widget);
        if (switchWidget != null) {
            switchWidget.setChecked(isChecked());
            switchWidget.setEnabled(isEnabled());
        }
    }
}
