/*
 * Copyright (C) 2026 The AviumUI Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package lineageos.providers;

import android.content.ContentResolver;
import android.net.Uri;
import android.os.UserHandle;
import android.provider.Settings;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Compatibility bridge for {@code lineageos.providers.LineageSettings} delegating
 * all reads and writes to {@link org.avium.loshalshim.providers.LineageSettings}
 * (backed by {@code system_server}'s private XML store without exposing custom keys
 * in {@link Settings.Secure}).
 */
public final class LineageSettings {

    public static final String ACTION_LIVEDISPLAY_SETTINGS =
            org.avium.loshalshim.providers.LineageSettings.ACTION_LIVEDISPLAY_SETTINGS;

    private LineageSettings() {
    }

    /**
     * System-scoped LineageOS settings delegated to
     * {@link org.avium.loshalshim.providers.LineageSettings.System}.
     */
    public static final class System {
        private System() {
        }

        // LiveDisplay keys
        public static final String DISPLAY_TEMPERATURE_DAY =
                org.avium.loshalshim.providers.LineageSettings.System.DISPLAY_TEMPERATURE_DAY;
        public static final String DISPLAY_TEMPERATURE_NIGHT =
                org.avium.loshalshim.providers.LineageSettings.System.DISPLAY_TEMPERATURE_NIGHT;
        public static final String DISPLAY_TEMPERATURE_MODE =
                org.avium.loshalshim.providers.LineageSettings.System.DISPLAY_TEMPERATURE_MODE;
        public static final String DISPLAY_AUTO_OUTDOOR_MODE =
                org.avium.loshalshim.providers.LineageSettings.System.DISPLAY_AUTO_OUTDOOR_MODE;
        public static final String DISPLAY_ANTI_FLICKER =
                org.avium.loshalshim.providers.LineageSettings.System.DISPLAY_ANTI_FLICKER;
        public static final String DISPLAY_READING_MODE =
                org.avium.loshalshim.providers.LineageSettings.System.DISPLAY_READING_MODE;
        public static final String DISPLAY_CABC =
                org.avium.loshalshim.providers.LineageSettings.System.DISPLAY_CABC;
        public static final String DISPLAY_COLOR_ENHANCE =
                org.avium.loshalshim.providers.LineageSettings.System.DISPLAY_COLOR_ENHANCE;
        public static final String DISPLAY_AUTO_CONTRAST =
                org.avium.loshalshim.providers.LineageSettings.System.DISPLAY_AUTO_CONTRAST;
        public static final String DISPLAY_COLOR_ADJUSTMENT =
                org.avium.loshalshim.providers.LineageSettings.System.DISPLAY_COLOR_ADJUSTMENT;
        public static final String DISPLAY_PICTURE_ADJUSTMENT =
                org.avium.loshalshim.providers.LineageSettings.System.DISPLAY_PICTURE_ADJUSTMENT;
        public static final String LIVE_DISPLAY_HINTED =
                org.avium.loshalshim.providers.LineageSettings.System.LIVE_DISPLAY_HINTED;
        public static final String LIVE_DISPLAY_COLOR_MATRIX =
                org.avium.loshalshim.providers.LineageSettings.System.LIVE_DISPLAY_COLOR_MATRIX;

        // Touch / Hardware tunable keys
        public static final String HIGH_TOUCH_POLLING_RATE_ENABLE =
                org.avium.loshalshim.providers.LineageSettings.System
                        .HIGH_TOUCH_POLLING_RATE_ENABLE;
        public static final String HIGH_TOUCH_SENSITIVITY_ENABLE =
                org.avium.loshalshim.providers.LineageSettings.System
                        .HIGH_TOUCH_SENSITIVITY_ENABLE;
        public static final String FEATURE_TOUCH_HOVERING =
                org.avium.loshalshim.providers.LineageSettings.System.FEATURE_TOUCH_HOVERING;
        public static final String FORCE_SHOW_NAVBAR =
                org.avium.loshalshim.providers.LineageSettings.System.FORCE_SHOW_NAVBAR;
        public static final String SWAP_CAPACITIVE_KEYS =
                org.avium.loshalshim.providers.LineageSettings.System.SWAP_CAPACITIVE_KEYS;
        public static final String TOUCHSCREEN_GESTURE_HAPTIC_FEEDBACK =
                org.avium.loshalshim.providers.LineageSettings.System
                        .TOUCHSCREEN_GESTURE_HAPTIC_FEEDBACK;
        public static final String TOUCHSCREEN_GESTURE_PREFIX =
                org.avium.loshalshim.providers.LineageSettings.System.TOUCHSCREEN_GESTURE_PREFIX;
        public static final String TOUCHSCREEN_GESTURE_ACTION_PREFIX =
                org.avium.loshalshim.providers.LineageSettings.System
                        .TOUCHSCREEN_GESTURE_ACTION_PREFIX;

