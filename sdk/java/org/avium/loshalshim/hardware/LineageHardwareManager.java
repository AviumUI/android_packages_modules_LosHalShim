/*
 * SPDX-FileCopyrightText: 2015-2016 The CyanogenMod Project
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-FileCopyrightText: 2026 The AviumUI Project
 * SPDX-License-Identifier: Apache-2.0
 */
package org.avium.loshalshim.hardware;

import android.content.Context;
import android.os.DeadObjectException;
import android.os.IBinder;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.util.ArrayMap;
import android.util.Log;
import android.util.Range;

import androidx.annotation.Nullable;

import com.android.internal.annotations.VisibleForTesting;

import org.avium.loshalshim.app.LineageContextConstants;
import org.avium.loshalshim.internal.hal.LosHalShimResources;
import org.avium.loshalshim.internal.hidl.HidlLiveDisplayBridge;
import org.avium.loshalshim.internal.hidl.HidlTouchBridge;
import org.avium.loshalshim.providers.LineageSettings;

import vendor.lineage.livedisplay.IAdaptiveBacklight;
import vendor.lineage.livedisplay.IAntiFlicker;
import vendor.lineage.livedisplay.IAutoContrast;
import vendor.lineage.livedisplay.IColorBalance;
import vendor.lineage.livedisplay.IColorEnhancement;
import vendor.lineage.livedisplay.IDisplayColorCalibration;
import vendor.lineage.livedisplay.IDisplayModes;
import vendor.lineage.livedisplay.IPictureAdjustment;
import vendor.lineage.livedisplay.IReadingEnhancement;
import vendor.lineage.livedisplay.ISunlightEnhancement;
import vendor.lineage.touch.IGloveMode;
import vendor.lineage.touch.IHighTouchPollingRate;
import vendor.lineage.touch.IKeyDisabler;
import vendor.lineage.touch.IKeySwapper;
import vendor.lineage.touch.IStylusMode;
import vendor.lineage.touch.ITouchscreenGesture;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;

/**
 * Manages access to LineageOS hardware extensions
 *
 *  <p>
 *  This manager requires the HARDWARE_ABSTRACTION_ACCESS permission.
 *  <p>
 *  To get the instance of this class, utilize LineageHardwareManager#getInstance(Context context)
 */
public final class LineageHardwareManager {
    private static final String TAG = "LineageHardwareManager";

    // The VisibleForTesting annotation is to ensure Proguard doesn't remove these
    // fields, as they might be used via reflection. When the @Keep annotation in
    // the support library is properly handled in the platform, we should change this.

    /**
     * Adaptive backlight support (this refers to technologies like NVIDIA SmartDimmer,
     * QCOM CABL or Samsung CABC)
     */
    @VisibleForTesting
    public static final int FEATURE_ADAPTIVE_BACKLIGHT = 0x1;

    /**
     * Color enhancement support
     */
    @VisibleForTesting
    public static final int FEATURE_COLOR_ENHANCEMENT = 0x2;

    /**
     * Display RGB color calibration
     */
    @VisibleForTesting
    public static final int FEATURE_DISPLAY_COLOR_CALIBRATION = 0x4;

    /**
     * High Touch Polling Rate
     */
    @VisibleForTesting
    public static final int FEATURE_HIGH_TOUCH_POLLING_RATE = 0x8;

    /**
     * High touch sensitivity for touch panels
     */
    @VisibleForTesting
    public static final int FEATURE_HIGH_TOUCH_SENSITIVITY = 0x10;

    /**
     * Hardware navigation key disablement
     */
    @VisibleForTesting
    public static final int FEATURE_KEY_DISABLE = 0x20;

    /**
     * Hardware navigation key swapping
     */
    @VisibleForTesting
    public static final int FEATURE_KEY_SWAP = 0x40;

    /**
     * Increased display readability in bright light
     */
    @VisibleForTesting
    public static final int FEATURE_SUNLIGHT_ENHANCEMENT = 0x100;

    /**
     * Variable vibrator intensity
     */
    @VisibleForTesting
    public static final int FEATURE_VIBRATOR = 0x400;

    /**
     * Touchscreen hovering
     */
    @VisibleForTesting
    public static final int FEATURE_TOUCH_HOVERING = 0x800;

    /**
     * Auto contrast
     */
    @VisibleForTesting
    public static final int FEATURE_AUTO_CONTRAST = 0x1000;

    /**
     * Display modes
     */
    @VisibleForTesting
    public static final int FEATURE_DISPLAY_MODES = 0x2000;

    /**
     * Reading mode
     */
    @VisibleForTesting
    public static final int FEATURE_READING_ENHANCEMENT = 0x4000;

    /**
     * Color balance
     */
    @VisibleForTesting
    public static final int FEATURE_COLOR_BALANCE = 0x20000;

    /**
     * HSIC picture adjustment
     */
    @VisibleForTesting
    public static final int FEATURE_PICTURE_ADJUSTMENT = 0x40000;

    /**
     * Touchscreen gesture
     */
    @VisibleForTesting
    public static final int FEATURE_TOUCHSCREEN_GESTURES = 0x80000;

    /**
     * Anti flicker mode
     */
    @VisibleForTesting
    public static final int FEATURE_ANTI_FLICKER = 0x200000;

