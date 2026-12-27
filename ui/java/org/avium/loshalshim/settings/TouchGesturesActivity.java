/*
 * Copyright (C) 2026 The AviumUI Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.loshalshim.settings;

import android.content.Context;
import android.os.Bundle;

import androidx.fragment.app.Fragment;
import androidx.preference.ListPreference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceScreen;
import androidx.preference.SwitchPreferenceCompat;

import com.android.settingslib.widget.SettingsBasePreferenceFragment;

import org.avium.loshalshim.hardware.LineageHardwareManager;
import org.avium.loshalshim.hardware.TouchscreenGesture;
import org.avium.loshalshim.providers.LineageSettings;

public class TouchGesturesActivity extends BaseLosSettingsActivity {
    @Override
    protected int getTitleResId() {
        return R.string.los_touch_gestures_title;
    }

    @Override
    protected Fragment createFragment() {
        return new TouchGesturesFragment();
    }

    public static class TouchGesturesFragment extends SettingsBasePreferenceFragment {
        @Override
        public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
            final Context ctx = requireContext();
            final LineageHardwareManager hw = LineageHardwareManager.getInstance(ctx);
            PreferenceScreen screen = getPreferenceManager().createPreferenceScreen(ctx);
            setPreferenceScreen(screen);

            if (hw.isSupported(LineageHardwareManager.FEATURE_TOUCHSCREEN_GESTURES)) {
                TouchscreenGesture[] gestures = hw.getTouchscreenGestures();
                if (gestures != null && gestures.length > 0) {
                    SwitchPreferenceCompat haptic = new SwitchPreferenceCompat(ctx);
                    haptic.setPersistent(false);
                    haptic.setKey("los_tg_haptic");
                    haptic.setTitle(R.string.los_touch_gestures_haptic_title);
                    haptic.setSummary(R.string.los_touch_gestures_haptic_summary);
                    haptic.setChecked(LineageSettings.System.getInt(ctx.getContentResolver(),
                            LineageSettings.System.TOUCHSCREEN_GESTURE_HAPTIC_FEEDBACK, 1) != 0);
                    haptic.setOnPreferenceChangeListener((p, val) -> {
                        LineageSettings.System.putInt(ctx.getContentResolver(),
                                LineageSettings.System.TOUCHSCREEN_GESTURE_HAPTIC_FEEDBACK,
                                ((Boolean) val) ? 1 : 0);
                        return true;
                    });
                    screen.addPreference(haptic);

                    final CharSequence[] entries = {
                        getString(R.string.los_gesture_action_none),
                        getString(R.string.los_gesture_action_flashlight),
                        getString(R.string.los_gesture_action_camera),
                        getString(R.string.los_gesture_action_browser),
                        getString(R.string.los_gesture_action_dialer),
                        getString(R.string.los_gesture_action_email),
                        getString(R.string.los_gesture_action_messages),
                        getString(R.string.los_gesture_action_play_pause),
                        getString(R.string.los_gesture_action_prev_track),
                        getString(R.string.los_gesture_action_next_track),
                        getString(R.string.los_gesture_action_vol_down),
                        getString(R.string.los_gesture_action_vol_up),
                        getString(R.string.los_gesture_action_ambient),
                        getString(R.string.los_gesture_action_wake),
                    };
                    final CharSequence[] values = {
                        "0", "1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11", "12", "13"
                    };

                    for (final TouchscreenGesture g : gestures) {
                        ListPreference lp = new ListPreference(ctx);
                        lp.setPersistent(false);
                        lp.setKey("los_tg_" + g.id);
                        lp.setTitle(g.name);
                        lp.setEntries(entries);
                        lp.setEntryValues(values);
                        int cur = LineageSettings.System.getInt(ctx.getContentResolver(),
                                LineageSettings.System.TOUCHSCREEN_GESTURE_ACTION_PREFIX + g.id, 0);
                        lp.setValue(String.valueOf(cur));
                        lp.setSummaryProvider(ListPreference.SimpleSummaryProvider.getInstance());
                        lp.setOnPreferenceChangeListener((p, val) -> {
                            int act = Integer.parseInt(val.toString());
                            LineageSettings.System.putInt(ctx.getContentResolver(),
                                    LineageSettings.System.TOUCHSCREEN_GESTURE_ACTION_PREFIX + g.id, act);
                            hw.setTouchscreenGestureEnabled(g, act != 0);
                            return true;
                        });
                        screen.addPreference(lp);
                    }
                }
            }

            boolean keyDisable = hw.isSupported(LineageHardwareManager.FEATURE_KEY_DISABLE);
            boolean keySwap = hw.isSupported(LineageHardwareManager.FEATURE_KEY_SWAP);
            if (keyDisable || keySwap) {
                PreferenceCategory cat = new PreferenceCategory(ctx);
                cat.setTitle(R.string.los_hw_keys_category);
                screen.addPreference(cat);
                if (keyDisable) {
                    SwitchPreferenceCompat sw = new SwitchPreferenceCompat(ctx);
                    sw.setPersistent(false);
                    sw.setKey("los_key_disable");
                    sw.setTitle(R.string.los_key_disabler_title);
                    sw.setSummary(R.string.los_key_disabler_summary);
                    sw.setChecked(hw.get(LineageHardwareManager.FEATURE_KEY_DISABLE));
                    sw.setOnPreferenceChangeListener((p, v) ->
                            hw.set(LineageHardwareManager.FEATURE_KEY_DISABLE, (Boolean) v));
                    cat.addPreference(sw);
                }
                if (keySwap) {
                    SwitchPreferenceCompat sw = new SwitchPreferenceCompat(ctx);
                    sw.setPersistent(false);
                    sw.setKey("los_key_swap");
                    sw.setTitle(R.string.los_key_swapper_title);
                    sw.setSummary(R.string.los_key_swapper_summary);
                    sw.setChecked(hw.get(LineageHardwareManager.FEATURE_KEY_SWAP));
                    sw.setOnPreferenceChangeListener((p, v) ->
                            hw.set(LineageHardwareManager.FEATURE_KEY_SWAP, (Boolean) v));
                    cat.addPreference(sw);
                }
            }
        }
    }
}