        // Health / Charging Control / Fast Charge / PowerShare keys
        public static final String CHARGING_CONTROL_ENABLED =
                org.avium.loshalshim.providers.LineageSettings.System.CHARGING_CONTROL_ENABLED;
        public static final String CHARGING_CONTROL_MODE =
                org.avium.loshalshim.providers.LineageSettings.System.CHARGING_CONTROL_MODE;
        public static final String CHARGING_CONTROL_START_TIME =
                org.avium.loshalshim.providers.LineageSettings.System.CHARGING_CONTROL_START_TIME;
        public static final String CHARGING_CONTROL_TARGET_TIME =
                org.avium.loshalshim.providers.LineageSettings.System.CHARGING_CONTROL_TARGET_TIME;
        public static final String CHARGING_CONTROL_LIMIT =
                org.avium.loshalshim.providers.LineageSettings.System.CHARGING_CONTROL_LIMIT;
        public static final String FAST_CHARGE_MODE =
                org.avium.loshalshim.providers.LineageSettings.System.FAST_CHARGE_MODE;
        public static final String POWERSHARE_MIN_BATTERY =
                org.avium.loshalshim.providers.LineageSettings.System.POWERSHARE_MIN_BATTERY;

        // Common device-parts keys
        public static final String PROXIMITY_ON_WAKE = "proximity_on_wake";
        public static final String BUTTON_BACKLIGHT_ONLY_WHEN_PRESSED =
                "button_backlight_only_when_pressed";
        public static final String BUTTON_BRIGHTNESS = "button_brightness";
        public static final String KEYBOARD_BRIGHTNESS = "keyboard_brightness";
        public static final String BUTTON_BACKLIGHT_TIMEOUT = "button_backlight_timeout";
        public static final String CLICK_PARTIAL_SCREENSHOT = "click_partial_screenshot";
        public static final String VOLUME_WAKE_SCREEN = "volume_wake_screen";
        public static final String BERRY_BLACK_THEME = "berry_black_theme";

        @NonNull
        public static Uri getUriFor(@NonNull String name) {
            return org.avium.loshalshim.providers.LineageSettings.System.getUriFor(name);
        }

        @Nullable
        public static String getString(@Nullable ContentResolver resolver, @NonNull String name) {
            return org.avium.loshalshim.providers.LineageSettings.System.getString(resolver, name);
        }

        @Nullable
        public static String getStringForUser(@Nullable ContentResolver resolver,
                @NonNull String name, int userHandle) {
            return org.avium.loshalshim.providers.LineageSettings.System.getStringForUser(
                    resolver, name, userHandle);
        }

        public static boolean putString(@Nullable ContentResolver resolver, @NonNull String name,
                @Nullable String value) {
            return org.avium.loshalshim.providers.LineageSettings.System.putString(
                    resolver, name, value);
        }

        public static boolean putStringForUser(@Nullable ContentResolver resolver,
                @NonNull String name, @Nullable String value, int userHandle) {
            return org.avium.loshalshim.providers.LineageSettings.System.putStringForUser(
                    resolver, name, value, userHandle);
        }

        public static int getInt(@Nullable ContentResolver cr, @NonNull String name, int def) {
            return org.avium.loshalshim.providers.LineageSettings.System.getInt(cr, name, def);
        }

        public static int getIntForUser(@Nullable ContentResolver cr, @NonNull String name,
                int def, int userHandle) {
            return org.avium.loshalshim.providers.LineageSettings.System.getIntForUser(
                    cr, name, def, userHandle);
        }

        public static int getInt(@Nullable ContentResolver cr, @NonNull String name)
                throws Settings.SettingNotFoundException {
            return org.avium.loshalshim.providers.LineageSettings.System.getInt(cr, name);
        }

        public static int getIntForUser(@Nullable ContentResolver cr, @NonNull String name,
                int userHandle) throws Settings.SettingNotFoundException {
            String v = getStringForUser(cr, name, userHandle);
            if (v == null) {
                throw new Settings.SettingNotFoundException(name);
            }
            try {
                return Integer.parseInt(v);
            } catch (NumberFormatException e) {
                throw new Settings.SettingNotFoundException(name);
            }
        }