    private static final List<Integer> BOOLEAN_FEATURES = Arrays.asList(
        FEATURE_ADAPTIVE_BACKLIGHT,
        FEATURE_ANTI_FLICKER,
        FEATURE_AUTO_CONTRAST,
        FEATURE_COLOR_ENHANCEMENT,
        FEATURE_HIGH_TOUCH_POLLING_RATE,
        FEATURE_HIGH_TOUCH_SENSITIVITY,
        FEATURE_KEY_DISABLE,
        FEATURE_KEY_SWAP,
        FEATURE_SUNLIGHT_ENHANCEMENT,
        FEATURE_TOUCH_HOVERING,
        FEATURE_READING_ENHANCEMENT
    );

    private static volatile ILineageHardwareService sService;
    private static LineageHardwareManager sLineageHardwareManagerInstance;

    private Context mContext;

    private final ArrayMap<String, String> mDisplayModeMappings = new ArrayMap<String, String>();
    private final boolean mFilterDisplayModes;

    private final HashMap<Integer, IBinder> mAIDLMap = new HashMap<Integer, IBinder>();
    private final HidlLiveDisplayBridge mHidlLiveDisplay = new HidlLiveDisplayBridge();
    private final HidlTouchBridge mHidlTouch = new HidlTouchBridge();

    /**
     * @hide to prevent subclassing from outside of the framework
     */
    private LineageHardwareManager(Context context) {
        Context appContext = context.getApplicationContext();
        if (appContext != null) {
            mContext = appContext;
        } else {
            mContext = context;
        }
        sService = getService();

        if (!checkService()) {
            Log.w(TAG, "LineageHardwareService is not currently available");
        }

        final String[] mappings = LosHalShimResources.getStringArray(
                mContext, "config_displayModeMappings", new String[0]);
        if (mappings != null && mappings.length > 0) {
            for (String mapping : mappings) {
                String[] split = mapping.split(":");
                if (split.length == 2) {
                    mDisplayModeMappings.put(split[0], split[1]);
                }
            }
        }
        mFilterDisplayModes = LosHalShimResources.getBoolean(
                mContext, "config_filterDisplayModes", false);
    }

    /**
     * Get or create an instance of the {@link org.avium.loshalshim.hardware.LineageHardwareManager}
     * @param context
     * @return {@link LineageHardwareManager}
     */
    public static synchronized LineageHardwareManager getInstance(Context context) {
        if (sLineageHardwareManagerInstance == null) {
            sLineageHardwareManagerInstance = new LineageHardwareManager(context);
        }
        return sLineageHardwareManagerInstance;
    }

    /** @hide */
    public static synchronized ILineageHardwareService getService() {
        if (sService != null && sService.asBinder().isBinderAlive()) {
            return sService;
        }
        try {
            IBinder b = ServiceManager.getService(LineageContextConstants.LINEAGE_HARDWARE_SERVICE);
            if (b != null) {
                sService = ILineageHardwareService.Stub.asInterface(b);
                return sService;
            }
        } catch (Throwable t) {
            Log.w(TAG, "Failed fetching LineageHardwareService", t);
        }
        sService = null;
        return null;
    }

    /**
     * Determine if a Lineage Hardware feature is supported on this device
     *
     * @param feature The Lineage Hardware feature to query
     *
     * @return true if the feature is supported, false otherwise.
     */
    public boolean isSupported(int feature) {
        return isSupportedAIDL(feature) || isSupportedHIDL(feature) || isSupportedHWC2(feature);
    }

    private boolean isSupportedAIDL(int feature) {
        return getAIDLBinder(feature) != null;
    }

    private boolean isSupportedHIDL(int feature) {
        switch (feature) {
            case FEATURE_ADAPTIVE_BACKLIGHT:
                return mHidlLiveDisplay.getAdaptiveBacklight() != null;
            case FEATURE_ANTI_FLICKER:
                return mHidlLiveDisplay.getAntiFlicker() != null;
            case FEATURE_AUTO_CONTRAST:
                return mHidlLiveDisplay.getAutoContrast() != null;
            case FEATURE_COLOR_BALANCE:
                return mHidlLiveDisplay.getColorBalance() != null;
            case FEATURE_COLOR_ENHANCEMENT:
                return mHidlLiveDisplay.getColorEnhancement() != null;
            case FEATURE_DISPLAY_COLOR_CALIBRATION:
                return mHidlLiveDisplay.getDisplayColorCalibration() != null;
            case FEATURE_DISPLAY_MODES:
                return mHidlLiveDisplay.getDisplayModes() != null;
            case FEATURE_PICTURE_ADJUSTMENT:
                return mHidlLiveDisplay.getPictureAdjustment() != null;
            case FEATURE_READING_ENHANCEMENT:
                return mHidlLiveDisplay.getReadingEnhancement() != null;
            case FEATURE_SUNLIGHT_ENHANCEMENT:
                return mHidlLiveDisplay.getSunlightEnhancement() != null;
            case FEATURE_HIGH_TOUCH_POLLING_RATE:
                return mHidlTouch.getHighTouchPollingRate() != null;
            case FEATURE_HIGH_TOUCH_SENSITIVITY:
                return mHidlTouch.getGloveMode() != null;
            case FEATURE_KEY_DISABLE:
                return mHidlTouch.getKeyDisabler() != null;
            case FEATURE_KEY_SWAP:
                return mHidlTouch.getKeySwapper() != null;
            case FEATURE_TOUCH_HOVERING:
                return mHidlTouch.getStylusMode() != null;
            case FEATURE_TOUCHSCREEN_GESTURES:
                return mHidlTouch.getTouchscreenGesture() != null;
            default:
                return false;
        }
    }

