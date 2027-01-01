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
import android.os.Build;
import android.util.Log;
import android.util.Range;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Objects;

/**
 * Compatibility bridge for {@code lineageos.hardware.LineageHardwareManager}
 * delegating directly to {@link org.avium.loshalshim.hardware.LineageHardwareManager}.
 */
public final class LineageHardwareManager {
    private static final String TAG = "LineageHardwareManager";

    public static final int FEATURE_ADAPTIVE_BACKLIGHT =
            org.avium.loshalshim.hardware.LineageHardwareManager.FEATURE_ADAPTIVE_BACKLIGHT;
    public static final int FEATURE_COLOR_ENHANCEMENT =
            org.avium.loshalshim.hardware.LineageHardwareManager.FEATURE_COLOR_ENHANCEMENT;
    public static final int FEATURE_DISPLAY_COLOR_CALIBRATION =
            org.avium.loshalshim.hardware.LineageHardwareManager.FEATURE_DISPLAY_COLOR_CALIBRATION;
    public static final int FEATURE_HIGH_TOUCH_POLLING_RATE =
            org.avium.loshalshim.hardware.LineageHardwareManager.FEATURE_HIGH_TOUCH_POLLING_RATE;
    public static final int FEATURE_HIGH_TOUCH_SENSITIVITY =
            org.avium.loshalshim.hardware.LineageHardwareManager.FEATURE_HIGH_TOUCH_SENSITIVITY;
    public static final int FEATURE_KEY_DISABLE =
            org.avium.loshalshim.hardware.LineageHardwareManager.FEATURE_KEY_DISABLE;
    public static final int FEATURE_KEY_SWAP =
            org.avium.loshalshim.hardware.LineageHardwareManager.FEATURE_KEY_SWAP;
    public static final int FEATURE_SERIAL_NUMBER = 0x80;
    public static final int FEATURE_SUNLIGHT_ENHANCEMENT =
            org.avium.loshalshim.hardware.LineageHardwareManager.FEATURE_SUNLIGHT_ENHANCEMENT;
    public static final int FEATURE_TAP_TO_WAKE = 0x200;
    public static final int FEATURE_VIBRATOR =
            org.avium.loshalshim.hardware.LineageHardwareManager.FEATURE_VIBRATOR;
    public static final int FEATURE_TOUCH_HOVERING =
            org.avium.loshalshim.hardware.LineageHardwareManager.FEATURE_TOUCH_HOVERING;
    public static final int FEATURE_AUTO_CONTRAST =
            org.avium.loshalshim.hardware.LineageHardwareManager.FEATURE_AUTO_CONTRAST;
    public static final int FEATURE_DISPLAY_MODES =
            org.avium.loshalshim.hardware.LineageHardwareManager.FEATURE_DISPLAY_MODES;
    public static final int FEATURE_READING_ENHANCEMENT =
            org.avium.loshalshim.hardware.LineageHardwareManager.FEATURE_READING_ENHANCEMENT;
    public static final int FEATURE_THERMAL_MONITOR = 0x8000;
    public static final int FEATURE_UNIQUE_DEVICE_ID = 0x10000;
    public static final int FEATURE_COLOR_BALANCE =
            org.avium.loshalshim.hardware.LineageHardwareManager.FEATURE_COLOR_BALANCE;
    public static final int FEATURE_PICTURE_ADJUSTMENT =
            org.avium.loshalshim.hardware.LineageHardwareManager.FEATURE_PICTURE_ADJUSTMENT;
    public static final int FEATURE_TOUCHSCREEN_GESTURES =
            org.avium.loshalshim.hardware.LineageHardwareManager.FEATURE_TOUCHSCREEN_GESTURES;
    public static final int FEATURE_ANTI_FLICKER =
            org.avium.loshalshim.hardware.LineageHardwareManager.FEATURE_ANTI_FLICKER;

    public static final int COLOR_CALIBRATION_RED_INDEX =
            org.avium.loshalshim.hardware.LineageHardwareManager.COLOR_CALIBRATION_RED_INDEX;
    public static final int COLOR_CALIBRATION_GREEN_INDEX =
            org.avium.loshalshim.hardware.LineageHardwareManager.COLOR_CALIBRATION_GREEN_INDEX;
    public static final int COLOR_CALIBRATION_BLUE_INDEX =
            org.avium.loshalshim.hardware.LineageHardwareManager.COLOR_CALIBRATION_BLUE_INDEX;
    public static final int COLOR_CALIBRATION_MIN_INDEX =
            org.avium.loshalshim.hardware.LineageHardwareManager.COLOR_CALIBRATION_MIN_INDEX;
    public static final int COLOR_CALIBRATION_MAX_INDEX =
            org.avium.loshalshim.hardware.LineageHardwareManager.COLOR_CALIBRATION_MAX_INDEX;

    private static LineageHardwareManager sInstance;
    private final org.avium.loshalshim.hardware.LineageHardwareManager mDelegate;

    private LineageHardwareManager(@NonNull Context context) {
        final Context appContext = context.getApplicationContext();
        mDelegate = org.avium.loshalshim.hardware.LineageHardwareManager.getInstance(
                appContext != null ? appContext : context);
    }

    /**
     * Returns the singleton {@link LineageHardwareManager} instance.
     */
    @NonNull
    public static synchronized LineageHardwareManager getInstance(@NonNull Context context) {
        Objects.requireNonNull(context, "context");
        if (sInstance == null) {
            sInstance = new LineageHardwareManager(context);
        }
        return sInstance;
    }

