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
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceScreen;

import com.android.settingslib.widget.FooterPreference;
import com.android.settingslib.widget.MainSwitchPreference;
import com.android.settingslib.widget.SettingsBasePreferenceFragment;
import com.android.settingslib.widget.SliderPreference;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;

import org.avium.loshalshim.health.HealthInterface;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.function.IntConsumer;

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
        private boolean mFineGrained;
        private MainSwitchPreference mEnablePref;
        private ListPreference mModePref;
        private Preference mStartTimePref;
        private Preference mTargetTimePref;
        private SliderPreference mLimitPref;
        private Preference mResetPref;
        private ListPreference mFastChargePref;

        @Override
        public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
            final Context ctx = requireContext();
            mHealth = HealthInterface.getInstance(ctx);
            PreferenceScreen screen = getPreferenceManager().createPreferenceScreen(ctx);
            setPreferenceScreen(screen);

            if (mHealth.isChargingControlSupported()) {
                mFineGrained = mHealth.allowFineGrainedSettings();

                mEnablePref = new MainSwitchPreference(ctx);
                mEnablePref.setPersistent(false);
                mEnablePref.setKey("los_cc_enable");
                mEnablePref.setTitle(R.string.los_charging_control_enable_title);
                mEnablePref.setChecked(mHealth.getEnabled());
                mEnablePref.setOnPreferenceChangeListener((p, val) -> {
                    boolean en = (Boolean) val;
                    if (!mHealth.setEnabled(en)) {
                        return false;
                    }
                    updateVisibility(en, mHealth.getMode());
                    return true;
                });
                screen.addPreference(mEnablePref);

                PreferenceCategory ccCat = new PreferenceCategory(ctx);
                ccCat.setTitle(R.string.los_charging_control_category);
                screen.addPreference(ccCat);

                mModePref = new ListPreference(ctx);
                mModePref.setPersistent(false);
                mModePref.setKey("los_cc_mode");
                mModePref.setTitle(R.string.los_charging_control_mode_title);
                List<CharSequence> modeEntries = new ArrayList<>();
                List<CharSequence> modeValues = new ArrayList<>();
                modeEntries.add(getString(R.string.los_charging_control_mode_auto));
                modeValues.add(String.valueOf(HealthInterface.MODE_AUTO));
                modeEntries.add(getString(R.string.los_charging_control_mode_custom));
                modeValues.add(String.valueOf(HealthInterface.MODE_MANUAL));
                if (mFineGrained) {
                    modeEntries.add(getString(R.string.los_charging_control_mode_limit));
                    modeValues.add(String.valueOf(HealthInterface.MODE_LIMIT));
                }
                mModePref.setEntries(modeEntries.toArray(new CharSequence[0]));
                mModePref.setEntryValues(modeValues.toArray(new CharSequence[0]));
                mModePref.setSummaryProvider(ListPreference.SimpleSummaryProvider.getInstance());
                mModePref.setOnPreferenceChangeListener((p, val) -> {
                    int mode = Integer.parseInt(val.toString());
                    if (!mHealth.setMode(mode)) {
                        return false;
                    }
                    updateVisibility(mHealth.getEnabled(), mode);
                    return true;
                });
                ccCat.addPreference(mModePref);

                mStartTimePref = new Preference(ctx);
                mStartTimePref.setPersistent(false);
                mStartTimePref.setKey("los_cc_start");
                mStartTimePref.setTitle(R.string.los_charging_control_start_time_title);
                mStartTimePref.setOnPreferenceClickListener(p -> {
                    showTimePicker(ctx, R.string.los_charging_control_start_time_title,
                            "los_cc_start_picker", mHealth.getStartTime(), s -> {
                                if (mHealth.setStartTime(s)) {
                                    p.setSummary(formatSecondsOfDay(ctx, s));
                                }
                            });
                    return true;
                });
                ccCat.addPreference(mStartTimePref);

                mTargetTimePref = new Preference(ctx);
                mTargetTimePref.setPersistent(false);
                mTargetTimePref.setKey("los_cc_target");
                mTargetTimePref.setTitle(R.string.los_charging_control_target_time_title);
                mTargetTimePref.setOnPreferenceClickListener(p -> {
                    showTimePicker(ctx, R.string.los_charging_control_target_time_title,
                            "los_cc_target_picker", mHealth.getTargetTime(), s -> {
                                if (mHealth.setTargetTime(s)) {
                                    p.setSummary(formatSecondsOfDay(ctx, s));
                                }
                            });
                    return true;
                });
                ccCat.addPreference(mTargetTimePref);

                mLimitPref = new SliderPreference(ctx);
                mLimitPref.setPersistent(false);
                mLimitPref.setKey("los_cc_limit");
                mLimitPref.setTitle(R.string.los_charging_control_limit_title);
                mLimitPref.setMax(100);
                mLimitPref.setMin(70);
                mLimitPref.setSliderIncrement(1);
                mLimitPref.setShowSliderValue(false);
                mLimitPref.setHapticFeedbackMode(SliderPreference.HAPTIC_FEEDBACK_MODE_ON_ENDS);
                mLimitPref.setUpdatesContinuously(true);
                mLimitPref.setOnPreferenceChangeListener((p, val) -> {
                    int v = (Integer) val;
                    if (!mHealth.setLimit(v)) {
                        return false;
                    }
                    p.setSummary(v + "%");
                    return true;
                });
                ccCat.addPreference(mLimitPref);

                mResetPref = new Preference(ctx);
                mResetPref.setPersistent(false);
                mResetPref.setKey("los_cc_reset");
                mResetPref.setTitle(R.string.los_charging_control_reset_title);
                mResetPref.setSummary(R.string.los_charging_control_reset_summary);
                mResetPref.setOnPreferenceClickListener(p -> {
                    mHealth.reset();
                    refreshLiveState();
                    return true;
                });
                ccCat.addPreference(mResetPref);
            }

            if (mHealth.isFastChargeSupported()) {
                int[] modes = mHealth.getSupportedFastChargeModes();
                if (modes != null && modes.length > 1) {
                    PreferenceCategory fcCat = new PreferenceCategory(ctx);
                    fcCat.setTitle(R.string.los_fast_charge_category);
                    screen.addPreference(fcCat);

                    List<CharSequence> entries = new ArrayList<>();
                    List<CharSequence> values = new ArrayList<>();
                    for (int m : modes) {
                        if (m == 1) {
                            entries.add(getString(R.string.los_fast_charge_normal));
                        } else if (m == 2) {
                            entries.add(getString(R.string.los_fast_charge_fast));
                        } else {
                            entries.add(getString(R.string.los_fast_charge_super_fast));
                        }
                        values.add(String.valueOf(m));
                    }
                    mFastChargePref = new ListPreference(ctx);
                    mFastChargePref.setPersistent(false);
                    mFastChargePref.setKey("los_fast_charge");
                    mFastChargePref.setTitle(R.string.los_fast_charge_title);
                    mFastChargePref.setEntries(entries.toArray(new CharSequence[0]));
                    mFastChargePref.setEntryValues(values.toArray(new CharSequence[0]));
                    mFastChargePref.setSummaryProvider(
                            ListPreference.SimpleSummaryProvider.getInstance());
                    mFastChargePref.setOnPreferenceChangeListener((p, val) ->
                            mHealth.setFastChargeMode(Integer.parseInt(val.toString())));
                    fcCat.addPreference(mFastChargePref);
                }
            }

            FooterPreference footer = new FooterPreference.Builder(ctx)
                    .setKey("los_cc_footer")
                    .setTitle(R.string.los_charging_control_footer)
                    .build();
            screen.addPreference(footer);

            refreshLiveState();
        }

        @Override
        public void onResume() {
            super.onResume();
            refreshLiveState();
        }

        private void refreshLiveState() {
            if (mHealth == null) return;
            final Context ctx = requireContext();
            if (mEnablePref != null) {
                boolean enabled = mHealth.getEnabled();
                int mode = mHealth.getMode();
                mEnablePref.setChecked(enabled);
                if (mModePref != null) {
                    String modeStr = String.valueOf(mode);
                    if (mModePref.findIndexOfValue(modeStr) >= 0) {
                        mModePref.setValue(modeStr);
                    }
                }
                if (mStartTimePref != null) {
                    mStartTimePref.setSummary(formatSecondsOfDay(ctx, mHealth.getStartTime()));
                }
                if (mTargetTimePref != null) {
                    mTargetTimePref.setSummary(formatSecondsOfDay(ctx, mHealth.getTargetTime()));
                }
                if (mLimitPref != null) {
                    int limit = Math.max(70, Math.min(100, mHealth.getLimit()));
                    mLimitPref.setValue(limit);
                    mLimitPref.setSummary(limit + "%");
                }
                updateVisibility(enabled, mode);
            }
            if (mFastChargePref != null) {
                String fcVal = String.valueOf(mHealth.getFastChargeMode());
                if (mFastChargePref.findIndexOfValue(fcVal) >= 0) {
                    mFastChargePref.setValue(fcVal);
                }
            }
        }

        private void showTimePicker(Context ctx, int titleRes, String tag,
                int currentSeconds, IntConsumer onSelected) {
            if (getParentFragmentManager().findFragmentByTag(tag) != null) {
                return;
            }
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
            if (mModePref != null) {
                mModePref.setVisible(true);
                mModePref.setEnabled(enabled);
            }
            if (mStartTimePref != null) {
                mStartTimePref.setVisible(enabled && mode == HealthInterface.MODE_MANUAL);
            }
            if (mTargetTimePref != null) {
                mTargetTimePref.setVisible(enabled && mode == HealthInterface.MODE_MANUAL);
            }
            if (mLimitPref != null) {
                mLimitPref.setVisible(enabled && mFineGrained && mode == HealthInterface.MODE_LIMIT);
            }
            if (mResetPref != null) {
                mResetPref.setEnabled(enabled);
            }
        }

        private static String formatSecondsOfDay(Context ctx, int sec) {
            Calendar cal = Calendar.getInstance();
            cal.set(Calendar.HOUR_OF_DAY, (sec / 3600) % 24);
            cal.set(Calendar.MINUTE, (sec % 3600) / 60);
            cal.set(Calendar.SECOND, 0);
            return DateFormat.getTimeFormat(ctx).format(cal.getTime());
        }
    }
}
