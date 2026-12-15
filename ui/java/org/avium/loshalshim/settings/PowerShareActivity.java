/*
 * Copyright (C) 2026 The AviumUI Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.loshalshim.settings;

import android.content.Context;
import android.os.Bundle;

import androidx.fragment.app.Fragment;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceScreen;
import androidx.preference.SeekBarPreference;
import androidx.preference.SwitchPreferenceCompat;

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

    public static class PowerShareFragment extends PreferenceFragmentCompat {
        @Override
        public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
            final Context ctx = requireContext();
            final PowerShareManager ps = PowerShareManager.getInstance(ctx);
            PreferenceScreen screen = getPreferenceManager().createPreferenceScreen(ctx);
            setPreferenceScreen(screen);

            SwitchPreferenceCompat enable = new SwitchPreferenceCompat(ctx);
            enable.setPersistent(false);
            enable.setKey("los_ps_enable");
            enable.setTitle(R.string.los_powershare_enable_title);
            enable.setChecked(ps.isEnabled());
            enable.setOnPreferenceChangeListener((p, val) -> {
                ps.setEnabled((Boolean) val);
                return true;
            });
            screen.addPreference(enable);

            SeekBarPreference minBatt = new SeekBarPreference(ctx);
            minBatt.setPersistent(false);
            minBatt.setKey("los_ps_min_batt");
            minBatt.setTitle(R.string.los_powershare_min_battery_title);
            minBatt.setMin(10);
            minBatt.setMax(90);
            int cur = Math.max(10, Math.min(90, ps.getMinBattery()));
            minBatt.setValue(cur);
            minBatt.setShowSeekBarValue(false);
            minBatt.setSummary(cur + "%");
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
