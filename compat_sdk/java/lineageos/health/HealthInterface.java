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

package lineageos.health;

import android.content.Context;

import androidx.annotation.NonNull;

import java.util.Objects;

/**
 * Compatibility bridge for {@code lineageos.health.HealthInterface}
 * delegating directly to {@link org.avium.loshalshim.health.HealthInterface}.
 */
public class HealthInterface {
    public static final int MODE_NONE = org.avium.loshalshim.health.HealthInterface.MODE_NONE;
    public static final int MODE_AUTO = org.avium.loshalshim.health.HealthInterface.MODE_AUTO;
    public static final int MODE_MANUAL = org.avium.loshalshim.health.HealthInterface.MODE_MANUAL;
    public static final int MODE_LIMIT = org.avium.loshalshim.health.HealthInterface.MODE_LIMIT;

    private static HealthInterface sInstance;
    private final org.avium.loshalshim.health.HealthInterface mDelegate;

    private HealthInterface(@NonNull Context context) {
        final Context appContext = context.getApplicationContext();
        mDelegate = org.avium.loshalshim.health.HealthInterface.getInstance(
                appContext != null ? appContext : context);
    }

    /**
     * Returns the singleton {@link HealthInterface} instance.
     */
    @NonNull
    public static synchronized HealthInterface getInstance(@NonNull Context context) {
        Objects.requireNonNull(context, "context");
        if (sInstance == null) {
            sInstance = new HealthInterface(context);
        }
        return sInstance;
    }

    public boolean isChargingControlSupported() {
        return mDelegate.isChargingControlSupported();
    }

    public static boolean isChargingControlSupported(@NonNull Context context) {
        Objects.requireNonNull(context, "context");
        return org.avium.loshalshim.health.HealthInterface.isChargingControlSupported(context);
    }

    public boolean getEnabled() {
        return mDelegate.getEnabled();
    }

    public boolean setEnabled(boolean enabled) {
        return mDelegate.setEnabled(enabled);
    }

    public int getMode() {
        return mDelegate.getMode();
    }

    public boolean setMode(int mode) {
        return mDelegate.setMode(mode);
    }

    public int getStartTime() {
        return mDelegate.getStartTime();
    }

    public boolean setStartTime(int time) {
        return mDelegate.setStartTime(time);
    }

    public int getTargetTime() {
        return mDelegate.getTargetTime();
    }

    public boolean setTargetTime(int time) {
        return mDelegate.setTargetTime(time);
    }

    public int getLimit() {
        return mDelegate.getLimit();
    }

    public boolean setLimit(int limit) {
        return mDelegate.setLimit(limit);
    }

    public boolean reset() {
        return mDelegate.reset();
    }

    public boolean allowFineGrainedSettings() {
        return mDelegate.allowFineGrainedSettings();
    }

    public boolean isFastChargeSupported() {
        return mDelegate.isFastChargeSupported();
    }

    @NonNull
    public int[] getSupportedFastChargeModes() {
        return mDelegate.getSupportedFastChargeModes();
    }

    public int getFastChargeMode() {
        return mDelegate.getFastChargeMode();
    }

    public boolean setFastChargeMode(int mode) {
        return mDelegate.setFastChargeMode(mode);
    }
}