    private IBinder getAIDLBinder(int feature) {
        synchronized (mAIDLMap) {
            IBinder cached = mAIDLMap.get(feature);
            if (cached != null) {
                if (cached.isBinderAlive()) {
                    return cached;
                }
                mAIDLMap.remove(feature);
            } else if (mAIDLMap.containsKey(feature)) {
                return null;
            }
        }
        IBinder fresh = getAIDLServiceSafe(feature);
        synchronized (mAIDLMap) {
            mAIDLMap.put(feature, fresh);
        }
        return (fresh != null && fresh.isBinderAlive()) ? fresh : null;
    }

    private void invalidateAIDLBinder(int feature, IBinder stale) {
        synchronized (mAIDLMap) {
            if (mAIDLMap.get(feature) == stale) {
                mAIDLMap.remove(feature);
            }
        }
    }

    private IBinder getAIDLServiceSafe(int feature) {
        try {
            return getAIDLService(feature);
        } catch (Throwable t) {
            Log.w(TAG, "Failed probing AIDL HAL for feature 0x" + Integer.toHexString(feature), t);
            return null;
        }
    }

    private boolean isSupportedHWC2(int feature) {
        try {
            if (checkService()) {
                return feature == (sService.getSupportedFeatures() & feature);
            }
        } catch (RemoteException | RuntimeException e) {
        }
        return false;
    }

    private IBinder getAIDLService(int feature) {
        switch (feature) {
            case FEATURE_ADAPTIVE_BACKLIGHT:
                return ServiceManager.waitForDeclaredService(
                        IAdaptiveBacklight.DESCRIPTOR + "/default");
            case FEATURE_ANTI_FLICKER:
                return ServiceManager.waitForDeclaredService(
                        IAntiFlicker.DESCRIPTOR + "/default");
            case FEATURE_AUTO_CONTRAST:
                return ServiceManager.waitForDeclaredService(
                        IAutoContrast.DESCRIPTOR + "/default");
            case FEATURE_COLOR_BALANCE:
                return ServiceManager.waitForDeclaredService(
                        IColorBalance.DESCRIPTOR + "/default");
            case FEATURE_COLOR_ENHANCEMENT:
                return ServiceManager.waitForDeclaredService(
                        IColorEnhancement.DESCRIPTOR + "/default");
            case FEATURE_DISPLAY_COLOR_CALIBRATION:
                return ServiceManager.waitForDeclaredService(
                        IDisplayColorCalibration.DESCRIPTOR + "/default");
            case FEATURE_DISPLAY_MODES:
                return ServiceManager.waitForDeclaredService(
                        IDisplayModes.DESCRIPTOR + "/default");
            case FEATURE_HIGH_TOUCH_POLLING_RATE:
                return ServiceManager.waitForDeclaredService(
                        IHighTouchPollingRate.DESCRIPTOR + "/default");
            case FEATURE_HIGH_TOUCH_SENSITIVITY:
                return ServiceManager.waitForDeclaredService(
                        IGloveMode.DESCRIPTOR + "/default");
            case FEATURE_KEY_DISABLE:
                return ServiceManager.waitForDeclaredService(
                        IKeyDisabler.DESCRIPTOR + "/default");
            case FEATURE_KEY_SWAP:
                return ServiceManager.waitForDeclaredService(
                        IKeySwapper.DESCRIPTOR + "/default");
            case FEATURE_PICTURE_ADJUSTMENT:
                return ServiceManager.waitForDeclaredService(
                        IPictureAdjustment.DESCRIPTOR + "/default");
            case FEATURE_READING_ENHANCEMENT:
                return ServiceManager.waitForDeclaredService(
                        IReadingEnhancement.DESCRIPTOR + "/default");
            case FEATURE_SUNLIGHT_ENHANCEMENT:
                return ServiceManager.waitForDeclaredService(
                        ISunlightEnhancement.DESCRIPTOR + "/default");
            case FEATURE_TOUCH_HOVERING:
                return ServiceManager.waitForDeclaredService(
                        IStylusMode.DESCRIPTOR + "/default");
            case FEATURE_TOUCHSCREEN_GESTURES:
                return ServiceManager.waitForDeclaredService(
                        ITouchscreenGesture.DESCRIPTOR + "/default");
        }
        return null;
    }

    /**
     * String version for preference constraints
     *
     * @hide
     */
    public boolean isSupported(String feature) {
        if (!feature.startsWith("FEATURE_")) {
            return false;
        }
        try {
            Field f = getClass().getField(feature);
            if (f != null) {
                return isSupported((int) f.get(null));
            }
        } catch (NoSuchFieldException | IllegalAccessException e) {
            Log.d(TAG, e.getMessage(), e);
        }

        return false;
    }

