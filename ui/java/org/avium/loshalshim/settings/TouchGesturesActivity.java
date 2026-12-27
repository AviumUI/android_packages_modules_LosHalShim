/*
 * Copyright (C) 2026 The AviumUI Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.loshalshim.settings;

import android.content.Context;
import android.os.Bundle;
import android.text.TextUtils;

import androidx.fragment.app.Fragment;
import androidx.preference.ListPreference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceScreen;
import androidx.preference.SwitchPreferenceCompat;

import com.android.settingslib.widget.FooterPreference;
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
        private LineageHardwareManager mHardware;
        private SwitchPreferenceCompat mHapticPref;
        private SwitchPreferenceCompat mKeyDisablePref;
        private SwitchPreferenceCompat mKeySwapPref;

        @Override
        public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
            final Context ctx = requireContext();
            mHardware = LineageHardwareManager.getInstance(ctx);
            PreferenceScreen screen = getPreferenceManager().createPreferenceScreen(ctx);
            setPreferenceScreen(screen);

            if (mHardware.isSupported(LineageHardwareManager.FEATURE_TOUCHSCREEN_GESTURES)) {
                TouchscreenGesture[] gestures = mHardware.getTouchscreenGestures();
                if (gestures != null && gestures.length > 0) {
                    mHapticPref = new SwitchPreferenceCompat(ctx);
                    mHapticPref.setPersistent(false);
                    mHapticPref.setKey("los_tg_haptic");
                    mHapticPref.setTitle(R.string.los_touch_gestures_haptic_title);
                    mHapticPref.setSummary(R.string.los_touch_gestures_haptic_summary);
                    mHapticPref.setChecked(LineageSettings.System.getInt(ctx.getContentResolver(),
                            LineageSettings.System.TOUCHSCREEN_GESTURE_HAPTIC_FEEDBACK, 1) != 0);
                    mHapticPref.setOnPreferenceChangeListener((p, val) -> {
                        LineageSettings.System.putInt(ctx.getContentResolver(),
                                LineageSettings.System.TOUCHSCREEN_GESTURE_HAPTIC_FEEDBACK,
                                ((Boolean) val) ? 1 : 0);
                        return true;
                    });
                    screen.addPreference(mHapticPref);

                    PreferenceCategory gesturesCat = new PreferenceCategory(ctx);
                    gesturesCat.setTitle(R.string.los_touch_gestures_category);
                    screen.addPreference(gesturesCat);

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
                        lp.setTitle(!TextUtils.isEmpty(g.name)
                                ? g.name
                                : getString(R.string.los_touch_gesture_fallback, g.id));
                        lp.setEntries(entries);
                        lp.setEntryValues(values);
                        int cur = LineageSettings.System.getInt(ctx.getContentResolver(),
                                LineageSettings.System.TOUCHSCREEN_GESTURE_ACTION_PREFIX + g.id, 0);
                        String curStr = String.valueOf(cur);
                        lp.setValue(lp.findIndexOfValue(curStr) >= 0 ? curStr : "0");
                        lp.setSummaryProvider(ListPreference.SimpleSummaryProvider.getInstance());
                        lp.setOnPreferenceChangeListener((p, val) -> {
                            int act = Integer.parseInt(val.toString());
                            LineageSettings.System.putInt(ctx.getContentResolver(),
                                    LineageSettings.System.TOUCHSCREEN_GESTURE_ACTION_PREFIX + g.id,
                                    act);
                            mHardware.setTouchscreenGestureEnabled(g, act != 0);
                            return true;
                        });
                        gesturesCat.addPreference(lp);
                    }
                }
            }

            boolean keyDisable = mHardware.isSupported(LineageHardwareManager.FEATURE_KEY_DISABLE);
            boolean keySwap = mHardware.isSupported(LineageHardwareManager.FEATURE_KEY_SWAP);
            if (keyDisable || keySwap) {
                PreferenceCategory cat = new PreferenceCategory(ctx);
                cat.setTitle(R.string.los_hw_keys_category);
                screen.addPreference(cat);

                boolean keysDisabled = keyDisable
                        && mHardware.get(LineageHardwareManager.FEATURE_KEY_DISABLE);

                if (keyDisable) {
                    mKeyDisablePref = new SwitchPreferenceCompat(ctx);
                    mKeyDisablePref.setPersistent(false);
                    mKeyDisablePref.setKey("los_key_disable");
                    mKeyDisablePref.setTitle(R.string.los_key_disabler_title);
                    mKeyDisablePref.setSummary(R.string.los_key_disabler_summary);
                    mKeyDisablePref.setChecked(keysDisabled);
                    mKeyDisablePref.setOnPreferenceChangeListener((p, v) -> {
                        boolean disabled = (Boolean) v;
                        boolean ok = mHardware.set(
                                LineageHardwareManager.FEATURE_KEY_DISABLE, disabled);
                        if (ok && mKeySwapPref != null) {
                            mKeySwapPref.setEnabled(!disabled);
                        }
                        return ok;
                    });
                    cat.addPreference(mKeyDisablePref);
                }
                if (keySwap) {
                    mKeySwapPref = new SwitchPreferenceCompat(ctx);
                    mKeySwapPref.setPersistent(false);
                    mKeySwapPref.setKey("los_key_swap");
                    mKeySwapPref.setTitle(R.string.los_key_swapper_title);
                    mKeySwapPref.setSummary(R.string.los_key_swapper_summary);
                    mKeySwapPref.setChecked(mHardware.get(LineageHardwareManager.FEATURE_KEY_SWAP));
                    mKeySwapPref.setEnabled(!keysDisabled);
                    mKeySwapPref.setOnPreferenceChangeListener((p, v) ->
                            mHardware.set(LineageHardwareManager.FEATURE_KEY_SWAP, (Boolean) v));
                    cat.addPreference(mKeySwapPref);
                }
            }

            FooterPreference footer = new FooterPreference.Builder(ctx)
                    .setKey("los_tg_footer")
                    .setTitle(R.string.los_touch_gestures_footer)
                    .build();
            screen.addPreference(footer);
        }

        @Override
        public void onResume() {
            super.onResume();
            if (mHardware == null) return;
            if (mHapticPref != null) {
                mHapticPref.setChecked(LineageSettings.System.getInt(
                        requireContext().getContentResolver(),
                        LineageSettings.System.TOUCHSCREEN_GESTURE_HAPTIC_FEEDBACK, 1) != 0);
            }
            boolean keysDisabled = false;
            if (mKeyDisablePref != null) {
                keysDisabled = mHardware.get(LineageHardwareManager.FEATURE_KEY_DISABLE);
                mKeyDisablePref.setChecked(keysDisabled);
            }
            if (mKeySwapPref != null) {
                mKeySwapPref.setChecked(mHardware.get(LineageHardwareManager.FEATURE_KEY_SWAP));
                mKeySwapPref.setEnabled(!keysDisabled);
            }
        }
    }
}
