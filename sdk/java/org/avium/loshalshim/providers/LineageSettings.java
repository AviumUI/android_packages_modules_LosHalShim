/*
 * Copyright (C) 2026 The AviumUI Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.loshalshim.providers;

import android.content.ContentResolver;
import android.net.Uri;
import android.os.RemoteException;
import android.os.UserHandle;
import android.provider.Settings;
import android.util.Log;

import org.avium.loshalshim.hardware.ILineageHardwareService;
import org.avium.loshalshim.hardware.LineageHardwareManager;

/**
 * Private HAL settings accessor backed by {@code system_server}'s private XML store
 * via the SELinux-restricted {@code loshalshim_hardware} binder service. Never writes
 * custom keys to {@link android.provider.Settings.Secure} so user apps cannot probe them.
 */
public final class LineageSettings {
    private static final String TAG = "LosHalShimSettings";

    public static final String ACTION_LIVEDISPLAY_SETTINGS =
            "com.android.settings.LIVEDISPLAY_SETTINGS";

    private LineageSettings() {
    }

    public static final class System {
        private System() {
        }

        // LiveDisplay keys
        public static final String DISPLAY_TEMPERATURE_DAY = "display_temperature_day";
        public static final String DISPLAY_TEMPERATURE_NIGHT = "display_temperature_night";
        public static final String DISPLAY_TEMPERATURE_MODE = "display_temperature_mode";
        public static final String DISPLAY_AUTO_OUTDOOR_MODE = "display_auto_outdoor_mode";
        public static final String DISPLAY_ANTI_FLICKER = "display_anti_flicker";
        public static final String DISPLAY_READING_MODE = "display_reading_mode";
        public static final String DISPLAY_CABC = "display_low_power";
        public static final String DISPLAY_COLOR_ENHANCE = "display_color_enhance";
        public static final String DISPLAY_AUTO_CONTRAST = "display_auto_contrast";
        public static final String DISPLAY_COLOR_ADJUSTMENT = "display_color_adjustment";
        public static final String DISPLAY_PICTURE_ADJUSTMENT = "display_picture_adjustment";
        public static final String LIVE_DISPLAY_HINTED = "live_display_hinted";

        public static final String LIVE_DISPLAY_COLOR_MATRIX = "live_display_color_matrix";

        // Touch / Hardware tunable keys
        public static final String HIGH_TOUCH_POLLING_RATE_ENABLE = "high_touch_polling_rate_enable";
        public static final String HIGH_TOUCH_SENSITIVITY_ENABLE = "high_touch_sensitivity_enable";
        public static final String FEATURE_TOUCH_HOVERING = "feature_touch_hovering";
        public static final String FORCE_SHOW_NAVBAR = "force_show_navbar";
        public static final String SWAP_CAPACITIVE_KEYS = "swap_capacitive_keys";
        public static final String TOUCHSCREEN_GESTURE_HAPTIC_FEEDBACK =
                "touchscreen_gesture_haptic_feedback";
        public static final String TOUCHSCREEN_GESTURE_PREFIX = "touchscreen_gesture_";
        public static final String TOUCHSCREEN_GESTURE_ACTION_PREFIX =
                "touchscreen_gesture_action_";

        // Health / Charging Control / Fast Charge / PowerShare keys
        public static final String CHARGING_CONTROL_ENABLED = "charging_control_enabled";
        public static final String CHARGING_CONTROL_MODE = "charging_control_mode";
        public static final String CHARGING_CONTROL_START_TIME = "charging_control_start_time";
        public static final String CHARGING_CONTROL_TARGET_TIME = "charging_control_target_time";
        public static final String CHARGING_CONTROL_LIMIT = "charging_control_charging_limit";
        public static final String FAST_CHARGE_MODE = "fast_charge_mode";
        public static final String POWERSHARE_MIN_BATTERY = "powershare_min_battery";

        public static Uri getUriFor(String name) {
            return Uri.parse("loshalshim://settings/" + name);
        }

        public static String getString(ContentResolver resolver, String name) {
            return getStringForUser(resolver, name, UserHandle.USER_CURRENT);
        }

        public static String getStringForUser(ContentResolver resolver, String name,
                int userHandle) {
            ILineageHardwareService svc = LineageHardwareManager.getService();
            if (svc == null) return null;
            try {
                return svc.getSetting(name, userHandle);
            } catch (RemoteException | RuntimeException e) {
                Log.w(TAG, "getSetting failed for " + name, e);
                return null;
            }
        }

        public static boolean putString(ContentResolver resolver, String name, String value) {
            return putStringForUser(resolver, name, value, UserHandle.USER_CURRENT);
        }

        public static boolean putStringForUser(ContentResolver resolver, String name,
                String value, int userHandle) {
            ILineageHardwareService svc = LineageHardwareManager.getService();
            if (svc == null) return false;
            try {
                return svc.putSetting(name, value, userHandle);
            } catch (RemoteException | RuntimeException e) {
                Log.w(TAG, "putSetting failed for " + name, e);
                return false;
            }
        }

        public static int getInt(ContentResolver cr, String name, int def) {
            return getIntForUser(cr, name, def, UserHandle.USER_CURRENT);
        }

        public static int getIntForUser(ContentResolver cr, String name, int def, int userHandle) {
            String v = getStringForUser(cr, name, userHandle);
            if (v == null) return def;
            try {
                return Integer.parseInt(v);
            } catch (NumberFormatException e) {
                return def;
            }
        }

        public static int getInt(ContentResolver cr, String name)
                throws Settings.SettingNotFoundException {
            String v = getString(cr, name);
            if (v == null) {
                throw new Settings.SettingNotFoundException(name);
            }
            try {
                return Integer.parseInt(v);
            } catch (NumberFormatException e) {
                throw new Settings.SettingNotFoundException(name);
            }
        }

        public static boolean putInt(ContentResolver cr, String name, int value) {
            return putIntForUser(cr, name, value, UserHandle.USER_CURRENT);
        }

        public static boolean putIntForUser(ContentResolver cr, String name, int value,
                int userHandle) {
            return putStringForUser(cr, name, Integer.toString(value), userHandle);
        }

        public static float getFloat(ContentResolver cr, String name, float def) {
            return getFloatForUser(cr, name, def, UserHandle.USER_CURRENT);
        }

        public static float getFloatForUser(ContentResolver cr, String name, float def,
                int userHandle) {
            String v = getStringForUser(cr, name, userHandle);
            if (v == null) return def;
            try {
                return Float.parseFloat(v);
            } catch (NumberFormatException e) {
                return def;
            }
        }

        public static boolean putFloat(ContentResolver cr, String name, float value) {
            return putFloatForUser(cr, name, value, UserHandle.USER_CURRENT);
        }

        public static boolean putFloatForUser(ContentResolver cr, String name, float value,
                int userHandle) {
            return putStringForUser(cr, name, Float.toString(value), userHandle);
        }
    }
}
