/*
 * Copyright (C) 2026 The AviumUI Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.loshalshim.settings;

import android.content.Context;
import android.os.Bundle;

import androidx.fragment.app.Fragment;
import androidx.preference.PreferenceScreen;

import com.android.settingslib.widget.MainSwitchPreference;
import com.android.settingslib.widget.SettingsBasePreferenceFragment;
import com.android.settingslib.widget.SliderPreference;

import org.avium.loshalshim.powershare.PowerShareManager;

public class PowerShareActivity extends BaseLosSettingsActivity {
    @Override
    protected int getTitleResId() {
        return R.string.los_powershare_title;
    }

    @Override
    protected Fragment createFragment() {
        return new PowerShareFragment();
    }

    public static class PowerShareFragment extends SettingsBasePreferenceFragment {
        @Override
        public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
            final Context ctx = requireContext();
            final PowerShareManager ps = PowerShareManager.getInstance(ctx);
            PreferenceScreen screen = getPreferenceManager().createPreferenceScreen(ctx);
            setPreferenceScreen(screen);

            MainSwitchPreference enable = new MainSwitchPreference(ctx);
            enable.setPersistent(false);
            enable.setKey("los_ps_enable");
            enable.setTitle(R.string.los_powershare_enable_title);
            enable.setChecked(ps.isEnabled());
            enable.setOnPreferenceChangeListener((p, val) -> {
                ps.setEnabled((Boolean) val);
                return true;
            });
            screen.addPreference(enable);

            SliderPreference minBatt = new SliderPreference(ctx);
            minBatt.setPersistent(false);
            minBatt.setKey("los_ps_min_batt");
            minBatt.setTitle(R.string.los_powershare_min_battery_title);
            minBatt.setMax(90);
            minBatt.setMin(10);
            minBatt.setSliderIncrement(1);
            int cur = Math.max(10, Math.min(90, ps.getMinBattery()));
            minBatt.setValue(cur);
            minBatt.setShowSliderValue(false);
            minBatt.setSummary(cur + "%");
            minBatt.setHapticFeedbackMode(SliderPreference.HAPTIC_FEEDBACK_MODE_ON_ENDS);
            minBatt.setUpdatesContinuously(true);
            minBatt.setOnPreferenceChangeListener((p, val) -> {
                int v = (Integer) val;
                p.setSummary(v + "%");
                ps.setMinBattery(v);
                return true;
            });
            screen.addPreference(minBatt);
        }
    }
}
