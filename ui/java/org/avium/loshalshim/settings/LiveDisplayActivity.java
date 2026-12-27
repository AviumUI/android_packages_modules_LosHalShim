/*
 * Copyright (C) 2026 The AviumUI Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.loshalshim.settings;

import android.content.Context;
import android.os.Bundle;
import android.util.Range;

import androidx.fragment.app.Fragment;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceGroup;
import androidx.preference.PreferenceScreen;
import androidx.preference.SwitchPreferenceCompat;

import com.android.settingslib.widget.FooterPreference;
import com.android.settingslib.widget.SettingsBasePreferenceFragment;
import com.android.settingslib.widget.SliderPreference;

import org.avium.loshalshim.hardware.DisplayMode;
import org.avium.loshalshim.hardware.HSIC;
import org.avium.loshalshim.hardware.LineageHardwareManager;
import org.avium.loshalshim.hardware.LiveDisplayConfig;
import org.avium.loshalshim.hardware.LiveDisplayManager;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

public class LiveDisplayActivity extends BaseLosSettingsActivity {
    @Override
    protected int getTitleResId() {
        return R.string.los_livedisplay_title;
    }

    @Override
    protected Fragment createFragment() {
        return new LiveDisplayFragment();
    }

    public static class LiveDisplayFragment extends SettingsBasePreferenceFragment {
        private LiveDisplayManager mLiveDisplay;
        private LineageHardwareManager mHardware;
        private LiveDisplayConfig mConfig;

        private ListPreference mModePref;
        private SliderPreference mDayTempPref;
        private SliderPreference mNightTempPref;
        private ListPreference mProfilePref;
        private SwitchPreferenceCompat mOutdoorPref;
        private SwitchPreferenceCompat mAntiFlickerPref;
        private SwitchPreferenceCompat mReadingPref;
        private SwitchPreferenceCompat mCabcPref;
        private SwitchPreferenceCompat mColorEnhancePref;
        private SwitchPreferenceCompat mAutoContrastPref;
        private SwitchPreferenceCompat mTouchPollingPref;
        private SwitchPreferenceCompat mTouchSensitivityPref;
        private SwitchPreferenceCompat mTouchHoveringPref;

        private final SliderPreference[] mRgbSliders = new SliderPreference[3];
        private final float[] mRgbValues = new float[]{1f, 1f, 1f};

        private final SliderPreference[] mPaSliders = new SliderPreference[4];
        private final float[] mPaValues = new float[]{0f, 0f, 0f, 0f, 0f};
        private List<Range<Float>> mPaRanges;

        @Override
        public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
            final Context ctx = requireContext();
            PreferenceScreen screen = getPreferenceManager().createPreferenceScreen(ctx);
            setPreferenceScreen(screen);

            mLiveDisplay = LiveDisplayManager.getInstance(ctx);
            mHardware = LineageHardwareManager.getInstance(ctx);
            mConfig = mLiveDisplay.getConfig();

            if (mConfig != null && mConfig.isAvailable()) {
                buildLiveDisplayPrefs(ctx, screen);
            } else if (mHardware.isSupported(LineageHardwareManager.FEATURE_READING_ENHANCEMENT)) {
                PreferenceCategory enhCat = new PreferenceCategory(ctx);
                enhCat.setTitle(R.string.los_livedisplay_enhancements_category);
                screen.addPreference(enhCat);
                mReadingPref = createSwitch(ctx, "los_ld_reading",
                        R.string.los_livedisplay_reading_mode_title,
                        R.string.los_livedisplay_reading_mode_summary,
                        mHardware.get(LineageHardwareManager.FEATURE_READING_ENHANCEMENT),
                        v -> mHardware.set(LineageHardwareManager.FEATURE_READING_ENHANCEMENT, v));
                enhCat.addPreference(mReadingPref);
            }

            buildTouchPrefs(ctx, screen);

            FooterPreference footer = new FooterPreference.Builder(ctx)
                    .setKey("los_ld_footer")
                    .setTitle(R.string.los_livedisplay_footer)
                    .build();
            screen.addPreference(footer);
        }

        @Override
        public void onResume() {
            super.onResume();
            refreshLiveState();
        }

        private void buildLiveDisplayPrefs(Context ctx, PreferenceScreen screen) {
            PreferenceCategory displayCat = new PreferenceCategory(ctx);
            displayCat.setTitle(R.string.los_livedisplay_display_category);
            screen.addPreference(displayCat);

            List<CharSequence> modeEntries = new ArrayList<>();
            List<CharSequence> modeValues = new ArrayList<>();
            modeEntries.add(getString(R.string.los_livedisplay_mode_off));
            modeValues.add(String.valueOf(LiveDisplayManager.MODE_OFF));
            if (mConfig.hasFeature(LiveDisplayManager.MODE_AUTO)) {
                modeEntries.add(getString(R.string.los_livedisplay_mode_auto));
                modeValues.add(String.valueOf(LiveDisplayManager.MODE_AUTO));
            }
            if (mConfig.hasFeature(LiveDisplayManager.MODE_DAY)) {
                modeEntries.add(getString(R.string.los_livedisplay_mode_day));
                modeValues.add(String.valueOf(LiveDisplayManager.MODE_DAY));
            }
            if (mConfig.hasFeature(LiveDisplayManager.MODE_NIGHT)) {
                modeEntries.add(getString(R.string.los_livedisplay_mode_night));
                modeValues.add(String.valueOf(LiveDisplayManager.MODE_NIGHT));
            }
            if (mConfig.hasFeature(LiveDisplayManager.MODE_OUTDOOR)) {
                modeEntries.add(getString(R.string.los_livedisplay_mode_outdoor));
                modeValues.add(String.valueOf(LiveDisplayManager.MODE_OUTDOOR));
            }
            if (modeValues.size() > 1) {
                mModePref = new ListPreference(ctx);
                mModePref.setPersistent(false);
                mModePref.setKey("los_ld_mode");
                mModePref.setTitle(R.string.los_livedisplay_mode_title);
                mModePref.setEntries(modeEntries.toArray(new CharSequence[0]));
                mModePref.setEntryValues(modeValues.toArray(new CharSequence[0]));
                String modeStr = String.valueOf(mLiveDisplay.getMode());
                if (mModePref.findIndexOfValue(modeStr) >= 0) {
                    mModePref.setValue(modeStr);
                }
                mModePref.setSummaryProvider(ListPreference.SimpleSummaryProvider.getInstance());
                mModePref.setOnPreferenceChangeListener((p, val) -> {
                    int mode = Integer.parseInt(val.toString());
                    return mLiveDisplay.setMode(mode);
                });
                displayCat.addPreference(mModePref);
            }

            Range<Integer> tempRange = mConfig.getColorTemperatureRange();
            int minK = snapTemp(tempRange != null ? tempRange.getLower() : 1000, 1000);
            int maxK = snapTemp(tempRange != null ? tempRange.getUpper() : 10000, 10000);
            if (maxK <= minK) {
                minK = 1000;
                maxK = 10000;
            }
            if (mConfig.hasFeature(LiveDisplayManager.MODE_DAY)
                    || mConfig.hasFeature(LiveDisplayManager.MODE_AUTO)) {
                mDayTempPref = createTempBar(ctx, "los_ld_day",
                        R.string.los_livedisplay_day_temp_title, minK, maxK,
                        mLiveDisplay.getDayColorTemperature(),
                        mLiveDisplay::setDayColorTemperature);
                displayCat.addPreference(mDayTempPref);
            }
            if (mConfig.hasFeature(LiveDisplayManager.MODE_NIGHT)
                    || mConfig.hasFeature(LiveDisplayManager.MODE_AUTO)) {
                mNightTempPref = createTempBar(ctx, "los_ld_night",
                        R.string.los_livedisplay_night_temp_title, minK, maxK,
                        mLiveDisplay.getNightColorTemperature(),
                        mLiveDisplay::setNightColorTemperature);
                displayCat.addPreference(mNightTempPref);
            }

            if (mConfig.hasFeature(LiveDisplayManager.FEATURE_DISPLAY_MODES)) {
                final DisplayMode[] modes = mHardware.getDisplayModes();
                if (modes != null && modes.length > 0) {
                    mProfilePref = new ListPreference(ctx);
                    mProfilePref.setPersistent(false);
                    mProfilePref.setKey("los_ld_profile");
                    mProfilePref.setTitle(R.string.los_livedisplay_color_profile_title);
                    CharSequence[] names = new CharSequence[modes.length];
                    CharSequence[] ids = new CharSequence[modes.length];
                    for (int i = 0; i < modes.length; i++) {
                        names[i] = modes[i].name;
                        ids[i] = String.valueOf(modes[i].id);
                    }
                    mProfilePref.setEntries(names);
                    mProfilePref.setEntryValues(ids);
                    DisplayMode cur = mHardware.getCurrentDisplayMode();
                    if (cur != null) {
                        String curId = String.valueOf(cur.id);
                        if (mProfilePref.findIndexOfValue(curId) >= 0) {
                            mProfilePref.setValue(curId);
                        }
                    }
                    mProfilePref.setSummaryProvider(
                            ListPreference.SimpleSummaryProvider.getInstance());
                    mProfilePref.setOnPreferenceChangeListener((p, val) -> {
                        int tid = Integer.parseInt(val.toString());
                        for (DisplayMode dm : modes) {
                            if (dm.id == tid) {
                                boolean ok = mHardware.setDisplayMode(dm, true);
                                if (ok) {
                                    refreshPictureAdjustment();
                                }
                                return ok;
                            }
                        }
                        return false;
                    });
                    displayCat.addPreference(mProfilePref);
                }
            }

            if (displayCat.getPreferenceCount() == 0) {
                screen.removePreference(displayCat);
            }

            // Display enhancements category
            PreferenceCategory enhCat = new PreferenceCategory(ctx);
            enhCat.setTitle(R.string.los_livedisplay_enhancements_category);
            screen.addPreference(enhCat);

            if (mConfig.hasFeature(LiveDisplayManager.MODE_OUTDOOR)) {
                mOutdoorPref = createSwitch(ctx, "los_ld_outdoor",
                        R.string.los_livedisplay_auto_outdoor_title,
                        R.string.los_livedisplay_auto_outdoor_summary,
                        mLiveDisplay.isAutomaticOutdoorModeEnabled(),
                        mLiveDisplay::setAutomaticOutdoorModeEnabled);
                enhCat.addPreference(mOutdoorPref);
            }
            if (mConfig.hasFeature(LiveDisplayManager.FEATURE_ANTI_FLICKER)) {
                mAntiFlickerPref = createSwitch(ctx, "los_ld_antiflicker",
                        R.string.los_livedisplay_anti_flicker_title,
                        R.string.los_livedisplay_anti_flicker_summary,
                        mLiveDisplay.isAntiFlickerEnabled(),
                        mLiveDisplay::setAntiFlickerEnabled);
                enhCat.addPreference(mAntiFlickerPref);
            }
            if (mHardware.isSupported(LineageHardwareManager.FEATURE_READING_ENHANCEMENT)) {
                mReadingPref = createSwitch(ctx, "los_ld_reading",
                        R.string.los_livedisplay_reading_mode_title,
                        R.string.los_livedisplay_reading_mode_summary,
                        mHardware.get(LineageHardwareManager.FEATURE_READING_ENHANCEMENT),
                        v -> mHardware.set(LineageHardwareManager.FEATURE_READING_ENHANCEMENT, v));
                enhCat.addPreference(mReadingPref);
            }
            if (mConfig.hasFeature(LiveDisplayManager.FEATURE_CABC)) {
                mCabcPref = createSwitch(ctx, "los_ld_cabc",
                        R.string.los_livedisplay_cabc_title,
                        R.string.los_livedisplay_cabc_summary,
                        mLiveDisplay.isCABCEnabled(),
                        mLiveDisplay::setCABCEnabled);
                enhCat.addPreference(mCabcPref);
            }
            if (mConfig.hasFeature(LiveDisplayManager.FEATURE_COLOR_ENHANCEMENT)) {
                mColorEnhancePref = createSwitch(ctx, "los_ld_enhance",
                        R.string.los_livedisplay_color_enhance_title,
                        R.string.los_livedisplay_color_enhance_summary,
                        mLiveDisplay.isColorEnhancementEnabled(),
                        mLiveDisplay::setColorEnhancementEnabled);
                enhCat.addPreference(mColorEnhancePref);
            }
            if (mConfig.hasFeature(LiveDisplayManager.FEATURE_AUTO_CONTRAST)) {
                mAutoContrastPref = createSwitch(ctx, "los_ld_contrast",
                        R.string.los_livedisplay_auto_contrast_title,
                        R.string.los_livedisplay_auto_contrast_summary,
                        mLiveDisplay.isAutoContrastEnabled(),
                        mLiveDisplay::setAutoContrastEnabled);
                enhCat.addPreference(mAutoContrastPref);
            }

            if (enhCat.getPreferenceCount() == 0) {
                screen.removePreference(enhCat);
            }

            // Color calibration (RGB)
            if (mConfig.hasFeature(LiveDisplayManager.FEATURE_COLOR_ADJUSTMENT)) {
                PreferenceCategory rgbCat = new PreferenceCategory(ctx);
                rgbCat.setTitle(R.string.los_livedisplay_color_calib_category);
                screen.addPreference(rgbCat);

                float[] adj = mLiveDisplay.getColorAdjustment();
                if (adj != null && adj.length == 3) {
                    System.arraycopy(adj, 0, mRgbValues, 0, 3);
                }
                int[] titles = {
                    R.string.los_livedisplay_color_red,
                    R.string.los_livedisplay_color_green,
                    R.string.los_livedisplay_color_blue,
                };
                for (int i = 0; i < 3; i++) {
                    final int ch = i;
                    SliderPreference sb = new SliderPreference(ctx);
                    sb.setPersistent(false);
                    sb.setKey("los_ld_rgb_" + i);
                    sb.setTitle(titles[i]);
                    sb.setMax(100);
                    sb.setMin(10);
                    sb.setSliderIncrement(1);
                    int curVal = Math.max(10, Math.min(100, Math.round(mRgbValues[i] * 100f)));
                    sb.setValue(curVal);
                    sb.setShowSliderValue(false);
                    sb.setSummary(curVal + "%");
                    sb.setHapticFeedbackMode(SliderPreference.HAPTIC_FEEDBACK_MODE_ON_ENDS);
                    sb.setUpdatesContinuously(true);
                    sb.setOnPreferenceChangeListener((p, val) -> {
                        int v = (Integer) val;
                        mRgbValues[ch] = v / 100f;
                        p.setSummary(v + "%");
                        mLiveDisplay.setColorAdjustment(mRgbValues);
                        return true;
                    });
                    mRgbSliders[i] = sb;
                    rgbCat.addPreference(sb);
                }

                Preference resetRgb = new Preference(ctx);
                resetRgb.setPersistent(false);
                resetRgb.setKey("los_ld_rgb_reset");
                resetRgb.setTitle(R.string.los_livedisplay_reset_title);
                resetRgb.setSummary(R.string.los_livedisplay_reset_summary);
                resetRgb.setOnPreferenceClickListener(p -> {
                    mRgbValues[0] = 1f;
                    mRgbValues[1] = 1f;
                    mRgbValues[2] = 1f;
                    mLiveDisplay.setColorAdjustment(mRgbValues);
                    for (SliderPreference s : mRgbSliders) {
                        if (s != null) {
                            s.setValue(100);
                            s.setSummary("100%");
                        }
                    }
                    return true;
                });
                rgbCat.addPreference(resetRgb);
            }

            // Picture adjustment (HSIC)
            if (mConfig.hasFeature(LiveDisplayManager.FEATURE_PICTURE_ADJUSTMENT)) {
                PreferenceCategory paCat = new PreferenceCategory(ctx);
                paCat.setTitle(R.string.los_livedisplay_picture_adj_category);
                screen.addPreference(paCat);

                mPaRanges = mConfig.getPictureAdjustmentRanges();
                HSIC cur = mLiveDisplay.getPictureAdjustment();
                HSIC def = mLiveDisplay.getDefaultPictureAdjustment();
                float[] initial = cur != null ? cur.toFloatArray()
                        : (def != null ? def.toFloatArray() : new float[]{0f, 0f, 0f, 0f, 0f});
                System.arraycopy(initial, 0, mPaValues, 0, Math.min(initial.length, mPaValues.length));

                int[] labels = {
                    R.string.los_livedisplay_adj_hue,
                    R.string.los_livedisplay_adj_saturation,
                    R.string.los_livedisplay_adj_intensity,
                    R.string.los_livedisplay_adj_contrast,
                };
                for (int i = 0; i < 4; i++) {
                    final int idx = i;
                    Range<Float> r = getPaRange(i);
                    final float lo = r.getLower();
                    final float hi = r.getUpper();

                    SliderPreference sb = new SliderPreference(ctx);
                    sb.setPersistent(false);
                    sb.setKey("los_ld_pa_" + i);
                    sb.setTitle(labels[i]);
                    sb.setMax(100);
                    sb.setMin(0);
                    sb.setSliderIncrement(1);
                    int pct = toPercent(mPaValues[i], lo, hi);
                    sb.setValue(pct);
                    sb.setShowSliderValue(false);
                    sb.setSummary(pct + "%");
                    sb.setHapticFeedbackMode(SliderPreference.HAPTIC_FEEDBACK_MODE_ON_ENDS);
                    sb.setUpdatesContinuously(true);
                    sb.setOnPreferenceChangeListener((p, val) -> {
                        int iv = (Integer) val;
                        mPaValues[idx] = lo + (iv / 100f) * (hi - lo);
                        p.setSummary(iv + "%");
                        mLiveDisplay.setPictureAdjustment(new HSIC(
                                mPaValues[0], mPaValues[1], mPaValues[2],
                                mPaValues[3], mPaValues[4]));
                        return true;
                    });
                    mPaSliders[i] = sb;
                    paCat.addPreference(sb);
                }

                Preference resetPa = new Preference(ctx);
                resetPa.setPersistent(false);
                resetPa.setKey("los_ld_pa_reset");
                resetPa.setTitle(R.string.los_livedisplay_reset_title);
                resetPa.setSummary(R.string.los_livedisplay_reset_summary);
                resetPa.setOnPreferenceClickListener(p -> {
                    HSIC resetTarget = mLiveDisplay.getDefaultPictureAdjustment();
                    if (resetTarget == null) {
                        resetTarget = new HSIC(0f, 0f, 0f, 0f, 0f);
                    }
                    mLiveDisplay.setPictureAdjustment(resetTarget);
                    applyPaValuesToSliders(resetTarget.toFloatArray());
                    return true;
                });
                paCat.addPreference(resetPa);
            }
        }

        private void buildTouchPrefs(Context ctx, PreferenceGroup screen) {
            boolean polling = mHardware.isSupported(
                    LineageHardwareManager.FEATURE_HIGH_TOUCH_POLLING_RATE);
            boolean glove = mHardware.isSupported(
                    LineageHardwareManager.FEATURE_HIGH_TOUCH_SENSITIVITY);
            boolean hover = mHardware.isSupported(
                    LineageHardwareManager.FEATURE_TOUCH_HOVERING);
            if (!polling && !glove && !hover) return;

            PreferenceCategory cat = new PreferenceCategory(ctx);
            cat.setTitle(R.string.los_touch_category);
            screen.addPreference(cat);

            if (polling) {
                mTouchPollingPref = createSwitch(ctx, "los_touch_polling",
                        R.string.los_touch_polling_title,
                        R.string.los_touch_polling_summary,
                        mHardware.get(LineageHardwareManager.FEATURE_HIGH_TOUCH_POLLING_RATE),
                        v -> mHardware.set(
                                LineageHardwareManager.FEATURE_HIGH_TOUCH_POLLING_RATE, v));
                cat.addPreference(mTouchPollingPref);
            }
            if (glove) {
                mTouchSensitivityPref = createSwitch(ctx, "los_touch_sensitivity",
                        R.string.los_touch_sensitivity_title,
                        R.string.los_touch_sensitivity_summary,
                        mHardware.get(LineageHardwareManager.FEATURE_HIGH_TOUCH_SENSITIVITY),
                        v -> mHardware.set(
                                LineageHardwareManager.FEATURE_HIGH_TOUCH_SENSITIVITY, v));
                cat.addPreference(mTouchSensitivityPref);
            }
            if (hover) {
                mTouchHoveringPref = createSwitch(ctx, "los_touch_hovering",
                        R.string.los_touch_hovering_title,
                        R.string.los_touch_hovering_summary,
                        mHardware.get(LineageHardwareManager.FEATURE_TOUCH_HOVERING),
                        v -> mHardware.set(LineageHardwareManager.FEATURE_TOUCH_HOVERING, v));
                cat.addPreference(mTouchHoveringPref);
            }
        }

        private void refreshLiveState() {
            if (mLiveDisplay == null || mHardware == null) return;
            if (mModePref != null) {
                String modeStr = String.valueOf(mLiveDisplay.getMode());
                if (mModePref.findIndexOfValue(modeStr) >= 0) {
                    mModePref.setValue(modeStr);
                }
            }
            if (mDayTempPref != null) {
                refreshTempBar(mDayTempPref, mLiveDisplay.getDayColorTemperature());
            }
            if (mNightTempPref != null) {
                refreshTempBar(mNightTempPref, mLiveDisplay.getNightColorTemperature());
            }
            if (mProfilePref != null) {
                DisplayMode cur = mHardware.getCurrentDisplayMode();
                if (cur != null) {
                    String curId = String.valueOf(cur.id);
                    if (mProfilePref.findIndexOfValue(curId) >= 0) {
                        mProfilePref.setValue(curId);
                    }
                }
            }
            if (mOutdoorPref != null) {
                mOutdoorPref.setChecked(mLiveDisplay.isAutomaticOutdoorModeEnabled());
            }
            if (mAntiFlickerPref != null) {
                mAntiFlickerPref.setChecked(mLiveDisplay.isAntiFlickerEnabled());
            }
            if (mReadingPref != null) {
                mReadingPref.setChecked(
                        mHardware.get(LineageHardwareManager.FEATURE_READING_ENHANCEMENT));
            }
            if (mCabcPref != null) {
                mCabcPref.setChecked(mLiveDisplay.isCABCEnabled());
            }
            if (mColorEnhancePref != null) {
                mColorEnhancePref.setChecked(mLiveDisplay.isColorEnhancementEnabled());
            }
            if (mAutoContrastPref != null) {
                mAutoContrastPref.setChecked(mLiveDisplay.isAutoContrastEnabled());
            }
            if (mTouchPollingPref != null) {
                mTouchPollingPref.setChecked(
                        mHardware.get(LineageHardwareManager.FEATURE_HIGH_TOUCH_POLLING_RATE));
            }
            if (mTouchSensitivityPref != null) {
                mTouchSensitivityPref.setChecked(
                        mHardware.get(LineageHardwareManager.FEATURE_HIGH_TOUCH_SENSITIVITY));
            }
            if (mTouchHoveringPref != null) {
                mTouchHoveringPref.setChecked(
                        mHardware.get(LineageHardwareManager.FEATURE_TOUCH_HOVERING));
            }
            if (mRgbSliders[0] != null) {
                float[] adj = mLiveDisplay.getColorAdjustment();
                if (adj != null && adj.length == 3) {
                    System.arraycopy(adj, 0, mRgbValues, 0, 3);
                    for (int i = 0; i < 3; i++) {
                        if (mRgbSliders[i] != null) {
                            int pct = Math.max(10, Math.min(100, Math.round(mRgbValues[i] * 100f)));
                            mRgbSliders[i].setValue(pct);
                            mRgbSliders[i].setSummary(pct + "%");
                        }
                    }
                }
            }
            refreshPictureAdjustment();
        }

        private void refreshPictureAdjustment() {
            if (mPaSliders[0] == null || mLiveDisplay == null) return;
            HSIC cur = mLiveDisplay.getPictureAdjustment();
            if (cur != null) {
                applyPaValuesToSliders(cur.toFloatArray());
            }
        }

        private void applyPaValuesToSliders(float[] values) {
            System.arraycopy(values, 0, mPaValues, 0, Math.min(values.length, mPaValues.length));
            for (int i = 0; i < 4; i++) {
                if (mPaSliders[i] != null) {
                    Range<Float> r = getPaRange(i);
                    int pct = toPercent(mPaValues[i], r.getLower(), r.getUpper());
                    mPaSliders[i].setValue(pct);
                    mPaSliders[i].setSummary(pct + "%");
                }
            }
        }

        private Range<Float> getPaRange(int index) {
            if (mPaRanges != null && mPaRanges.size() > index && mPaRanges.get(index) != null) {
                return mPaRanges.get(index);
            }
            return Range.create(-180f, 180f);
        }

        private static int toPercent(float value, float lo, float hi) {
            if (hi <= lo) return 50;
            return Math.max(0, Math.min(100, Math.round(((value - lo) / (hi - lo)) * 100f)));
        }

        private static int snapTemp(int rawK, int fallback) {
            int val = rawK > 0 ? rawK : fallback;
            return Math.max(1000, (val / 100) * 100);
        }

        private static void refreshTempBar(SliderPreference sb, int rawK) {
            int curS = Math.max(sb.getMin(), Math.min(sb.getMax(), rawK / 100));
            sb.setValue(curS);
            sb.setSummary((curS * 100) + "K");
        }

        private SliderPreference createTempBar(Context ctx, String key, int titleRes,
                int minK, int maxK, int curK, IntConsumer setter) {
            SliderPreference sb = new SliderPreference(ctx);
            sb.setPersistent(false);
            sb.setKey(key);
            sb.setTitle(titleRes);
            int minS = Math.max(10, minK / 100);
            int maxS = Math.max(minS + 1, maxK / 100);
            int curS = Math.max(minS, Math.min(maxS, curK / 100));
            sb.setMax(maxS);
            sb.setMin(minS);
            sb.setSliderIncrement(1);
            sb.setValue(curS);
            sb.setShowSliderValue(false);
            sb.setSummary((curS * 100) + "K");
            sb.setHapticFeedbackMode(SliderPreference.HAPTIC_FEEDBACK_MODE_ON_ENDS);
            sb.setUpdatesContinuously(true);
            sb.setOnPreferenceChangeListener((p, val) -> {
                int k = ((Integer) val) * 100;
                p.setSummary(k + "K");
                setter.accept(k);
                return true;
            });
            return sb;
        }

        private SwitchPreferenceCompat createSwitch(Context ctx, String key, int titleRes,
                int summaryRes, boolean checked, Consumer<Boolean> setter) {
            SwitchPreferenceCompat sw = new SwitchPreferenceCompat(ctx);
            sw.setPersistent(false);
            sw.setKey(key);
            sw.setTitle(titleRes);
            sw.setSummary(summaryRes);
            sw.setChecked(checked);
            sw.setOnPreferenceChangeListener((p, val) -> {
                setter.accept((Boolean) val);
                return true;
            });
            return sw;
        }
    }
}
