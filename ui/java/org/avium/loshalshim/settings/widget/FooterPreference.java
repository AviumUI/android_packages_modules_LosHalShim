/*
 * Copyright (C) 2026 The AviumUI Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.loshalshim.settings.widget;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.preference.Preference;

import org.avium.loshalshim.settings.R;

/**
 * Expressive informational footer matching {@code SettingsLibFooterPreference}.
 */
public class FooterPreference extends Preference implements ExpressiveGroupDivider {

    public FooterPreference(@NonNull Context context) {
        super(context);
        setLayoutResource(R.layout.los_preference_footer);
        setSelectable(false);
        setPersistent(false);
    }

    public FooterPreference(@NonNull Context context, @StringRes int titleResId) {
        this(context);
        setTitle(titleResId);
    }
}
