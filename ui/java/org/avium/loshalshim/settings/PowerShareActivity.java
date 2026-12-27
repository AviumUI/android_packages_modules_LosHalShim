/*
 * Copyright (C) 2026 The AviumUI Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.loshalshim.settings;

import android.content.Context;
import android.os.Bundle;

import androidx.fragment.app.Fragment;
import androidx.preference.PreferenceScreen;

import org.avium.loshalshim.powershare.PowerShareManager;
import org.avium.loshalshim.settings.widget.ExpressivePreferenceFragment;
import org.avium.loshalshim.settings.widget.ExpressiveSliderPreference;
import org.avium.loshalshim.settings.widget.FooterPreference;
import org.avium.loshalshim.settings.widget.MainSwitchPreference;

public class PowerShareActivity extends BaseLosSettingsActivity {
    @Override
    protected int getTitleResId() {
        return R.string.los_powershare_title;
    }

    @Override
    protected Fragment createFragment() {
        return new PowerShareFragment();
    }

    public static class PowerShareFragment extends ExpressivePreferenceFragment {
        private PowerShareManager mPowerShare;
        private MainSwitchPreference mEnablePref;
        private ExpressiveSliderPreference mMinBatteryPref;

        @Override
        public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
            final Context ctx = requireContext();
            mPowerShare = PowerShareManager.getInstance(ctx);
            PreferenceScreen screen = getPreferenceManager().createPreferenceScreen(ctx);
            setPreferenceScreen(screen);

            mEnablePref = new MainSwitchPreference(ctx);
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

            mMinBatteryPref = new ExpressiveSliderPreference(ctx);
            mMinBatteryPref.setKey("los_ps_min_batt");
            mMinBatteryPref.setTitle(R.string.los_powershare_min_battery_title);
            mMinBatteryPref.setSummary(R.string.los_powershare_min_battery_summary);
            mMinBatteryPref.setRange(5, 80, 1);
            mMinBatteryPref.setValue(mPowerShare.getMinBattery());
            mMinBatteryPref.setValueFormatter(v -> v + "%");
            mMinBatteryPref.setOnPreferenceChangeListener((p, val) -> {
                mPowerShare.setMinBattery((Integer) val);
                return true;
            });
            screen.addPreference(mMinBatteryPref);

            FooterPreference footer = new FooterPreference(ctx, R.string.los_powershare_footer);
            footer.setKey("los_ps_footer");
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
                mMinBatteryPref.setValue(mPowerShare.getMinBattery());
            }
        }
    }
}