        public static boolean putInt(@Nullable ContentResolver cr, @NonNull String name,
                int value) {
            return org.avium.loshalshim.providers.LineageSettings.System.putInt(cr, name, value);
        }

        public static boolean putIntForUser(@Nullable ContentResolver cr, @NonNull String name,
                int value, int userHandle) {
            return org.avium.loshalshim.providers.LineageSettings.System.putIntForUser(
                    cr, name, value, userHandle);
        }

        public static long getLong(@Nullable ContentResolver cr, @NonNull String name, long def) {
            return getLongForUser(cr, name, def, UserHandle.USER_CURRENT);
        }

        public static long getLongForUser(@Nullable ContentResolver cr, @NonNull String name,
                long def, int userHandle) {
            String v = getStringForUser(cr, name, userHandle);
            if (v == null) {
                return def;
            }
            try {
                return Long.parseLong(v);
            } catch (NumberFormatException e) {
                return def;
            }
        }

        public static long getLong(@Nullable ContentResolver cr, @NonNull String name)
                throws Settings.SettingNotFoundException {
            return getLongForUser(cr, name, UserHandle.USER_CURRENT);
        }

        public static long getLongForUser(@Nullable ContentResolver cr, @NonNull String name,
                int userHandle) throws Settings.SettingNotFoundException {
            String v = getStringForUser(cr, name, userHandle);
            if (v == null) {
                throw new Settings.SettingNotFoundException(name);
            }
            try {
                return Long.parseLong(v);
            } catch (NumberFormatException e) {
                throw new Settings.SettingNotFoundException(name);
            }
        }

        public static boolean putLong(@Nullable ContentResolver cr, @NonNull String name,
                long value) {
            return putLongForUser(cr, name, value, UserHandle.USER_CURRENT);
        }

        public static boolean putLongForUser(@Nullable ContentResolver cr, @NonNull String name,
                long value, int userHandle) {
            return putStringForUser(cr, name, Long.toString(value), userHandle);
        }

        public static float getFloat(@Nullable ContentResolver cr, @NonNull String name,
                float def) {
            return org.avium.loshalshim.providers.LineageSettings.System.getFloat(cr, name, def);
        }

        public static float getFloatForUser(@Nullable ContentResolver cr, @NonNull String name,
                float def, int userHandle) {
            return org.avium.loshalshim.providers.LineageSettings.System.getFloatForUser(
                    cr, name, def, userHandle);
        }

        public static float getFloat(@Nullable ContentResolver cr, @NonNull String name)
                throws Settings.SettingNotFoundException {
            return getFloatForUser(cr, name, UserHandle.USER_CURRENT);
        }

        public static float getFloatForUser(@Nullable ContentResolver cr, @NonNull String name,
                int userHandle) throws Settings.SettingNotFoundException {
            String v = getStringForUser(cr, name, userHandle);
            if (v == null) {
                throw new Settings.SettingNotFoundException(name);
            }
            try {
                return Float.parseFloat(v);
            } catch (NumberFormatException e) {
                throw new Settings.SettingNotFoundException(name);
            }
        }

        public static boolean putFloat(@Nullable ContentResolver cr, @NonNull String name,
                float value) {
            return org.avium.loshalshim.providers.LineageSettings.System.putFloat(cr, name, value);
        }

        public static boolean putFloatForUser(@Nullable ContentResolver cr, @NonNull String name,
                float value, int userHandle) {
            return org.avium.loshalshim.providers.LineageSettings.System.putFloatForUser(
                    cr, name, value, userHandle);
        }
    }

    /**
     * Secure-scoped LineageOS settings stored inside LosHalShim's private XML store
     * under a {@code secure.} namespace prefix.
     */
    public static final class Secure {
        private static final String PREFIX = "secure.";

        private Secure() {
        }

        public static final String ADVANCED_REBOOT = "advanced_reboot";
        public static final String DEV_FORCE_SHOW_NAVBAR = "dev_force_show_navbar";
        public static final String TRUST_INTERFACE_HINTED = "trust_interface_hinted";
        public static final String BERRY_GLOBAL_STYLE = "berry_global_style";

        @NonNull
        public static Uri getUriFor(@NonNull String name) {
            return System.getUriFor(PREFIX + name);
        }

        @Nullable
        public static String getString(@Nullable ContentResolver resolver, @NonNull String name) {
            return System.getString(resolver, PREFIX + name);
        }