    @Nullable
    private Boolean getBooleanHidl(int feature) throws RemoteException {
        switch (feature) {
            case FEATURE_ADAPTIVE_BACKLIGHT: {
                IAdaptiveBacklight hal = mHidlLiveDisplay.getAdaptiveBacklight();
                return hal != null ? hal.getEnabled() : null;
            }
            case FEATURE_ANTI_FLICKER: {
                IAntiFlicker hal = mHidlLiveDisplay.getAntiFlicker();
                return hal != null ? hal.getEnabled() : null;
            }
            case FEATURE_AUTO_CONTRAST: {
                IAutoContrast hal = mHidlLiveDisplay.getAutoContrast();
                return hal != null ? hal.getEnabled() : null;
            }
            case FEATURE_COLOR_ENHANCEMENT: {
                IColorEnhancement hal = mHidlLiveDisplay.getColorEnhancement();
                return hal != null ? hal.getEnabled() : null;
            }
            case FEATURE_READING_ENHANCEMENT: {
                IReadingEnhancement hal = mHidlLiveDisplay.getReadingEnhancement();
                return hal != null ? hal.getEnabled() : null;
            }
            case FEATURE_SUNLIGHT_ENHANCEMENT: {
                ISunlightEnhancement hal = mHidlLiveDisplay.getSunlightEnhancement();
                return hal != null ? hal.getEnabled() : null;
            }
            case FEATURE_HIGH_TOUCH_POLLING_RATE: {
                IHighTouchPollingRate hal = mHidlTouch.getHighTouchPollingRate();
                return hal != null ? hal.getEnabled() : null;
            }
            case FEATURE_HIGH_TOUCH_SENSITIVITY: {
                IGloveMode hal = mHidlTouch.getGloveMode();
                return hal != null ? hal.getEnabled() : null;
            }
            case FEATURE_KEY_DISABLE: {
                IKeyDisabler hal = mHidlTouch.getKeyDisabler();
                return hal != null ? hal.getEnabled() : null;
            }
            case FEATURE_KEY_SWAP: {
                IKeySwapper hal = mHidlTouch.getKeySwapper();
                return hal != null ? hal.getEnabled() : null;
            }
            case FEATURE_TOUCH_HOVERING: {
                IStylusMode hal = mHidlTouch.getStylusMode();
                return hal != null ? hal.getEnabled() : null;
            }
            default:
                return null;
        }
    }

    private boolean setBooleanHidl(int feature, boolean enable) throws RemoteException {
        switch (feature) {
            case FEATURE_ADAPTIVE_BACKLIGHT: {
                IAdaptiveBacklight hal = mHidlLiveDisplay.getAdaptiveBacklight();
                if (hal == null) return false;
                hal.setEnabled(enable);
                return true;
            }
            case FEATURE_ANTI_FLICKER: {
                IAntiFlicker hal = mHidlLiveDisplay.getAntiFlicker();
                if (hal == null) return false;
                hal.setEnabled(enable);
                return true;
            }
            case FEATURE_AUTO_CONTRAST: {
                IAutoContrast hal = mHidlLiveDisplay.getAutoContrast();
                if (hal == null) return false;
                hal.setEnabled(enable);
                return true;
            }
            case FEATURE_COLOR_ENHANCEMENT: {
                IColorEnhancement hal = mHidlLiveDisplay.getColorEnhancement();
                if (hal == null) return false;
                hal.setEnabled(enable);
                return true;
            }
            case FEATURE_READING_ENHANCEMENT: {
                IReadingEnhancement hal = mHidlLiveDisplay.getReadingEnhancement();
                if (hal == null) return false;
                hal.setEnabled(enable);
                return true;
            }
            case FEATURE_SUNLIGHT_ENHANCEMENT: {
                ISunlightEnhancement hal = mHidlLiveDisplay.getSunlightEnhancement();
                if (hal == null) return false;
                hal.setEnabled(enable);
                return true;
            }
            case FEATURE_HIGH_TOUCH_POLLING_RATE: {
                IHighTouchPollingRate hal = mHidlTouch.getHighTouchPollingRate();
                if (hal == null) return false;
                hal.setEnabled(enable);
                return true;
            }
            case FEATURE_HIGH_TOUCH_SENSITIVITY: {
                IGloveMode hal = mHidlTouch.getGloveMode();
                if (hal == null) return false;
                hal.setEnabled(enable);
                return true;
            }
            case FEATURE_KEY_DISABLE: {
                IKeyDisabler hal = mHidlTouch.getKeyDisabler();
                if (hal == null) return false;
                hal.setEnabled(enable);
                return true;
            }
            case FEATURE_KEY_SWAP: {
                IKeySwapper hal = mHidlTouch.getKeySwapper();
                if (hal == null) return false;
                hal.setEnabled(enable);
                return true;
            }
            case FEATURE_TOUCH_HOVERING: {
                IStylusMode hal = mHidlTouch.getStylusMode();
                if (hal == null) return false;
                hal.setEnabled(enable);
                return true;
            }
            default:
                return false;
        }
    }

    private void persistBooleanFeature(int feature, boolean enable) {
        final String key;
        switch (feature) {
            case FEATURE_HIGH_TOUCH_POLLING_RATE:
                key = LineageSettings.System.HIGH_TOUCH_POLLING_RATE_ENABLE;
                break;
            case FEATURE_HIGH_TOUCH_SENSITIVITY:
                key = LineageSettings.System.HIGH_TOUCH_SENSITIVITY_ENABLE;
                break;
            case FEATURE_KEY_DISABLE:
                key = LineageSettings.System.FORCE_SHOW_NAVBAR;
                break;
            case FEATURE_KEY_SWAP:
                key = LineageSettings.System.SWAP_CAPACITIVE_KEYS;
                break;
            case FEATURE_READING_ENHANCEMENT:
                key = LineageSettings.System.DISPLAY_READING_MODE;
                break;
            case FEATURE_TOUCH_HOVERING:
                key = LineageSettings.System.FEATURE_TOUCH_HOVERING;
                break;
            default:
                return;
        }
        LineageSettings.System.putInt(mContext.getContentResolver(), key, enable ? 1 : 0);
    }

