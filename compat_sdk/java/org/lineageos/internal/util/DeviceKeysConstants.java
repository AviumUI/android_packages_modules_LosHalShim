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

package org.lineageos.internal.util;

import android.content.ContentResolver;
import android.os.UserHandle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import lineageos.providers.LineageSettings;

/**
 * Hardware key action and bitmask constants matching LineageOS 24.0.
 */
public final class DeviceKeysConstants {

    private DeviceKeysConstants() {
    }

    /** Available custom actions for hardware keys. */
    public enum Action {
        NOTHING,
        MENU,
        APP_SWITCH,
        SEARCH,
        VOICE_SEARCH,
        IN_APP_SEARCH,
        LAUNCH_CAMERA,
        SLEEP,
        LAST_APP,
        SPLIT_SCREEN,
        KILL_APP,
        TORCH,
        SCREENSHOT,
        VOLUME_PANEL,
        CLEAR_ALL_NOTIFICATIONS,
        NOTIFICATIONS,
        QS_PANEL,
        RINGER_MODES;

        @NonNull
        public static Action fromIntSafe(int id) {
            if (id < NOTHING.ordinal() || id >= values().length) {
                return NOTHING;
            }
            return values()[id];
        }

        @NonNull
        public static Action fromSettings(
                @Nullable ContentResolver cr, @NonNull String setting, @NonNull Action def) {
            return fromIntSafe(LineageSettings.System.getIntForUser(
                    cr, setting, def.ordinal(), UserHandle.USER_CURRENT));
        }
    }

    /** Bitmasks matching {@code config_deviceHardwareKeys} / {@code config_deviceHardwareWakeKeys}. */
    public static final int KEY_MASK_HOME = 0x01;
    public static final int KEY_MASK_BACK = 0x02;
    public static final int KEY_MASK_MENU = 0x04;
    public static final int KEY_MASK_ASSIST = 0x08;
    public static final int KEY_MASK_APP_SWITCH = 0x10;
    public static final int KEY_MASK_CAMERA = 0x20;
    public static final int KEY_MASK_VOLUME = 0x40;
}