    public boolean isSupported(int feature) {
        return mDelegate.isSupported(feature);
    }

    public boolean isSupported(@Nullable String feature) {
        if (feature == null || !feature.startsWith("FEATURE_")) {
            return false;
        }
        try {
            Field f = getClass().getField(feature);
            return isSupported((int) f.get(null));
        } catch (NoSuchFieldException | IllegalAccessException e) {
            Log.d(TAG, "Unknown feature: " + feature, e);
            return false;
        }
    }

    public boolean get(int feature) {
        return mDelegate.get(feature);
    }

    public boolean set(int feature, boolean enable) {
        return mDelegate.set(feature, enable);
    }

    @Nullable
    public int[] getDisplayColorCalibration() {
        return mDelegate.getDisplayColorCalibration();
    }

    public int getDisplayColorCalibrationDefault() {
        return mDelegate.getDisplayColorCalibrationMax();
    }

    public int getDisplayColorCalibrationMin() {
        return mDelegate.getDisplayColorCalibrationMin();
    }

    public int getDisplayColorCalibrationMax() {
        return mDelegate.getDisplayColorCalibrationMax();
    }

    public boolean setDisplayColorCalibration(@Nullable int[] rgb) {
        return mDelegate.setDisplayColorCalibration(rgb);
    }

    public boolean requireAdaptiveBacklightForSunlightEnhancement() {
        return false;
    }

    public boolean isSunlightEnhancementSelfManaged() {
        return false;
    }

    @Nullable
    public DisplayMode[] getDisplayModes() {
        org.avium.loshalshim.hardware.DisplayMode[] modes = mDelegate.getDisplayModes();
        if (modes == null) {
            return null;
        }
        DisplayMode[] result = new DisplayMode[modes.length];
        for (int i = 0; i < modes.length; i++) {
            result[i] = DisplayMode.fromShim(modes[i]);
        }
        return result;
    }

    @Nullable
    public DisplayMode getCurrentDisplayMode() {
        return DisplayMode.fromShim(mDelegate.getCurrentDisplayMode());
    }

    @Nullable
    public DisplayMode getDefaultDisplayMode() {
        return DisplayMode.fromShim(mDelegate.getDefaultDisplayMode());
    }

    public boolean setDisplayMode(@Nullable DisplayMode mode, boolean makeDefault) {
        if (mode == null) {
            return false;
        }
        return mDelegate.setDisplayMode(mode.toShim(), makeDefault);
    }

    @NonNull
    public Range<Integer> getColorBalanceRange() {
        return mDelegate.getColorBalanceRange();
    }

    public int getColorBalance() {
        return mDelegate.getColorBalance();
    }

    public boolean setColorBalance(int value) {
        return mDelegate.setColorBalance(value);
    }

    @Nullable
    public HSIC getPictureAdjustment() {
        return HSIC.fromShim(mDelegate.getPictureAdjustment());
    }

    @Nullable
    public HSIC getDefaultPictureAdjustment() {
        return HSIC.fromShim(mDelegate.getDefaultPictureAdjustment());
    }

    public boolean setPictureAdjustment(@Nullable HSIC hsic) {
        if (hsic == null) {
            return false;
        }
        return mDelegate.setPictureAdjustment(hsic.toShim());
    }

    @Nullable
    public List<Range<Float>> getPictureAdjustmentRanges() {
        return mDelegate.getPictureAdjustmentRanges();
    }

    @Nullable
    public TouchscreenGesture[] getTouchscreenGestures() {
        org.avium.loshalshim.hardware.TouchscreenGesture[] gestures =
                mDelegate.getTouchscreenGestures();
        if (gestures == null) {
            return null;
        }
        TouchscreenGesture[] result = new TouchscreenGesture[gestures.length];
        for (int i = 0; i < gestures.length; i++) {
            result[i] = TouchscreenGesture.fromShim(gestures[i]);
        }
        return result;
    }

    public boolean setTouchscreenGestureEnabled(
            @Nullable TouchscreenGesture gesture, boolean state) {
        if (gesture == null) {
            return false;
        }
        return mDelegate.setTouchscreenGestureEnabled(gesture.toShim(), state);
    }

    @Nullable
    public String getSerialNumber() {
        try {
            return Build.getSerial();
        } catch (SecurityException e) {
            Log.w(TAG, "Unable to read device serial number", e);
            return null;
        }
    }

    @Nullable
    public String getUniqueDeviceId() {
        return null;
    }

    @Nullable
    public String getLtoSource() {
        return null;
    }

    @Nullable
    public String getLtoDestination() {
        return null;
    }

    public long getLtoDownloadInterval() {
        return 0L;
    }

    public int getThermalMin() {
        return 0;
    }

    public int getThermalMid() {
        return 0;
    }

    public int getThermalMax() {
        return 0;
    }

    public int getVibratorIntensity() {
        return 0;
    }

    public int getVibratorDefaultIntensity() {
        return 0;
    }

    public int getVibratorMinIntensity() {
        return 0;
    }

    public int getVibratorMaxIntensity() {
        return 0;
    }

    public int getVibratorWarningIntensity() {
        return 0;
    }

    public boolean setVibratorIntensity(int intensity) {
        return false;
    }
}