    /**
     * Determine if the given feature is enabled or disabled.
     *
     * Only used for features which have simple enable/disable controls.
     *
     * @param feature the Lineage Hardware feature to query
     *
     * @return true if the feature is enabled, false otherwise.
     */
    public boolean get(int feature) {
        if (!BOOLEAN_FEATURES.contains(feature)) {
            throw new IllegalArgumentException(feature + " is not a boolean");
        }

        IBinder b = getAIDLBinder(feature);
        try {
            if (b != null) {
                switch (feature) {
                    case FEATURE_ADAPTIVE_BACKLIGHT:
                        return IAdaptiveBacklight.Stub.asInterface(b).getEnabled();
                    case FEATURE_ANTI_FLICKER:
                        return IAntiFlicker.Stub.asInterface(b).getEnabled();
                    case FEATURE_AUTO_CONTRAST:
                        return IAutoContrast.Stub.asInterface(b).getEnabled();
                    case FEATURE_COLOR_ENHANCEMENT:
                        return IColorEnhancement.Stub.asInterface(b).getEnabled();
                    case FEATURE_HIGH_TOUCH_POLLING_RATE:
                        return IHighTouchPollingRate.Stub.asInterface(b).getEnabled();
                    case FEATURE_HIGH_TOUCH_SENSITIVITY:
                        return IGloveMode.Stub.asInterface(b).getEnabled();
                    case FEATURE_KEY_DISABLE:
                        return IKeyDisabler.Stub.asInterface(b).getEnabled();
                    case FEATURE_KEY_SWAP:
                        return IKeySwapper.Stub.asInterface(b).getEnabled();
                    case FEATURE_READING_ENHANCEMENT:
                        return IReadingEnhancement.Stub.asInterface(b).getEnabled();
                    case FEATURE_SUNLIGHT_ENHANCEMENT:
                        return ISunlightEnhancement.Stub.asInterface(b).getEnabled();
                    case FEATURE_TOUCH_HOVERING:
                        return IStylusMode.Stub.asInterface(b).getEnabled();
                }
            }
            Boolean hidlValue = getBooleanHidl(feature);
            if (hidlValue != null) {
                return hidlValue;
            }
            if (checkService()) {
                return sService.get(feature);
            }
        } catch (DeadObjectException e) {
            if (b != null) invalidateAIDLBinder(feature, b);
        } catch (Exception e) {
        }
        return false;
    }

    /**
     * Enable or disable the given feature
     *
     * Only used for features which have simple enable/disable controls.
     *
     * @param feature the Lineage Hardware feature to set
     * @param enable true to enable, false to disable
     *
     * @return true if the feature is enabled, false otherwise.
     */
    public boolean set(int feature, boolean enable) {
        if (!BOOLEAN_FEATURES.contains(feature)) {
            throw new IllegalArgumentException(feature + " is not a boolean");
        }

        IBinder b = getAIDLBinder(feature);
        try {
            if (b != null) {
                switch (feature) {
                    case FEATURE_ADAPTIVE_BACKLIGHT:
                        IAdaptiveBacklight.Stub.asInterface(b).setEnabled(enable);
                        break;
                    case FEATURE_ANTI_FLICKER:
                        IAntiFlicker.Stub.asInterface(b).setEnabled(enable);
                        break;
                    case FEATURE_AUTO_CONTRAST:
                        IAutoContrast.Stub.asInterface(b).setEnabled(enable);
                        break;
                    case FEATURE_COLOR_ENHANCEMENT:
                        IColorEnhancement.Stub.asInterface(b).setEnabled(enable);
                        break;
                    case FEATURE_HIGH_TOUCH_POLLING_RATE:
                        IHighTouchPollingRate.Stub.asInterface(b).setEnabled(enable);
                        break;
                    case FEATURE_HIGH_TOUCH_SENSITIVITY:
                        IGloveMode.Stub.asInterface(b).setEnabled(enable);
                        break;
                    case FEATURE_KEY_DISABLE:
                        IKeyDisabler.Stub.asInterface(b).setEnabled(enable);
                        break;
                    case FEATURE_KEY_SWAP:
                        IKeySwapper.Stub.asInterface(b).setEnabled(enable);
                        break;
                    case FEATURE_READING_ENHANCEMENT:
                        IReadingEnhancement.Stub.asInterface(b).setEnabled(enable);
                        break;
                    case FEATURE_SUNLIGHT_ENHANCEMENT:
                        ISunlightEnhancement.Stub.asInterface(b).setEnabled(enable);
                        break;
                    case FEATURE_TOUCH_HOVERING:
                        IStylusMode.Stub.asInterface(b).setEnabled(enable);
                        break;
                }
                persistBooleanFeature(feature, enable);
                return true;
            }
            if (setBooleanHidl(feature, enable)) {
                persistBooleanFeature(feature, enable);
                return true;
            }
            if (checkService()) {
                boolean ok = sService.set(feature, enable);
                if (ok && feature == FEATURE_READING_ENHANCEMENT) {
                    persistBooleanFeature(feature, enable);
                }
                return ok;
            }
        } catch (DeadObjectException e) {
            if (b != null) invalidateAIDLBinder(feature, b);
        } catch (Exception e) {
        }
        return false;
    }

    private int getArrayValue(int[] arr, int idx, int defaultValue) {
        if (arr == null || arr.length <= idx) {
            return defaultValue;
        }

        return arr[idx];
    }

    /**
     * @hide
     */
    public static final int COLOR_CALIBRATION_RED_INDEX = 0;
    /**
     * @hide
     */
    public static final int COLOR_CALIBRATION_GREEN_INDEX = 1;
    /**
     * @hide
     */
    public static final int COLOR_CALIBRATION_BLUE_INDEX = 2;
    /**
     * @hide
     */
    public static final int COLOR_CALIBRATION_MIN_INDEX = 3;
    /**
     * @hide
     */
    public static final int COLOR_CALIBRATION_MAX_INDEX = 4;