        @Nullable
        public static String getStringForUser(@Nullable ContentResolver resolver,
                @NonNull String name, int userHandle) {
            return System.getStringForUser(resolver, PREFIX + name, userHandle);
        }

        public static boolean putString(@Nullable ContentResolver resolver, @NonNull String name,
                @Nullable String value) {
            return System.putString(resolver, PREFIX + name, value);
        }

        public static boolean putStringForUser(@Nullable ContentResolver resolver,
                @NonNull String name, @Nullable String value, int userHandle) {
            return System.putStringForUser(resolver, PREFIX + name, value, userHandle);
        }

        public static int getInt(@Nullable ContentResolver cr, @NonNull String name, int def) {
            return System.getInt(cr, PREFIX + name, def);
        }

        public static int getIntForUser(@Nullable ContentResolver cr, @NonNull String name,
                int def, int userHandle) {
            return System.getIntForUser(cr, PREFIX + name, def, userHandle);
        }

        public static int getInt(@Nullable ContentResolver cr, @NonNull String name)
                throws Settings.SettingNotFoundException {
            return System.getInt(cr, PREFIX + name);
        }

        public static int getIntForUser(@Nullable ContentResolver cr, @NonNull String name,
                int userHandle) throws Settings.SettingNotFoundException {
            return System.getIntForUser(cr, PREFIX + name, userHandle);
        }

        public static boolean putInt(@Nullable ContentResolver cr, @NonNull String name,
                int value) {
            return System.putInt(cr, PREFIX + name, value);
        }

        public static boolean putIntForUser(@Nullable ContentResolver cr, @NonNull String name,
                int value, int userHandle) {
            return System.putIntForUser(cr, PREFIX + name, value, userHandle);
        }

        public static long getLong(@Nullable ContentResolver cr, @NonNull String name, long def) {
            return System.getLong(cr, PREFIX + name, def);
        }

        public static long getLongForUser(@Nullable ContentResolver cr, @NonNull String name,
                long def, int userHandle) {
            return System.getLongForUser(cr, PREFIX + name, def, userHandle);
        }

        public static long getLong(@Nullable ContentResolver cr, @NonNull String name)
                throws Settings.SettingNotFoundException {
            return System.getLong(cr, PREFIX + name);
        }

        public static long getLongForUser(@Nullable ContentResolver cr, @NonNull String name,
                int userHandle) throws Settings.SettingNotFoundException {
            return System.getLongForUser(cr, PREFIX + name, userHandle);
        }

        public static boolean putLong(@Nullable ContentResolver cr, @NonNull String name,
                long value) {
            return System.putLong(cr, PREFIX + name, value);
        }

        public static boolean putLongForUser(@Nullable ContentResolver cr, @NonNull String name,
                long value, int userHandle) {
            return System.putLongForUser(cr, PREFIX + name, value, userHandle);
        }

        public static float getFloat(@Nullable ContentResolver cr, @NonNull String name,
                float def) {
            return System.getFloat(cr, PREFIX + name, def);
        }

        public static float getFloatForUser(@Nullable ContentResolver cr, @NonNull String name,
                float def, int userHandle) {
            return System.getFloatForUser(cr, PREFIX + name, def, userHandle);
        }

        public static float getFloat(@Nullable ContentResolver cr, @NonNull String name)
                throws Settings.SettingNotFoundException {
            return System.getFloat(cr, PREFIX + name);
        }

        public static float getFloatForUser(@Nullable ContentResolver cr, @NonNull String name,
                int userHandle) throws Settings.SettingNotFoundException {
            return System.getFloatForUser(cr, PREFIX + name, userHandle);
        }

        public static boolean putFloat(@Nullable ContentResolver cr, @NonNull String name,
                float value) {
            return System.putFloat(cr, PREFIX + name, value);
        }

        public static boolean putFloatForUser(@Nullable ContentResolver cr, @NonNull String name,
                float value, int userHandle) {
            return System.putFloatForUser(cr, PREFIX + name, value, userHandle);
        }
    }

    /**
     * Global-scoped LineageOS settings stored inside LosHalShim's private XML store
     * under a {@code global.} namespace prefix.
     */
    public static final class Global {
        private static final String PREFIX = "global.";

        private Global() {
        }

        public static final String BERRY_MANAGED_BY_APP = "berry_managed_by_app";
        public static final String DEV_FORCE_SHOW_NAVBAR = "dev_force_show_navbar";
        public static final String POWER_NOTIFICATIONS_ENABLED = "power_notifications_enabled";
        public static final String POWER_NOTIFICATIONS_VIBRATE = "power_notifications_vibrate";
        public static final String POWER_NOTIFICATIONS_RINGTONE = "power_notifications_ringtone";

