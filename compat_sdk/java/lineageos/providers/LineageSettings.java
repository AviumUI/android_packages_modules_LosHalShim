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

    public static final String AUTHORITY = "lineagesettings";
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

        // Hardware keys & wake overrides
        public static final String KEY_HOME_ACTION = "key_home_action";
        public static final String KEY_HOME_LONG_PRESS_ACTION = "key_home_long_press_action";
        public static final String KEY_HOME_DOUBLE_TAP_ACTION = "key_home_double_tap_action";
        public static final String KEY_MENU_ACTION = "key_menu_action";
        public static final String KEY_MENU_LONG_PRESS_ACTION = "key_menu_long_press_action";
        public static final String KEY_ASSIST_ACTION = "key_assist_action";
        public static final String KEY_ASSIST_LONG_PRESS_ACTION = "key_assist_long_press_action";
        public static final String KEY_APP_SWITCH_ACTION = "key_app_switch_action";
        public static final String KEY_APP_SWITCH_LONG_PRESS_ACTION =
                "key_app_switch_long_press_action";
        public static final String KEY_BACK_LONG_PRESS_ACTION = "key_back_long_press_action";
        public static final String KEY_EDGE_LONG_SWIPE_ACTION = "key_edge_long_swipe_action";
        public static final String HOME_WAKE_SCREEN = "home_wake_screen";
        public static final String BACK_WAKE_SCREEN = "back_wake_screen";
        public static final String MENU_WAKE_SCREEN = "menu_wake_screen";
        public static final String ASSIST_WAKE_SCREEN = "assist_wake_screen";
        public static final String APP_SWITCH_WAKE_SCREEN = "app_switch_wake_screen";
        public static final String CAMERA_WAKE_SCREEN = "camera_wake_screen";
        public static final String VOLUME_WAKE_SCREEN = "volume_wake_screen";
        public static final String CAMERA_SLEEP_ON_RELEASE = "camera_sleep_on_release";
        public static final String CAMERA_LAUNCH = "camera_launch";
        public static final String SWAP_VOLUME_KEYS_ON_ROTATION = "swap_volume_keys_on_rotation";
        public static final String VOLUME_ANSWER_CALL = "volume_answer_call";
        public static final String VOLBTN_MUSIC_CONTROLS = "volbtn_music_controls";
        public static final String TORCH_LONG_PRESS_POWER_GESTURE =
                "torch_long_press_power_gesture";
        public static final String TORCH_LONG_PRESS_POWER_TIMEOUT =
                "torch_long_press_power_timeout";
        public static final String HOME_ANSWER_CALL = "home_answer_call";
        public static final String POWER_END_CALL = "power_end_call";
        public static final String BACK_KILL_APP = "back_kill_app";
        public static final String CLICK_PARTIAL_SCREENSHOT = "click_partial_screenshot";
        public static final String NAVIGATION_BAR_MENU_ARROW_KEYS =
                "navigation_bar_menu_arrow_keys";
        public static final String NAVBAR_LEFT_IN_LANDSCAPE = "navigation_bar_left";
        public static final String ENABLE_TASKBAR = "enable_taskbar";

        // Button & keyboard backlights
        public static final String BUTTON_BACKLIGHT_ONLY_WHEN_PRESSED =
                "button_backlight_only_when_pressed";
        public static final String BUTTON_BRIGHTNESS = "button_brightness";
        public static final String KEYBOARD_BRIGHTNESS = "keyboard_brightness";
        public static final String BUTTON_BACKLIGHT_TIMEOUT = "button_backlight_timeout";

        // Battery & notification LEDs
        public static final String BATTERY_LIGHT_ENABLED = "battery_light_enabled";
        public static final String BATTERY_LIGHT_FULL_CHARGE_DISABLED =
                "battery_light_full_charge_disabled";
        public static final String BATTERY_LIGHT_PULSE = "battery_light_pulse";
        public static final String BATTERY_LIGHT_LOW_COLOR = "battery_light_low_color";
        public static final String BATTERY_LIGHT_MEDIUM_COLOR = "battery_light_medium_color";
        public static final String BATTERY_LIGHT_FULL_COLOR = "battery_light_full_color";
        public static final String BATTERY_LIGHT_REALLY_FULL_COLOR =
                "battery_light_really_full_color";
        public static final String BATTERY_LIGHT_BRIGHTNESS_LEVEL =
                "battery_light_brightness_level";
        public static final String BATTERY_LIGHT_BRIGHTNESS_LEVEL_ZEN =
                "battery_light_brightness_level_zen";
        public static final String NOTIFICATION_LIGHT_PULSE_CUSTOM_ENABLE =
                "notification_light_pulse_custom_enable";
        public static final String NOTIFICATION_LIGHT_PULSE_DEFAULT_COLOR =
                "notification_light_pulse_default_color";
        public static final String NOTIFICATION_LIGHT_PULSE_DEFAULT_LED_ON =
                "notification_light_pulse_default_led_on";
        public static final String NOTIFICATION_LIGHT_PULSE_DEFAULT_LED_OFF =
                "notification_light_pulse_default_led_off";
        public static final String NOTIFICATION_LIGHT_PULSE_CALL_COLOR =
                "notification_light_pulse_call_color";
        public static final String NOTIFICATION_LIGHT_PULSE_CALL_LED_ON =
                "notification_light_pulse_call_led_on";
        public static final String NOTIFICATION_LIGHT_PULSE_CALL_LED_OFF =
                "notification_light_pulse_call_led_off";
        public static final String NOTIFICATION_LIGHT_PULSE_VMAIL_COLOR =
                "notification_light_pulse_vmail_color";
        public static final String NOTIFICATION_LIGHT_PULSE_VMAIL_LED_ON =
                "notification_light_pulse_vmail_led_on";
        public static final String NOTIFICATION_LIGHT_PULSE_VMAIL_LED_OFF =
                "notification_light_pulse_vmail_led_off";
        public static final String NOTIFICATION_LIGHT_PULSE_CUSTOM_VALUES =
                "notification_light_pulse_custom_values";
        public static final String NOTIFICATION_LIGHT_BRIGHTNESS_LEVEL =
                "notification_light_brightness_level";
        public static final String NOTIFICATION_LIGHT_BRIGHTNESS_LEVEL_ZEN =
                "notification_light_brightness_level_zen";
        public static final String NOTIFICATION_LIGHT_SCREEN_ON =
                "notification_light_screen_on_enable";
        public static final String NOTIFICATION_LIGHT_ZEN_MODE = "notification_light_zen_mode";
        public static final String NOTIFICATION_LIGHT_PULSE_OVERRIDE =
                "notification_light_pulse_override";
        public static final String ZEN_ALLOW_LIGHTS = "allow_lights";
        public static final String ZEN_PRIORITY_ALLOW_LIGHTS = "zen_priority_allow_lights";
        public static final String ZEN_PRIORITY_VIBRATION_MODE = "zen_priority_vibration_mode";

        // Display, rotation, gestures, status bar, & system UI
        public static final String PROXIMITY_ON_WAKE = "proximity_on_wake";
        public static final String DOUBLE_TAP_SLEEP_GESTURE = "double_tap_sleep_gesture";
        public static final String DOUBLE_TAP_SLEEP_LOCKSCREEN = "double_tap_sleep_lockscreen";
        public static final String ACCELEROMETER_ROTATION_ANGLES = "accelerometer_rotation_angles";
        public static final String LOCKSCREEN_ROTATION = "lockscreen_rotation";
        public static final String BERRY_BLACK_THEME = "berry_black_theme";
        public static final String STATUS_BAR_AM_PM = "status_bar_am_pm";
        public static final String STATUS_BAR_CLOCK = "status_bar_clock";
        public static final String STATUS_BAR_CLOCK_AUTO_HIDE = "status_bar_clock_auto_hide";
        public static final String STATUS_BAR_BATTERY_STYLE = "status_bar_battery_style";
        public static final String STATUS_BAR_SHOW_BATTERY_PERCENT =
                "status_bar_show_battery_percent";
        public static final String STATUS_BAR_BRIGHTNESS_CONTROL = "status_bar_brightness_control";
        public static final String STATUS_BAR_QUICK_QS_PULLDOWN = "qs_quick_pulldown";
        public static final String QS_SHOW_BRIGHTNESS_SLIDER = "qs_show_brightness_slider";
        public static final String QS_SHOW_AUTO_BRIGHTNESS = "qs_show_auto_brightness";
        public static final String SHOW_ALARM_ICON = "show_alarm_icon";
        public static final String SYSTEM_PROFILES_ENABLED = "system_profiles_enabled";
        public static final String INCREASING_RING = "increasing_ring";
        public static final String INCREASING_RING_START_VOLUME = "increasing_ring_start_vol";
        public static final String INCREASING_RING_RAMP_UP_TIME = "increasing_ring_ramp_up_time";
        public static final String LOCKSCREEN_PIN_SCRAMBLE_LAYOUT = "lockscreen_scramble_pin_layout";
        public static final String LOCKSCREEN_VISUALIZER_ENABLED = "lockscreen_visualizer";
        public static final String LOCKSCREEN_MEDIA_METADATA = "lockscreen_media_metadata";
        public static final String RECENTS_SHOW_SEARCH_BAR = "recents_show_search_bar";
        public static final String INCALL_POWER_BUTTON_BEHAVIOR = "incall_power_button_behavior";
        public static final String NOTIFICATION_PLAY_QUEUE = "notification_play_queue";
        public static final String HIGH_TOUCH_SENSITIVITY = HIGH_TOUCH_SENSITIVITY_ENABLE;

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
            final String value = getStringForUser(cr, name, userHandle);
            if (value == null) {
                throw new Settings.SettingNotFoundException(name);
            }
            try {
                return Integer.parseInt(value);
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
            final String value = getStringForUser(cr, name, userHandle);
            if (value == null) {
                return def;
            }
            try {
                return Long.parseLong(value);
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
            final String value = getStringForUser(cr, name, userHandle);
            if (value == null) {
                throw new Settings.SettingNotFoundException(name);
            }
            try {
                return Long.parseLong(value);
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
            final String value = getStringForUser(cr, name, userHandle);
            if (value == null) {
                return def;
            }
            try {
                return Float.parseFloat(value);
            } catch (NumberFormatException e) {
                return def;
            }
        }

        public static float getFloat(@Nullable ContentResolver cr, @NonNull String name)
                throws Settings.SettingNotFoundException {
            return getFloatForUser(cr, name, UserHandle.USER_CURRENT);
        }

        public static float getFloatForUser(@Nullable ContentResolver cr, @NonNull String name,
                int userHandle) throws Settings.SettingNotFoundException {
            final String value = getStringForUser(cr, name, userHandle);
            if (value == null) {
                throw new Settings.SettingNotFoundException(name);
            }
            try {
                return Float.parseFloat(value);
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
            return putStringForUser(cr, name, Float.toString(value), userHandle);
        }
    }

    /**
     * Secure-scoped LineageOS settings stored inside LosHalShim's private per-user store
     * under a dedicated {@code secure.} namespace.
     */
    public static final class Secure {
        private static final String PREFIX = "secure.";

        private Secure() {
        }

        public static final String DEV_FORCE_SHOW_NAVBAR = "dev_force_show_navbar";
        public static final String ADVANCED_REBOOT = "advanced_reboot";
        public static final String ADVANCED_REBOOT_SECURED = "advanced_reboot_secured";
        public static final String POWER_MENU_ACTIONS = "power_menu_actions";
        public static final String LOCK_PASS_TO_SECURITY_VIEW = "lock_screen_pass_to_security_view";
        public static final String PROTECTED_COMPONENTS = "protected_components";
        public static final String RING_HOME_BUTTON_BEHAVIOR = "ring_home_button_behavior";
        public static final String QS_TILES = "sysui_qs_tiles";
        public static final String STATS_COLLECTION = "stats_collection";
        public static final String LOCKSCREEN_VISUALIZER_ENABLED = "lockscreen_visualizer";
        public static final String TRUST_WARNINGS = "trust_warnings";
        public static final String TRUST_INTERFACE_HINTED = "trust_interface_hinted";
        public static final String VOLUME_PANEL_ON_LEFT = "volume_panel_on_left";
        public static final String NETWORK_TRAFFIC_MODE = "network_traffic_mode";
        public static final String NETWORK_TRAFFIC_AUTOHIDE = "network_traffic_autohide";
        public static final String NETWORK_TRAFFIC_UNITS = "network_traffic_units";
        public static final String NETWORK_TRAFFIC_SHOW_UNITS = "network_traffic_show_units";
        public static final String BUTTON_BACKLIGHT_TIMEOUT = "button_backlight_timeout";
        public static final String BUTTON_BRIGHTNESS = "button_brightness";
        public static final String KEYBOARD_BRIGHTNESS = "keyboard_brightness";
        public static final String BUTTON_BACKLIGHT_ONLY_WHEN_PRESSED =
                "button_backlight_only_when_pressed";
        public static final String QS_SHOW_BRIGHTNESS_SLIDER = "qs_show_brightness_slider";
        public static final String QS_SHOW_AUTO_BRIGHTNESS = "qs_show_auto_brightness";
        public static final String LIVE_DISPLAY_HINTED = System.LIVE_DISPLAY_HINTED;
        public static final String CHARGING_CONTROL_ENABLED = System.CHARGING_CONTROL_ENABLED;
        public static final String CHARGING_CONTROL_MODE = System.CHARGING_CONTROL_MODE;
        public static final String CHARGING_CONTROL_START_TIME = System.CHARGING_CONTROL_START_TIME;
        public static final String CHARGING_CONTROL_TARGET_TIME =
                System.CHARGING_CONTROL_TARGET_TIME;
        public static final String CHARGING_CONTROL_LIMIT = System.CHARGING_CONTROL_LIMIT;
        public static final String FAST_CHARGE_MODE = System.FAST_CHARGE_MODE;
        public static final String BERRY_BLACK_THEME = "berry_black_theme";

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
     * Global-scoped LineageOS settings stored inside LosHalShim's private per-user store
     * under a dedicated {@code global.} namespace.
     */
    public static final class Global {
        private static final String PREFIX = "global.";

        private Global() {
        }

        public static final String DEV_FORCE_SHOW_NAVBAR = "dev_force_show_navbar";
        public static final String POWER_NOTIFICATIONS_ENABLED = "power_notifications_enabled";
        public static final String POWER_NOTIFICATIONS_VIBRATE = "power_notifications_vibrate";
        public static final String POWER_NOTIFICATIONS_RINGTONE = "power_notifications_ringtone";
        public static final String POWER_NOTIFICATIONS_INCLUDE_WIRELESS =
                "power_notifications_include_wireless";
        public static final String WAKE_WHEN_PLUGGED_OR_UNPLUGGED =
                "wake_when_plugged_or_unplugged";
        public static final String WIFI_AUTO_PRIORITY = "wifi_auto_priority";
        public static final String BERRY_CURRENT_ACCENT = "berry_current_accent";
        public static final String BERRY_MANAGED_OVERLAYS = "berry_managed_overlays";
        public static final String PROFILES_ENABLED = "system_profiles_enabled";
        public static final String SYSTEM_PROFILES_ENABLED = "system_profiles_enabled";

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