    private int[] getDisplayColorCalibrationArray() {
        IBinder b = getAIDLBinder(FEATURE_DISPLAY_COLOR_CALIBRATION);
        try {
            if (b != null) {
                return IDisplayColorCalibration.Stub.asInterface(b).getCalibration();
            }
            IDisplayColorCalibration hidl = mHidlLiveDisplay.getDisplayColorCalibration();
            if (hidl != null) {
                return hidl.getCalibration();
            }
            if (checkService()) {
                return sService.getDisplayColorCalibration();
            }
        } catch (DeadObjectException e) {
            if (b != null) invalidateAIDLBinder(FEATURE_DISPLAY_COLOR_CALIBRATION, b);
        } catch (RemoteException | RuntimeException e) {
        }
        return null;
    }

    /**
     * @return the current RGB calibration, where int[0] = R, int[1] = G, int[2] = B.
     */
    public int[] getDisplayColorCalibration() {
        int[] arr = getDisplayColorCalibrationArray();
        if (arr == null || arr.length < 3) {
            return null;
        }
        return Arrays.copyOf(arr, 3);
    }

    /**
     * @return The minimum value for all colors
     */
    public int getDisplayColorCalibrationMin() {
        IBinder b = getAIDLBinder(FEATURE_DISPLAY_COLOR_CALIBRATION);
        if (b != null) {
            try {
                return IDisplayColorCalibration.Stub.asInterface(b).getMinValue();
            } catch (DeadObjectException e) {
                invalidateAIDLBinder(FEATURE_DISPLAY_COLOR_CALIBRATION, b);
                return 0;
            } catch (RemoteException | RuntimeException e) {
                return 0;
            }
        }
        IDisplayColorCalibration hidl = mHidlLiveDisplay.getDisplayColorCalibration();
        if (hidl != null) {
            try {
                return hidl.getMinValue();
            } catch (RemoteException | RuntimeException e) {
                return 0;
            }
        }

        return getArrayValue(getDisplayColorCalibrationArray(), COLOR_CALIBRATION_MIN_INDEX, 0);
    }

    /**
     * @return The maximum value for all colors
     */
    public int getDisplayColorCalibrationMax() {
        IBinder b = getAIDLBinder(FEATURE_DISPLAY_COLOR_CALIBRATION);
        if (b != null) {
            try {
                return IDisplayColorCalibration.Stub.asInterface(b).getMaxValue();
            } catch (DeadObjectException e) {
                invalidateAIDLBinder(FEATURE_DISPLAY_COLOR_CALIBRATION, b);
                return 0;
            } catch (RemoteException | RuntimeException e) {
                return 0;
            }
        }
        IDisplayColorCalibration hidl = mHidlLiveDisplay.getDisplayColorCalibration();
        if (hidl != null) {
            try {
                return hidl.getMaxValue();
            } catch (RemoteException | RuntimeException e) {
                return 0;
            }
        }

        return getArrayValue(getDisplayColorCalibrationArray(), COLOR_CALIBRATION_MAX_INDEX, 0);
    }

    /**
     * Set the display color calibration to the given rgb triplet
     *
     * @param rgb RGB color calibration.  Each value must be between
     * {@link #getDisplayColorCalibrationMin()} and {@link #getDisplayColorCalibrationMax()},
     * inclusive.
     *
     * @return true on success, false otherwise.
     */
    public boolean setDisplayColorCalibration(int[] rgb) {
        IBinder b = getAIDLBinder(FEATURE_DISPLAY_COLOR_CALIBRATION);
        try {
            if (b != null) {
                IDisplayColorCalibration.Stub.asInterface(b).setCalibration(rgb);
                return true;
            }
            IDisplayColorCalibration hidl = mHidlLiveDisplay.getDisplayColorCalibration();
            if (hidl != null) {
                hidl.setCalibration(rgb);
                return true;
            }
            if (checkService()) {
                return sService.setDisplayColorCalibration(rgb);
            }
        } catch (DeadObjectException e) {
            if (b != null) invalidateAIDLBinder(FEATURE_DISPLAY_COLOR_CALIBRATION, b);
        } catch (RemoteException | RuntimeException e) {
        }
        return false;
    }

    /**
     * @return a list of available display modes on the devices
     */
    public DisplayMode[] getDisplayModes() {
        DisplayMode[] modes = null;
        IBinder b = getAIDLBinder(FEATURE_DISPLAY_MODES);
        try {
            if (b != null) {
                modes = AIDLHelper.fromAIDLModes(
                        IDisplayModes.Stub.asInterface(b).getDisplayModes());
            } else {
                IDisplayModes hidl = mHidlLiveDisplay.getDisplayModes();
                if (hidl != null) {
                    modes = AIDLHelper.fromAIDLModes(hidl.getDisplayModes());
                }
            }
        } catch (DeadObjectException e) {
            if (b != null) invalidateAIDLBinder(FEATURE_DISPLAY_MODES, b);
        } catch (RemoteException | RuntimeException e) {
        }
        if (modes == null) {
            return null;
        }
        final ArrayList<DisplayMode> remapped = new ArrayList<DisplayMode>();
        for (DisplayMode mode : modes) {
            DisplayMode r = remapDisplayMode(mode);
            if (r != null) {
                remapped.add(r);
            }
        }
        return remapped.toArray(new DisplayMode[0]);
    }