        @NonNull
        public static Uri getUriFor(@NonNull String name) {
            return System.getUriFor(PREFIX + name);
        }

        @Nullable
        public static String getString(@Nullable ContentResolver resolver, @NonNull String name) {
            return System.getString(resolver, PREFIX + name);
        }

        @Nullable
        public static String getStringForUser(@Nullable ContentResolver resolver,
                @NonNull String name, int userHandle) {
            return System.getStringForUser(resolver, PREFIX + name, userHandle);
        }

        public static boolean putString(@Nullable ContentResolver resolver, @NonNull String name,
                @Nullable String value) {
            return System.putString(resolver, PREFIX + name, value);
        }

        public static boolean putStringForUser(@Nullable ContentResolver resolver,
                @NonNull String name, @Nullable String value, int userHandle) {
            return System.putStringForUser(resolver, PREFIX + name, value, userHandle);
        }

        public static int getInt(@Nullable ContentResolver cr, @NonNull String name, int def) {
            return System.getInt(cr, PREFIX + name, def);
        }

        public static int getIntForUser(@Nullable ContentResolver cr, @NonNull String name,
                int def, int userHandle) {
            return System.getIntForUser(cr, PREFIX + name, def, userHandle);
        }

        public static int getInt(@Nullable ContentResolver cr, @NonNull String name)
                throws Settings.SettingNotFoundException {
            return System.getInt(cr, PREFIX + name);
        }

        public static int getIntForUser(@Nullable ContentResolver cr, @NonNull String name,
                int userHandle) throws Settings.SettingNotFoundException {
            return System.getIntForUser(cr, PREFIX + name, userHandle);
        }

        public static boolean putInt(@Nullable ContentResolver cr, @NonNull String name,
                int value) {
            return System.putInt(cr, PREFIX + name, value);
        }

        public static boolean putIntForUser(@Nullable ContentResolver cr, @NonNull String name,
                int value, int userHandle) {
            return System.putIntForUser(cr, PREFIX + name, value, userHandle);
        }

        public static long getLong(@Nullable ContentResolver cr, @NonNull String name, long def) {
            return System.getLong(cr, PREFIX + name, def);
        }

        public static long getLongForUser(@Nullable ContentResolver cr, @NonNull String name,
                long def, int userHandle) {
            return System.getLongForUser(cr, PREFIX + name, def, userHandle);
        }

        public static long getLong(@Nullable ContentResolver cr, @NonNull String name)
                throws Settings.SettingNotFoundException {
            return System.getLong(cr, PREFIX + name);
        }

        public static long getLongForUser(@Nullable ContentResolver cr, @NonNull String name,
                int userHandle) throws Settings.SettingNotFoundException {
            return System.getLongForUser(cr, PREFIX + name, userHandle);
        }

        public static boolean putLong(@Nullable ContentResolver cr, @NonNull String name,
                long value) {
            return System.putLong(cr, PREFIX + name, value);
        }

        public static boolean putLongForUser(@Nullable ContentResolver cr, @NonNull String name,
                long value, int userHandle) {
            return System.putLongForUser(cr, PREFIX + name, value, userHandle);
        }

        public static float getFloat(@Nullable ContentResolver cr, @NonNull String name,
                float def) {
            return System.getFloat(cr, PREFIX + name, def);
        }

        public static float getFloatForUser(@Nullable ContentResolver cr, @NonNull String name,
                float def, int userHandle) {
            return System.getFloatForUser(cr, PREFIX + name, def, userHandle);
        }

        public static float getFloat(@Nullable ContentResolver cr, @NonNull String name)
                throws Settings.SettingNotFoundException {
            return System.getFloat(cr, PREFIX + name);
        }

        public static float getFloatForUser(@Nullable ContentResolver cr, @NonNull String name,
                int userHandle) throws Settings.SettingNotFoundException {
            return System.getFloatForUser(cr, PREFIX + name, userHandle);
        }

        public static boolean putFloat(@Nullable ContentResolver cr, @NonNull String name,
                float value) {
            return System.putFloat(cr, PREFIX + name, value);
        }

        public static boolean putFloatForUser(@Nullable ContentResolver cr, @NonNull String name,
                float value, int userHandle) {
            return System.putFloatForUser(cr, PREFIX + name, value, userHandle);
        }
    }
}
