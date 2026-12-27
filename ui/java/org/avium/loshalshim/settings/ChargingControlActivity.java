/*
 * Copyright (C) 2026 The AviumUI Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.loshalshim.settings;

import android.content.Context;
import android.os.Bundle;
import android.text.format.DateFormat;

import androidx.fragment.app.Fragment;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settingslib.widget.MainSwitchPreference;
import com.android.settingslib.widget.SettingsBasePreferenceFragment;
import com.android.settingslib.widget.SliderPreference;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;

import org.avium.loshalshim.health.HealthInterface;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ChargingControlActivity extends BaseLosSettingsActivity {
    @Override
    protected int getTitleResId() {
        return R.string.los_charging_control_title;
    }

    @Override
    protected Fragment createFragment() {
        return new ChargingControlFragment();
    }

    public static class ChargingControlFragment extends SettingsBasePreferenceFragment {
        private HealthInterface mHealth;
        private ListPreference mModePref;
        private Preference mStartTimePref;
        private Preference mTargetTimePref;
        private SliderPreference mLimitPref;

        @Override
        public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
            final Context ctx = requireContext();
            mHealth = HealthInterface.getInstance(ctx);
            PreferenceScreen screen = getPreferenceManager().createPreferenceScreen(ctx);
            setPreferenceScreen(screen);

            if (mHealth.isChargingControlSupported()) {
                MainSwitchPreference enable = new MainSwitchPreference(ctx);
                enable.setPersistent(false);
                enable.setKey("los_cc_enable");
                enable.setTitle(R.string.los_charging_control_enable_title);
                enable.setChecked(mHealth.getEnabled());
                enable.setOnPreferenceChangeListener((p, val) -> {
                    boolean en = (Boolean) val;
                    mHealth.setEnabled(en);
                    updateVisibility(en, mHealth.getMode());
                    return true;
                });
                screen.addPreference(enable);

                mModePref = new ListPreference(ctx);
                mModePref.setPersistent(false);
                mModePref.setKey("los_cc_mode");
                mModePref.setTitle(R.string.los_charging_control_mode_title);
                mModePref.setEntries(new CharSequence[]{
                    getString(R.string.los_charging_control_mode_auto),
                    getString(R.string.los_charging_control_mode_custom),
                    getString(R.string.los_charging_control_mode_limit),
                });
                mModePref.setEntryValues(new CharSequence[]{
                    String.valueOf(HealthInterface.MODE_AUTO),
                    String.valueOf(HealthInterface.MODE_MANUAL),
                    String.valueOf(HealthInterface.MODE_LIMIT),
                });
                mModePref.setValue(String.valueOf(mHealth.getMode()));
                mModePref.setSummaryProvider(ListPreference.SimpleSummaryProvider.getInstance());
                mModePref.setOnPreferenceChangeListener((p, val) -> {
                    int mode = Integer.parseInt(val.toString());
                    mHealth.setMode(mode);
                    updateVisibility(mHealth.getEnabled(), mode);
                    return true;
                });
                screen.addPreference(mModePref);

                mStartTimePref = new Preference(ctx);
                mStartTimePref.setPersistent(false);
                mStartTimePref.setKey("los_cc_start");
                mStartTimePref.setTitle(R.string.los_charging_control_start_time_title);
                mStartTimePref.setSummary(formatSecondsOfDay(mHealth.getStartTime()));
                mStartTimePref.setOnPreferenceClickListener(p -> {
                    showTimePicker(ctx, R.string.los_charging_control_start_time_title,
                            "los_cc_start_picker", mHealth.getStartTime(), s -> {
                                mHealth.setStartTime(s);
                                p.setSummary(formatSecondsOfDay(s));
                            });
                    return true;
                });
                screen.addPreference(mStartTimePref);

                mTargetTimePref = new Preference(ctx);
                mTargetTimePref.setPersistent(false);
                mTargetTimePref.setKey("los_cc_target");
                mTargetTimePref.setTitle(R.string.los_charging_control_target_time_title);
                mTargetTimePref.setSummary(formatSecondsOfDay(mHealth.getTargetTime()));
                mTargetTimePref.setOnPreferenceClickListener(p -> {
                    showTimePicker(ctx, R.string.los_charging_control_target_time_title,
                            "los_cc_target_picker", mHealth.getTargetTime(), s -> {
                                mHealth.setTargetTime(s);
                                p.setSummary(formatSecondsOfDay(s));
                            });
                    return true;
                });
                screen.addPreference(mTargetTimePref);

                mLimitPref = new SliderPreference(ctx);
                mLimitPref.setPersistent(false);
                mLimitPref.setKey("los_cc_limit");
                mLimitPref.setTitle(R.string.los_charging_control_limit_title);
                mLimitPref.setMax(100);
                mLimitPref.setMin(70);
                mLimitPref.setSliderIncrement(1);
                int limit = Math.max(70, Math.min(100, mHealth.getLimit()));
                mLimitPref.setValue(limit);
                mLimitPref.setShowSliderValue(false);
                mLimitPref.setSummary(limit + "%");
                mLimitPref.setHapticFeedbackMode(SliderPreference.HAPTIC_FEEDBACK_MODE_ON_ENDS);
                mLimitPref.setUpdatesContinuously(true);
                mLimitPref.setOnPreferenceChangeListener((p, val) -> {
                    int v = (Integer) val;
                    p.setSummary(v + "%");
                    mHealth.setLimit(v);
                    return true;
                });
                screen.addPreference(mLimitPref);

                updateVisibility(mHealth.getEnabled(), mHealth.getMode());
            }

            if (mHealth.isFastChargeSupported()) {
                int[] modes = mHealth.getSupportedFastChargeModes();
                if (modes != null && modes.length > 1) {
                    List<CharSequence> entries = new ArrayList<>();
                    List<CharSequence> values = new ArrayList<>();
                    for (int m : modes) {
                        if (m == 1) entries.add(getString(R.string.los_fast_charge_normal));
                        else if (m == 2) entries.add(getString(R.string.los_fast_charge_fast));
                        else entries.add(getString(R.string.los_fast_charge_super_fast));
                        values.add(String.valueOf(m));
                    }
                    ListPreference fcPref = new ListPreference(ctx);
                    fcPref.setPersistent(false);
                    fcPref.setKey("los_fast_charge");
                    fcPref.setTitle(R.string.los_fast_charge_title);
                    fcPref.setEntries(entries.toArray(new CharSequence[0]));
                    fcPref.setEntryValues(values.toArray(new CharSequence[0]));
                    fcPref.setValue(String.valueOf(mHealth.getFastChargeMode()));
                    fcPref.setSummaryProvider(ListPreference.SimpleSummaryProvider.getInstance());
                    fcPref.setOnPreferenceChangeListener((p, val) ->
                            mHealth.setFastChargeMode(Integer.parseInt(val.toString())));
                    screen.addPreference(fcPref);
                }
            }
        }

        private void showTimePicker(Context ctx, int titleRes, String tag,
                int currentSeconds, java.util.function.IntConsumer onSelected) {
            int timeFormat = DateFormat.is24HourFormat(ctx)
                    ? TimeFormat.CLOCK_24H : TimeFormat.CLOCK_12H;
            MaterialTimePicker picker = new MaterialTimePicker.Builder()
                    .setTheme(R.style.ThemeOverlay_LosHalShim_MaterialTimePicker)
                    .setTimeFormat(timeFormat)
                    .setHour((currentSeconds / 3600) % 24)
                    .setMinute((currentSeconds % 3600) / 60)
                    .setTitleText(titleRes)
                    .build();
            picker.addOnPositiveButtonClickListener(v -> {
                int seconds = (picker.getHour() * 3600) + (picker.getMinute() * 60);
                onSelected.accept(seconds);
            });
            picker.show(getParentFragmentManager(), tag);
        }

        private void updateVisibility(boolean enabled, int mode) {
            boolean fineGrained = mHealth.allowFineGrainedSettings();
            mModePref.setVisible(fineGrained);
            mModePref.setEnabled(enabled);
            mStartTimePref.setVisible(enabled && fineGrained && mode == HealthInterface.MODE_MANUAL);
            mTargetTimePref.setVisible(enabled && fineGrained && mode == HealthInterface.MODE_MANUAL);
            mLimitPref.setVisible(enabled && (mode == HealthInterface.MODE_LIMIT || !fineGrained));
        }

        private static String formatSecondsOfDay(int sec) {
            int h = (sec / 3600) % 24;
            int m = (sec % 3600) / 60;
            return String.format(Locale.getDefault(), "%02d:%02d", h, m);
        }
    }
}