    /**
     * @return the currently active display mode
     */
    public DisplayMode getCurrentDisplayMode() {
        DisplayMode mode = null;
        IBinder b = getAIDLBinder(FEATURE_DISPLAY_MODES);
        try {
            if (b != null) {
                mode = AIDLHelper.fromAIDLMode(
                        IDisplayModes.Stub.asInterface(b).getCurrentDisplayMode());
            } else {
                IDisplayModes hidl = mHidlLiveDisplay.getDisplayModes();
                if (hidl != null) {
                    mode = AIDLHelper.fromAIDLMode(hidl.getCurrentDisplayMode());
                }
            }
        } catch (DeadObjectException e) {
            if (b != null) invalidateAIDLBinder(FEATURE_DISPLAY_MODES, b);
        } catch (RemoteException | RuntimeException e) {
        }
        return mode != null ? remapDisplayMode(mode) : null;
    }

    /**
     * @return the default display mode to be set on boot
     */
    public DisplayMode getDefaultDisplayMode() {
        DisplayMode mode = null;
        IBinder b = getAIDLBinder(FEATURE_DISPLAY_MODES);
        try {
            if (b != null) {
                mode = AIDLHelper.fromAIDLMode(
                        IDisplayModes.Stub.asInterface(b).getDefaultDisplayMode());
            } else {
                IDisplayModes hidl = mHidlLiveDisplay.getDisplayModes();
                if (hidl != null) {
                    mode = AIDLHelper.fromAIDLMode(hidl.getDefaultDisplayMode());
                }
            }
        } catch (DeadObjectException e) {
            if (b != null) invalidateAIDLBinder(FEATURE_DISPLAY_MODES, b);
        } catch (RemoteException | RuntimeException e) {
        }
        return mode != null ? remapDisplayMode(mode) : null;
    }

    /**
     * @return true if setting the mode was successful
     */
    public boolean setDisplayMode(DisplayMode mode, boolean makeDefault) {
        if (mode == null) return false;
        IBinder b = getAIDLBinder(FEATURE_DISPLAY_MODES);
        try {
            if (b != null) {
                IDisplayModes.Stub.asInterface(b).setDisplayMode(mode.id, makeDefault);
                return true;
            }
            IDisplayModes hidl = mHidlLiveDisplay.getDisplayModes();
            if (hidl != null) {
                hidl.setDisplayMode(mode.id, makeDefault);
                return true;
            }
        } catch (DeadObjectException e) {
            if (b != null) invalidateAIDLBinder(FEATURE_DISPLAY_MODES, b);
        } catch (RemoteException | RuntimeException e) {
        }
        return false;
    }

    private DisplayMode remapDisplayMode(DisplayMode in) {
        if (in == null) {
            return null;
        }
        if (mDisplayModeMappings.containsKey(in.name)) {
            return new DisplayMode(in.id, mDisplayModeMappings.get(in.name));
        }
        if (!mFilterDisplayModes) {
            return in;
        }
        return null;
    }

    /**
     * @return the available range for color temperature adjustments
     */
    public Range<Integer> getColorBalanceRange() {
        IBinder b = getAIDLBinder(FEATURE_COLOR_BALANCE);
        try {
            if (b != null) {
                return AIDLHelper.fromAIDLRange(
                        IColorBalance.Stub.asInterface(b).getColorBalanceRange());
            }
            IColorBalance hidl = mHidlLiveDisplay.getColorBalance();
            if (hidl != null) {
                return AIDLHelper.fromAIDLRange(hidl.getColorBalanceRange());
            }
        } catch (DeadObjectException e) {
            if (b != null) invalidateAIDLBinder(FEATURE_COLOR_BALANCE, b);
        } catch (RemoteException | RuntimeException e) {
        }
        return new Range<Integer>(0, 0);
    }

    /**
     * @return the current color balance value
     */
    public int getColorBalance() {
        IBinder b = getAIDLBinder(FEATURE_COLOR_BALANCE);
        try {
            if (b != null) {
                return IColorBalance.Stub.asInterface(b).getColorBalance();
            }
            IColorBalance hidl = mHidlLiveDisplay.getColorBalance();
            if (hidl != null) {
                return hidl.getColorBalance();
            }
        } catch (DeadObjectException e) {
            if (b != null) invalidateAIDLBinder(FEATURE_COLOR_BALANCE, b);
        } catch (RemoteException | RuntimeException e) {
        }
        return 0;
    }

    /**
     * Sets the desired color balance. Must fall within the range obtained from
     * getColorBalanceRange()
     *
     * @param value
     * @return true if success
     */
    public boolean setColorBalance(int value) {
        IBinder b = getAIDLBinder(FEATURE_COLOR_BALANCE);
        try {
            if (b != null) {
                IColorBalance.Stub.asInterface(b).setColorBalance(value);
                return true;
            }
            IColorBalance hidl = mHidlLiveDisplay.getColorBalance();
            if (hidl != null) {
                hidl.setColorBalance(value);
                return true;
            }
        } catch (DeadObjectException e) {
            if (b != null) invalidateAIDLBinder(FEATURE_COLOR_BALANCE, b);
        } catch (RemoteException | RuntimeException e) {
        }
        return false;
    }

    /**
     * Gets the current picture adjustment values
     *
     * @return HSIC object with current settings
     */
    public HSIC getPictureAdjustment() {
        IBinder b = getAIDLBinder(FEATURE_PICTURE_ADJUSTMENT);
        try {
            if (b != null) {
                return AIDLHelper.fromAIDLHSIC(
                        IPictureAdjustment.Stub.asInterface(b).getPictureAdjustment());
            }
            IPictureAdjustment hidl = mHidlLiveDisplay.getPictureAdjustment();
            if (hidl != null) {
                return AIDLHelper.fromAIDLHSIC(hidl.getPictureAdjustment());
            }
        } catch (DeadObjectException e) {
            if (b != null) invalidateAIDLBinder(FEATURE_PICTURE_ADJUSTMENT, b);
        } catch (RemoteException | RuntimeException e) {
        }
        return null;
    }

