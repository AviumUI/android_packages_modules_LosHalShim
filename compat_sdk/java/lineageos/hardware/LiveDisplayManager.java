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

package lineageos.hardware;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Objects;

/**
 * Compatibility bridge for {@code lineageos.hardware.LiveDisplayManager}
 * delegating directly to {@link org.avium.loshalshim.hardware.LiveDisplayManager}.
 */
public class LiveDisplayManager {

    public static final int MODE_OFF =
            org.avium.loshalshim.hardware.LiveDisplayManager.MODE_OFF;
    public static final int MODE_NIGHT =
            org.avium.loshalshim.hardware.LiveDisplayManager.MODE_NIGHT;
    public static final int MODE_AUTO =
            org.avium.loshalshim.hardware.LiveDisplayManager.MODE_AUTO;
    public static final int MODE_OUTDOOR =
            org.avium.loshalshim.hardware.LiveDisplayManager.MODE_OUTDOOR;
    public static final int MODE_DAY =
            org.avium.loshalshim.hardware.LiveDisplayManager.MODE_DAY;

    public static final int MODE_FIRST =
            org.avium.loshalshim.hardware.LiveDisplayManager.MODE_FIRST;
    public static final int MODE_LAST =
            org.avium.loshalshim.hardware.LiveDisplayManager.MODE_LAST;

    public static final int FEATURE_CABC =
            org.avium.loshalshim.hardware.LiveDisplayManager.FEATURE_CABC;
    public static final int FEATURE_AUTO_CONTRAST =
            org.avium.loshalshim.hardware.LiveDisplayManager.FEATURE_AUTO_CONTRAST;
    public static final int FEATURE_COLOR_ENHANCEMENT =
            org.avium.loshalshim.hardware.LiveDisplayManager.FEATURE_COLOR_ENHANCEMENT;
    public static final int FEATURE_COLOR_ADJUSTMENT =
            org.avium.loshalshim.hardware.LiveDisplayManager.FEATURE_COLOR_ADJUSTMENT;
    public static final int FEATURE_MANAGED_OUTDOOR_MODE =
            org.avium.loshalshim.hardware.LiveDisplayManager.FEATURE_MANAGED_OUTDOOR_MODE;
    public static final int FEATURE_DISPLAY_MODES =
            org.avium.loshalshim.hardware.LiveDisplayManager.FEATURE_DISPLAY_MODES;
    public static final int FEATURE_COLOR_BALANCE =
            org.avium.loshalshim.hardware.LiveDisplayManager.FEATURE_COLOR_BALANCE;
    public static final int FEATURE_PICTURE_ADJUSTMENT =
            org.avium.loshalshim.hardware.LiveDisplayManager.FEATURE_PICTURE_ADJUSTMENT;
    public static final int FEATURE_READING_ENHANCEMENT =
            org.avium.loshalshim.hardware.LiveDisplayManager.FEATURE_READING_ENHANCEMENT;
    public static final int FEATURE_ANTI_FLICKER =
            org.avium.loshalshim.hardware.LiveDisplayManager.FEATURE_ANTI_FLICKER;

    public static final int ADJUSTMENT_HUE =
            org.avium.loshalshim.hardware.LiveDisplayManager.ADJUSTMENT_HUE;
    public static final int ADJUSTMENT_SATURATION =
            org.avium.loshalshim.hardware.LiveDisplayManager.ADJUSTMENT_SATURATION;
    public static final int ADJUSTMENT_INTENSITY =
            org.avium.loshalshim.hardware.LiveDisplayManager.ADJUSTMENT_INTENSITY;
    public static final int ADJUSTMENT_CONTRAST =
            org.avium.loshalshim.hardware.LiveDisplayManager.ADJUSTMENT_CONTRAST;

    public static final int FEATURE_FIRST =
            org.avium.loshalshim.hardware.LiveDisplayManager.FEATURE_FIRST;
    public static final int FEATURE_LAST =
            org.avium.loshalshim.hardware.LiveDisplayManager.FEATURE_LAST;

    private static LiveDisplayManager sInstance;
    private final org.avium.loshalshim.hardware.LiveDisplayManager mDelegate;
    @Nullable
    private LiveDisplayConfig mConfig;

    private LiveDisplayManager(@NonNull Context context) {
        final Context appContext = context.getApplicationContext();
        mDelegate = org.avium.loshalshim.hardware.LiveDisplayManager.getInstance(
                appContext != null ? appContext : context);
    }

    /**
     * Returns the singleton {@link LiveDisplayManager} instance.
     */
    @NonNull
    public static synchronized LiveDisplayManager getInstance(@NonNull Context context) {
        Objects.requireNonNull(context, "context");
        if (sInstance == null) {
            sInstance = new LiveDisplayManager(context);
        }
        return sInstance;
    }

    @Nullable
    public LiveDisplayConfig getConfig() {
        if (mConfig == null) {
            mConfig = LiveDisplayConfig.fromShim(mDelegate.getConfig());
        }
        return mConfig;
    }

    public int getMode() {
        return mDelegate.getMode();
    }

    public boolean setMode(int mode) {
        return mDelegate.setMode(mode);
    }

    public boolean isAutoContrastEnabled() {
        return mDelegate.isAutoContrastEnabled();
    }

    public boolean setAutoContrastEnabled(boolean enabled) {
        return mDelegate.setAutoContrastEnabled(enabled);
    }

    public boolean isCABCEnabled() {
        return mDelegate.isCABCEnabled();
    }

    public boolean setCABCEnabled(boolean enabled) {
        return mDelegate.setCABCEnabled(enabled);
    }

    public boolean isColorEnhancementEnabled() {
        return mDelegate.isColorEnhancementEnabled();
    }

    public boolean setColorEnhancementEnabled(boolean enabled) {
        return mDelegate.setColorEnhancementEnabled(enabled);
    }

    public int getDayColorTemperature() {
        return mDelegate.getDayColorTemperature();
    }

    public boolean setDayColorTemperature(int temperature) {
        return mDelegate.setDayColorTemperature(temperature);
    }

    public int getNightColorTemperature() {
        return mDelegate.getNightColorTemperature();
    }

    public boolean setNightColorTemperature(int temperature) {
        return mDelegate.setNightColorTemperature(temperature);
    }

    public boolean isAutomaticOutdoorModeEnabled() {
        return mDelegate.isAutomaticOutdoorModeEnabled();
    }

    public boolean setAutomaticOutdoorModeEnabled(boolean enabled) {
        return mDelegate.setAutomaticOutdoorModeEnabled(enabled);
    }

    @NonNull
    public float[] getColorAdjustment() {
        return mDelegate.getColorAdjustment();
    }

    public boolean setColorAdjustment(@Nullable float[] adj) {
        return mDelegate.setColorAdjustment(adj);
    }

    @Nullable
    public HSIC getPictureAdjustment() {
        return HSIC.fromShim(mDelegate.getPictureAdjustment());
    }

    public boolean setPictureAdjustment(@Nullable HSIC hsic) {
        if (hsic == null) {
            return false;
        }
        return mDelegate.setPictureAdjustment(hsic.toShim());
    }

    @Nullable
    public HSIC getDefaultPictureAdjustment() {
        return HSIC.fromShim(mDelegate.getDefaultPictureAdjustment());
    }

    public boolean isNightModeEnabled() {
        return mDelegate.isNightModeEnabled();
    }

    public boolean isAntiFlickerEnabled() {
        return mDelegate.isAntiFlickerEnabled();
    }

    public boolean setAntiFlickerEnabled(boolean enabled) {
        return mDelegate.setAntiFlickerEnabled(enabled);
    }
}
