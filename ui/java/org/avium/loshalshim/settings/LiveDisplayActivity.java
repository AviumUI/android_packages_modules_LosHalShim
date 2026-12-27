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
import androidx.preference.PreferenceScreen;
import androidx.preference.SwitchPreferenceCompat;

import com.android.settingslib.widget.SettingsBasePreferenceFragment;
import com.android.settingslib.widget.SliderPreference;

import org.avium.loshalshim.hardware.DisplayMode;
import org.avium.loshalshim.hardware.HSIC;
import org.avium.loshalshim.hardware.LineageHardwareManager;
import org.avium.loshalshim.hardware.LiveDisplayConfig;
import org.avium.loshalshim.hardware.LiveDisplayManager;

import java.util.ArrayList;
import java.util.List;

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
        @Override
        public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
            final Context ctx = requireContext();
            PreferenceScreen screen = getPreferenceManager().createPreferenceScreen(ctx);
            setPreferenceScreen(screen);

            final LiveDisplayManager ld = LiveDisplayManager.getInstance(ctx);
            final LineageHardwareManager hw = LineageHardwareManager.getInstance(ctx);
            final LiveDisplayConfig config = ld.getConfig();

            if (config != null && config.isAvailable()) {
                buildLiveDisplayPrefs(ctx, screen, ld, hw, config);
            }
            if (hw.isSupported(LineageHardwareManager.FEATURE_READING_ENHANCEMENT)) {
                screen.addPreference(createSwitch(ctx, "los_ld_reading",
                        R.string.los_livedisplay_reading_mode_title,
                        R.string.los_livedisplay_reading_mode_summary,
                        hw.get(LineageHardwareManager.FEATURE_READING_ENHANCEMENT),
                        v -> hw.set(LineageHardwareManager.FEATURE_READING_ENHANCEMENT, v)));
            }
            buildTouchPrefs(ctx, screen, hw);
        }

        private void buildLiveDisplayPrefs(Context ctx, PreferenceScreen screen,
                LiveDisplayManager ld, LineageHardwareManager hw, LiveDisplayConfig config) {
            List<CharSequence> modeEntries = new ArrayList<>();
            List<CharSequence> modeValues = new ArrayList<>();
            modeEntries.add(getString(R.string.los_livedisplay_mode_off));
            modeValues.add(String.valueOf(LiveDisplayManager.MODE_OFF));
            if (config.hasFeature(LiveDisplayManager.MODE_AUTO)) {
                modeEntries.add(getString(R.string.los_livedisplay_mode_auto));
                modeValues.add(String.valueOf(LiveDisplayManager.MODE_AUTO));
            }
            if (config.hasFeature(LiveDisplayManager.MODE_DAY)) {
                modeEntries.add(getString(R.string.los_livedisplay_mode_day));
                modeValues.add(String.valueOf(LiveDisplayManager.MODE_DAY));
            }
            if (config.hasFeature(LiveDisplayManager.MODE_NIGHT)) {
                modeEntries.add(getString(R.string.los_livedisplay_mode_night));
                modeValues.add(String.valueOf(LiveDisplayManager.MODE_NIGHT));
            }
            if (config.hasFeature(LiveDisplayManager.MODE_OUTDOOR)) {
                modeEntries.add(getString(R.string.los_livedisplay_mode_outdoor));
                modeValues.add(String.valueOf(LiveDisplayManager.MODE_OUTDOOR));
            }
            if (modeValues.size() > 1) {
                ListPreference modePref = new ListPreference(ctx);
                modePref.setPersistent(false);
                modePref.setKey("los_ld_mode");
                modePref.setTitle(R.string.los_livedisplay_mode_title);
                modePref.setEntries(modeEntries.toArray(new CharSequence[0]));
                modePref.setEntryValues(modeValues.toArray(new CharSequence[0]));
                modePref.setValue(String.valueOf(ld.getMode()));
                modePref.setSummaryProvider(ListPreference.SimpleSummaryProvider.getInstance());
                modePref.setOnPreferenceChangeListener((p, val) -> {
                    ld.setMode(Integer.parseInt(val.toString()));
                    return true;
                });
                screen.addPreference(modePref);
            }

            if (config.hasFeature(LiveDisplayManager.MODE_DAY)
                    || config.hasFeature(LiveDisplayManager.MODE_NIGHT)) {
                Range<Integer> range = config.getColorTemperatureRange();
                int minK = range != null ? range.getLower() : 1000;
                int maxK = range != null ? range.getUpper() : 10000;
                screen.addPreference(createTempBar(ctx, "los_ld_day",
                        R.string.los_livedisplay_day_temp_title, minK, maxK,
                        ld.getDayColorTemperature(), ld::setDayColorTemperature));
                screen.addPreference(createTempBar(ctx, "los_ld_night",
                        R.string.los_livedisplay_night_temp_title, minK, maxK,
                        ld.getNightColorTemperature(), ld::setNightColorTemperature));
            }

            if (config.hasFeature(LiveDisplayManager.FEATURE_DISPLAY_MODES)) {
                DisplayMode[] modes = hw.getDisplayModes();
                if (modes != null && modes.length > 0) {
                    ListPreference profilePref = new ListPreference(ctx);
                    profilePref.setPersistent(false);
                    profilePref.setKey("los_ld_profile");
                    profilePref.setTitle(R.string.los_livedisplay_color_profile_title);
                    CharSequence[] names = new CharSequence[modes.length];
                    CharSequence[] ids = new CharSequence[modes.length];
                    for (int i = 0; i < modes.length; i++) {
                        names[i] = modes[i].name;
                        ids[i] = String.valueOf(modes[i].id);
                    }
                    profilePref.setEntries(names);
                    profilePref.setEntryValues(ids);
                    DisplayMode cur = hw.getCurrentDisplayMode();
                    if (cur != null) profilePref.setValue(String.valueOf(cur.id));
                    profilePref.setSummaryProvider(ListPreference.SimpleSummaryProvider.getInstance());
                    profilePref.setOnPreferenceChangeListener((p, val) -> {
                        int tid = Integer.parseInt(val.toString());
                        for (DisplayMode dm : modes) {
                            if (dm.id == tid) {
                                hw.setDisplayMode(dm, true);
                                break;
                            }
                        }
                        return true;
                    });
                    screen.addPreference(profilePref);
                }
            }

            if (config.hasFeature(LiveDisplayManager.MODE_OUTDOOR)) {
                screen.addPreference(createSwitch(ctx, "los_ld_outdoor",
                        R.string.los_livedisplay_auto_outdoor_title,
                        R.string.los_livedisplay_auto_outdoor_summary,
                        ld.isAutomaticOutdoorModeEnabled(), ld::setAutomaticOutdoorModeEnabled));
            }
            if (config.hasFeature(LiveDisplayManager.FEATURE_ANTI_FLICKER)) {
                screen.addPreference(createSwitch(ctx, "los_ld_antiflicker",
                        R.string.los_livedisplay_anti_flicker_title,
                        R.string.los_livedisplay_anti_flicker_summary,
                        ld.isAntiFlickerEnabled(), ld::setAntiFlickerEnabled));
            }
            if (config.hasFeature(LiveDisplayManager.FEATURE_CABC)) {
                screen.addPreference(createSwitch(ctx, "los_ld_cabc",
                        R.string.los_livedisplay_cabc_title,
                        R.string.los_livedisplay_cabc_summary,
                        ld.isCABCEnabled(), ld::setCABCEnabled));
            }
            if (config.hasFeature(LiveDisplayManager.FEATURE_COLOR_ENHANCEMENT)) {
                screen.addPreference(createSwitch(ctx, "los_ld_enhance",
                        R.string.los_livedisplay_color_enhance_title,
                        R.string.los_livedisplay_color_enhance_summary,
                        ld.isColorEnhancementEnabled(), ld::setColorEnhancementEnabled));
            }
            if (config.hasFeature(LiveDisplayManager.FEATURE_AUTO_CONTRAST)) {
                screen.addPreference(createSwitch(ctx, "los_ld_contrast",
                        R.string.los_livedisplay_auto_contrast_title,
                        R.string.los_livedisplay_auto_contrast_summary,
                        ld.isAutoContrastEnabled(), ld::setAutoContrastEnabled));
            }

            if (config.hasFeature(LiveDisplayManager.FEATURE_COLOR_ADJUSTMENT)) {
                PreferenceCategory rgbCat = new PreferenceCategory(ctx);
                rgbCat.setTitle(R.string.los_livedisplay_color_calib_category);
                screen.addPreference(rgbCat);
                float[] adj = ld.getColorAdjustment();
                final float[] rgb = (adj != null && adj.length == 3) ? adj : new float[]{1f, 1f, 1f};
                int[] titles = {R.string.los_livedisplay_color_red, R.string.los_livedisplay_color_green, R.string.los_livedisplay_color_blue};
                final SliderPreference[] bars = new SliderPreference[3];
                for (int i = 0; i < 3; i++) {
                    final int ch = i;
                    SliderPreference sb = new SliderPreference(ctx);
                    sb.setPersistent(false);
                    sb.setKey("los_ld_rgb_" + i);
                    sb.setTitle(titles[i]);
                    sb.setMax(100);
                    sb.setMin(10);
                    sb.setSliderIncrement(1);
                    int curVal = Math.max(10, Math.min(100, Math.round(rgb[i] * 100f)));
                    sb.setValue(curVal);
                    sb.setShowSliderValue(false);
                    sb.setSummary(curVal + "%");
                    sb.setHapticFeedbackMode(SliderPreference.HAPTIC_FEEDBACK_MODE_ON_ENDS);
                    sb.setUpdatesContinuously(true);
                    sb.setOnPreferenceChangeListener((p, val) -> {
                        int v = (Integer) val;
                        rgb[ch] = v / 100f;
                        p.setSummary(v + "%");
                        ld.setColorAdjustment(rgb);
                        return true;
                    });
                    bars[i] = sb;
                    rgbCat.addPreference(sb);
                }
                Preference resetRgb = new Preference(ctx);
                resetRgb.setTitle(R.string.los_livedisplay_reset_title);
                resetRgb.setOnPreferenceClickListener(p -> {
                    rgb[0] = rgb[1] = rgb[2] = 1f;
                    ld.setColorAdjustment(rgb);
                    for (SliderPreference b : bars) {
                        b.setValue(100);
                        b.setSummary("100%");
                    }
                    return true;
                });
                rgbCat.addPreference(resetRgb);
            }

            if (config.hasFeature(LiveDisplayManager.FEATURE_PICTURE_ADJUSTMENT)) {
                PreferenceCategory paCat = new PreferenceCategory(ctx);
                paCat.setTitle(R.string.los_livedisplay_picture_adj_category);
                screen.addPreference(paCat);
                HSIC cur = ld.getPictureAdjustment();
                final HSIC def = ld.getDefaultPictureAdjustment();
                final float[] vals = cur != null ? cur.toFloatArray()
                        : (def != null ? def.toFloatArray() : new float[]{0f, 0f, 0f, 0f, 0f});
                final List<Range<Float>> ranges = config.getPictureAdjustmentRanges();
                int[] labels = {R.string.los_livedisplay_adj_hue, R.string.los_livedisplay_adj_saturation,
                        R.string.los_livedisplay_adj_intensity, R.string.los_livedisplay_adj_contrast};
                final SliderPreference[] paBars = new SliderPreference[4];
                for (int i = 0; i < 4; i++) {
                    final int idx = i;
                    Range<Float> r = (ranges != null && ranges.size() > i) ? ranges.get(i) : null;
                    final float lo = r != null ? r.getLower() : -180f;
                    final float hi = r != null ? r.getUpper() : 180f;
                    SliderPreference sb = new SliderPreference(ctx);
                    sb.setPersistent(false);
                    sb.setKey("los_ld_pa_" + i);
                    sb.setTitle(labels[i]);
                    sb.setMax(100);
                    sb.setMin(0);
                    sb.setSliderIncrement(1);
                    int pct = hi > lo ? Math.round(((vals[i] - lo) / (hi - lo)) * 100f) : 50;
                    int clampedPct = Math.max(0, Math.min(100, pct));
                    sb.setValue(clampedPct);
                    sb.setShowSliderValue(false);
                    sb.setSummary(clampedPct + "%");
                    sb.setHapticFeedbackMode(SliderPreference.HAPTIC_FEEDBACK_MODE_ON_ENDS);
                    sb.setUpdatesContinuously(true);
                    sb.setOnPreferenceChangeListener((p, v) -> {
                        int iv = (Integer) v;
                        vals[idx] = lo + (iv / 100f) * (hi - lo);
                        p.setSummary(iv + "%");
                        ld.setPictureAdjustment(new HSIC(vals[0], vals[1], vals[2], vals[3], vals[4]));
                        return true;
                    });
                    paBars[i] = sb;
                    paCat.addPreference(sb);
                }
                Preference resetPa = new Preference(ctx);
                resetPa.setTitle(R.string.los_livedisplay_reset_title);
                resetPa.setOnPreferenceClickListener(p -> {
                    if (def != null) {
                        float[] d = def.toFloatArray();
                        System.arraycopy(d, 0, vals, 0, Math.min(d.length, vals.length));
                        ld.setPictureAdjustment(def);
                        for (int i = 0; i < 4; i++) {
                            Range<Float> r = (ranges != null && ranges.size() > i) ? ranges.get(i) : null;
                            float lo = r != null ? r.getLower() : -180f;
                            float hi = r != null ? r.getUpper() : 180f;
                            int pct = hi > lo ? Math.round(((vals[i] - lo) / (hi - lo)) * 100f) : 50;
                            int clampedPct = Math.max(0, Math.min(100, pct));
                            paBars[i].setValue(clampedPct);
                            paBars[i].setSummary(clampedPct + "%");
                        }
                    }
                    return true;
                });
                paCat.addPreference(resetPa);
            }
        }

        private void buildTouchPrefs(Context ctx, PreferenceScreen screen, LineageHardwareManager hw) {
            boolean polling = hw.isSupported(LineageHardwareManager.FEATURE_HIGH_TOUCH_POLLING_RATE);
            boolean glove = hw.isSupported(LineageHardwareManager.FEATURE_HIGH_TOUCH_SENSITIVITY);
            boolean hover = hw.isSupported(LineageHardwareManager.FEATURE_TOUCH_HOVERING);
            if (!polling && !glove && !hover) return;

            PreferenceCategory cat = new PreferenceCategory(ctx);
            cat.setTitle(R.string.los_touch_category);
            screen.addPreference(cat);

            if (polling) {
                cat.addPreference(createSwitch(ctx, "los_touch_polling",
                        R.string.los_touch_polling_title, R.string.los_touch_polling_summary,
                        hw.get(LineageHardwareManager.FEATURE_HIGH_TOUCH_POLLING_RATE),
                        v -> hw.set(LineageHardwareManager.FEATURE_HIGH_TOUCH_POLLING_RATE, v)));
            }
            if (glove) {
                cat.addPreference(createSwitch(ctx, "los_touch_sensitivity",
                        R.string.los_touch_sensitivity_title, R.string.los_touch_sensitivity_summary,
                        hw.get(LineageHardwareManager.FEATURE_HIGH_TOUCH_SENSITIVITY),
                        v -> hw.set(LineageHardwareManager.FEATURE_HIGH_TOUCH_SENSITIVITY, v)));
            }
            if (hover) {
                cat.addPreference(createSwitch(ctx, "los_touch_hovering",
                        R.string.los_touch_hovering_title, R.string.los_touch_hovering_summary,
                        hw.get(LineageHardwareManager.FEATURE_TOUCH_HOVERING),
                        v -> hw.set(LineageHardwareManager.FEATURE_TOUCH_HOVERING, v)));
            }
        }

        private SliderPreference createTempBar(Context ctx, String key, int titleRes,
                int minK, int maxK, int curK, java.util.function.IntConsumer setter) {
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
                int summaryRes, boolean checked, java.util.function.Consumer<Boolean> setter) {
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