    /**
     * Gets the default picture adjustment for the current mode
     *
     * @return HSIC object with default settings
     */
    public HSIC getDefaultPictureAdjustment() {
        IBinder b = getAIDLBinder(FEATURE_PICTURE_ADJUSTMENT);
        try {
            if (b != null) {
                return AIDLHelper.fromAIDLHSIC(
                        IPictureAdjustment.Stub.asInterface(b).getDefaultPictureAdjustment());
            }
            IPictureAdjustment hidl = mHidlLiveDisplay.getPictureAdjustment();
            if (hidl != null) {
                return AIDLHelper.fromAIDLHSIC(hidl.getDefaultPictureAdjustment());
            }
        } catch (DeadObjectException e) {
            if (b != null) invalidateAIDLBinder(FEATURE_PICTURE_ADJUSTMENT, b);
        } catch (RemoteException | RuntimeException e) {
        }
        return null;
    }

    /**
     * Sets the desired hue/saturation/intensity/contrast
     *
     * @param hsic
     * @return true if success
     */
    public boolean setPictureAdjustment(final HSIC hsic) {
        if (hsic == null) return false;
        IBinder b = getAIDLBinder(FEATURE_PICTURE_ADJUSTMENT);
        try {
            if (b != null) {
                IPictureAdjustment.Stub.asInterface(b)
                        .setPictureAdjustment(AIDLHelper.toAIDLHSIC(hsic));
                return true;
            }
            IPictureAdjustment hidl = mHidlLiveDisplay.getPictureAdjustment();
            if (hidl != null) {
                hidl.setPictureAdjustment(AIDLHelper.toAIDLHSIC(hsic));
                return true;
            }
        } catch (DeadObjectException e) {
            if (b != null) invalidateAIDLBinder(FEATURE_PICTURE_ADJUSTMENT, b);
        } catch (RemoteException | RuntimeException e) {
        }
        return false;
    }

    /**
     * Get a list of ranges valid for picture adjustment.
     *
     * @return range list
     */
    public List<Range<Float>> getPictureAdjustmentRanges() {
        IBinder b = getAIDLBinder(FEATURE_PICTURE_ADJUSTMENT);
        try {
            IPictureAdjustment pictureAdjustment = b != null
                    ? IPictureAdjustment.Stub.asInterface(b)
                    : mHidlLiveDisplay.getPictureAdjustment();
            if (pictureAdjustment != null) {
                return Arrays.asList(
                        AIDLHelper.fromAIDLRange(pictureAdjustment.getHueRange()),
                        AIDLHelper.fromAIDLRange(pictureAdjustment.getSaturationRange()),
                        AIDLHelper.fromAIDLRange(pictureAdjustment.getIntensityRange()),
                        AIDLHelper.fromAIDLRange(pictureAdjustment.getContrastRange()),
                        AIDLHelper.fromAIDLRange(pictureAdjustment.getSaturationThresholdRange()));
            }
        } catch (DeadObjectException e) {
            if (b != null) invalidateAIDLBinder(FEATURE_PICTURE_ADJUSTMENT, b);
        } catch (RemoteException | RuntimeException e) {
        }
        return null;
    }

    /**
     * @return a list of available touchscreen gestures on the devices
     */
    public TouchscreenGesture[] getTouchscreenGestures() {
        IBinder b = getAIDLBinder(FEATURE_TOUCHSCREEN_GESTURES);
        try {
            ITouchscreenGesture hal = b != null
                    ? ITouchscreenGesture.Stub.asInterface(b)
                    : mHidlTouch.getTouchscreenGesture();
            if (hal != null) {
                return AIDLHelper.fromAIDLGestures(hal.getSupportedGestures());
            }
        } catch (DeadObjectException e) {
            if (b != null) invalidateAIDLBinder(FEATURE_TOUCHSCREEN_GESTURES, b);
        } catch (Exception e) {
        }
        return null;
    }

    /**
     * @return true if setting the activation status was successful
     */
    public boolean setTouchscreenGestureEnabled(
            TouchscreenGesture gesture, boolean state) {
        if (gesture == null) return false;
        IBinder b = getAIDLBinder(FEATURE_TOUCHSCREEN_GESTURES);
        try {
            ITouchscreenGesture hal = b != null
                    ? ITouchscreenGesture.Stub.asInterface(b)
                    : mHidlTouch.getTouchscreenGesture();
            if (hal != null) {
                hal.setGestureEnabled(AIDLHelper.toAIDLGesture(gesture), state);
                LineageSettings.System.putInt(mContext.getContentResolver(),
                        LineageSettings.System.TOUCHSCREEN_GESTURE_PREFIX + gesture.id,
                        state ? 1 : 0);
                return true;
            }
        } catch (DeadObjectException e) {
            if (b != null) invalidateAIDLBinder(FEATURE_TOUCHSCREEN_GESTURES, b);
        } catch (Exception e) {
        }
        return false;
    }

    /**
     * @return true if service is valid
     */
    private boolean checkService() {
        sService = getService();
        if (sService == null) {
            Log.w(TAG, "not connected to LineageHardwareManagerService");
            return false;
        }
        return true;
    }

}

