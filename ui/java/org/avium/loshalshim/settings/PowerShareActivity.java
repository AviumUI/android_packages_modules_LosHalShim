/*
 * Copyright (C) 2026 The AviumUI Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.loshalshim.settings;

import android.content.Context;
import android.os.Bundle;

import androidx.fragment.app.Fragment;
import androidx.preference.PreferenceScreen;

import com.android.settingslib.widget.FooterPreference;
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
        private static final int MIN_BATTERY_FLOOR = 5;
        private static final int MIN_BATTERY_CEILING = 80;

        private PowerShareManager mPowerShare;
        private MainSwitchPreference mEnablePref;
        private SliderPreference mMinBatteryPref;

        @Override
        public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
            final Context ctx = requireContext();
            mPowerShare = PowerShareManager.getInstance(ctx);
            PreferenceScreen screen = getPreferenceManager().createPreferenceScreen(ctx);
            setPreferenceScreen(screen);

            mEnablePref = new MainSwitchPreference(ctx);
            mEnablePref.setPersistent(false);
            mEnablePref.setKey("los_ps_enable");
            mEnablePref.setTitle(R.string.los_powershare_enable_title);
            mEnablePref.setChecked(mPowerShare.isEnabled());
            mEnablePref.setOnPreferenceChangeListener((p, val) -> {
                boolean requested = (Boolean) val;
                boolean actual = mPowerShare.setEnabled(requested);
                if (actual != requested) {
                    mEnablePref.setChecked(actual);
                    return false;
                }
                return true;
            });
            screen.addPreference(mEnablePref);

            mMinBatteryPref = new SliderPreference(ctx);
            mMinBatteryPref.setPersistent(false);
            mMinBatteryPref.setKey("los_ps_min_batt");
            mMinBatteryPref.setTitle(R.string.los_powershare_min_battery_title);
            mMinBatteryPref.setMax(MIN_BATTERY_CEILING);
            mMinBatteryPref.setMin(MIN_BATTERY_FLOOR);
            mMinBatteryPref.setSliderIncrement(1);
            int cur = clampMinBattery(mPowerShare.getMinBattery());
            mMinBatteryPref.setValue(cur);
            mMinBatteryPref.setShowSliderValue(false);
            mMinBatteryPref.setSummary(cur + "%");
            mMinBatteryPref.setHapticFeedbackMode(SliderPreference.HAPTIC_FEEDBACK_MODE_ON_ENDS);
            mMinBatteryPref.setUpdatesContinuously(true);
            mMinBatteryPref.setOnPreferenceChangeListener((p, val) -> {
                int v = (Integer) val;
                p.setSummary(v + "%");
                mPowerShare.setMinBattery(v);
                return true;
            });
            screen.addPreference(mMinBatteryPref);

            FooterPreference footer = new FooterPreference.Builder(ctx)
                    .setKey("los_ps_footer")
                    .setTitle(R.string.los_powershare_footer)
                    .build();
            screen.addPreference(footer);
        }

        @Override
        public void onResume() {
            super.onResume();
            if (mPowerShare == null) return;
            if (mEnablePref != null) {
                mEnablePref.setChecked(mPowerShare.isEnabled());
            }
            if (mMinBatteryPref != null) {
                int cur = clampMinBattery(mPowerShare.getMinBattery());
                mMinBatteryPref.setValue(cur);
                mMinBatteryPref.setSummary(cur + "%");
            }
        }

        private static int clampMinBattery(int val) {
            return Math.max(MIN_BATTERY_FLOOR, Math.min(MIN_BATTERY_CEILING, val));
        }
    }
}
