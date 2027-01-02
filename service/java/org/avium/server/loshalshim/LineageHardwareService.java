/*
 * SPDX-FileCopyrightText: 2015-2016 The CyanogenMod Project
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-FileCopyrightText: 2026 The AviumUI Project
 * SPDX-License-Identifier: Apache-2.0
 */
package org.avium.server.loshalshim;

import static com.android.server.display.color.DisplayTransformManager.LEVEL_COLOR_MATRIX_GRAYSCALE;
import static com.android.server.display.color.DisplayTransformManager.LEVEL_COLOR_MATRIX_NIGHT_DISPLAY;

import android.Manifest;
import android.app.ActivityManager;
import android.app.IUserSwitchObserver;
import android.content.Context;
import android.hardware.display.ColorDisplayManager;
import android.os.IBinder;
import android.os.IRemoteCallback;
import android.os.RemoteException;
import android.os.UserHandle;
import android.util.Log;

import com.android.server.LocalServices;
import com.android.server.display.color.DisplayTransformManager;

import org.avium.internal.loshalshim.LosHalShimSettingsInternal;
import org.avium.loshalshim.app.LineageContextConstants;
import org.avium.loshalshim.hardware.ILineageHardwareService;
import org.avium.loshalshim.hardware.LineageHardwareManager;
import org.avium.loshalshim.hardware.TouchscreenGesture;
import org.avium.loshalshim.internal.hal.LosHalShimResources;
import org.avium.loshalshim.providers.LineageSettings;
import org.avium.server.loshalshim.common.LosHalShimSettingsStore;
import org.avium.server.loshalshim.touch.TouchscreenGestureKeyHandler;

import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.Arrays;

/** @hide */
public class LineageHardwareService extends LineageSystemService {

    private static final String TAG = LineageHardwareService.class.getSimpleName();

    private final Context mContext;
    private final LineageHardwareInterface mLineageHwImpl;
    private TouchscreenGestureKeyHandler mGestureKeyHandler;

    private final IUserSwitchObserver mUserSwitchObserver = new IUserSwitchObserver.Stub() {
        @Override
        public void onBeforeUserSwitching(int newUserId, IRemoteCallback reply)
                throws RemoteException {
            if (reply != null) {
                reply.sendResult(null);
            }
        }

        @Override
        public void onUserSwitching(int newUserId, IRemoteCallback reply)
                throws RemoteException {
            if (reply != null) {
                reply.sendResult(null);
            }
        }

        @Override
        public void onUserSwitchComplete(int newUserId) {
            restorePersistedHardwareFeatures();
            if (mGestureKeyHandler != null) {
                mGestureKeyHandler.onUserSwitched();
            }
        }

        @Override
        public void onForegroundProfileSwitch(int newProfileId) {
        }

        @Override
        public void onLockedBootComplete(int newUserId) {
        }
    };

    private interface LineageHardwareInterface {
        int getSupportedFeatures();
        boolean get(int feature);
        boolean set(int feature, boolean enable);

        int[] getDisplayColorCalibration();
        boolean setDisplayColorCalibration(int[] rgb);
    }

    private class LegacyLineageHardware implements LineageHardwareInterface {

        private final int MIN = 0;
        private final int MAX = 255;

        private final float[] MATRIX_GRAYSCALE = {
            .2126f, .2126f, .2126f, 0,
            .7152f, .7152f, .7152f, 0,
            .0722f, .0722f, .0722f, 0,
                 0,      0,      0, 1
        };

        private final int LEVEL_COLOR_MATRIX_CALIB = LEVEL_COLOR_MATRIX_NIGHT_DISPLAY + 1;
        private final int LEVEL_COLOR_MATRIX_READING = LEVEL_COLOR_MATRIX_GRAYSCALE + 1;

        private final boolean mAcceleratedTransform;
        private DisplayTransformManager mDTMService;

        private final int[] mCurColors = { MAX, MAX, MAX };
        private boolean mReadingEnhancementEnabled;

        private int mSupportedFeatures = 0;

        public LegacyLineageHardware() {
            mAcceleratedTransform = ColorDisplayManager.isColorTransformAccelerated(mContext);
            if (mAcceleratedTransform) {
                mDTMService = LocalServices.getService(DisplayTransformManager.class);
                mSupportedFeatures |= LineageHardwareManager.FEATURE_DISPLAY_COLOR_CALIBRATION;
                mSupportedFeatures |= LineageHardwareManager.FEATURE_READING_ENHANCEMENT;
            }
        }

        public int getSupportedFeatures() {
            return mSupportedFeatures;
        }

        public synchronized boolean get(int feature) {
            switch (feature) {
                case LineageHardwareManager.FEATURE_READING_ENHANCEMENT:
                    if (mAcceleratedTransform) {
                        return mReadingEnhancementEnabled;
                    }
                    break;
                default:
                    Log.e(TAG, "feature " + feature + " is not a boolean feature");
                    break;
            }
            return false;
        }

        public synchronized boolean set(int feature, boolean enable) {
            switch (feature) {
                case LineageHardwareManager.FEATURE_READING_ENHANCEMENT:
                    if (mAcceleratedTransform) {
                        if (mDTMService == null) {
                            mDTMService = LocalServices.getService(DisplayTransformManager.class);
                        }
                        if (mDTMService == null) {
                            return false;
                        }
                        mReadingEnhancementEnabled = enable;
                        mDTMService.setColorMatrix(LEVEL_COLOR_MATRIX_READING,
                                enable ? MATRIX_GRAYSCALE : null);
                        return true;
                    }
                    break;
                default:
                    Log.e(TAG, "feature " + feature + " is not a boolean feature");
                    break;
            }
            return false;
        }

        private float[] rgbToMatrix(int[] rgb) {
            float[] mat = new float[16];
            for (int i = 0; i < 3; i++) {
                mat[i * 5] = (float) rgb[i] / (float) MAX;
            }
            mat[15] = 1.0f;
            return mat;
        }

        public synchronized int[] getDisplayColorCalibration() {
            if (!mAcceleratedTransform) {
                return null;
            }
            int[] currentCalibration = new int[5];
            currentCalibration[LineageHardwareManager.COLOR_CALIBRATION_RED_INDEX] = mCurColors[0];
            currentCalibration[LineageHardwareManager.COLOR_CALIBRATION_GREEN_INDEX] = mCurColors[1];
            currentCalibration[LineageHardwareManager.COLOR_CALIBRATION_BLUE_INDEX] = mCurColors[2];
            currentCalibration[LineageHardwareManager.COLOR_CALIBRATION_MIN_INDEX] = MIN;
            currentCalibration[LineageHardwareManager.COLOR_CALIBRATION_MAX_INDEX] = MAX;
            return currentCalibration;
        }

        public synchronized boolean setDisplayColorCalibration(int[] rgb) {
            if (!mAcceleratedTransform || rgb == null || rgb.length < 3) {
                return false;
            }
            if (mDTMService == null) {
                mDTMService = LocalServices.getService(DisplayTransformManager.class);
            }
            if (mDTMService == null) {
                return false;
            }
            boolean isNeutral = true;
            for (int i = 0; i < 3; i++) {
                int v = Math.max(MIN, Math.min(MAX, rgb[i]));
                mCurColors[i] = v;
                if (v != MAX) {
                    isNeutral = false;
                }
            }
            mDTMService.setColorMatrix(LEVEL_COLOR_MATRIX_CALIB,
                    isNeutral ? null : rgbToMatrix(mCurColors));
            return true;
        }
    }

    private LineageHardwareInterface getImpl(Context context) {
        return new LegacyLineageHardware();
    }

    public LineageHardwareService(Context context) {
        super(context);
        mContext = context;
        mLineageHwImpl = getImpl(context);
    }

    @Override
    public String getFeatureDeclaration() {
        return LineageContextConstants.Features.HARDWARE_ABSTRACTION;
    }

    @Override
    public void onBootPhase(int phase) {
        if (phase == PHASE_BOOT_COMPLETED) {
            restorePersistedHardwareFeatures();
            mGestureKeyHandler = new TouchscreenGestureKeyHandler(mContext);
            mGestureKeyHandler.start();
            try {
                ActivityManager.getService().registerUserSwitchObserver(mUserSwitchObserver, TAG);
            } catch (RemoteException e) {
                Log.w(TAG, "Unable to register user switch observer", e);
            }
        }
    }

    private void restorePersistedHardwareFeatures() {
        try {
            final LineageHardwareManager hw = LineageHardwareManager.getInstance(mContext);
            restoreBooleanFeature(hw, LineageHardwareManager.FEATURE_HIGH_TOUCH_POLLING_RATE,
                    LineageSettings.System.HIGH_TOUCH_POLLING_RATE_ENABLE);
            restoreBooleanFeature(hw, LineageHardwareManager.FEATURE_HIGH_TOUCH_SENSITIVITY,
                    LineageSettings.System.HIGH_TOUCH_SENSITIVITY_ENABLE);
            restoreBooleanFeature(hw, LineageHardwareManager.FEATURE_TOUCH_HOVERING,
                    LineageSettings.System.FEATURE_TOUCH_HOVERING);
            restoreBooleanFeature(hw, LineageHardwareManager.FEATURE_KEY_DISABLE,
                    LineageSettings.System.FORCE_SHOW_NAVBAR);
            restoreBooleanFeature(hw, LineageHardwareManager.FEATURE_KEY_SWAP,
                    LineageSettings.System.SWAP_CAPACITIVE_KEYS);
            restoreBooleanFeature(hw, LineageHardwareManager.FEATURE_READING_ENHANCEMENT,
                    LineageSettings.System.DISPLAY_READING_MODE);
            if (hw.isSupported(LineageHardwareManager.FEATURE_TOUCHSCREEN_GESTURES)) {
                final TouchscreenGesture[] gestures = hw.getTouchscreenGestures();
                if (gestures != null) {
                    for (TouchscreenGesture gesture : gestures) {
                        if (gesture == null) continue;
                        String saved = LosHalShimSettingsStore.getString(
                                LineageSettings.System.TOUCHSCREEN_GESTURE_PREFIX + gesture.id,
                                UserHandle.USER_CURRENT);
                        if (saved != null) {
                            hw.setTouchscreenGestureEnabled(gesture, "1".equals(saved));
                        }
                    }
                }
            }
        } catch (Throwable t) {
            Log.w(TAG, "Failed restoring persisted hardware HAL states", t);
        }
    }

    private void restoreBooleanFeature(LineageHardwareManager hw, int feature, String key) {
        if (!hw.isSupported(feature)) return;
        String saved = LosHalShimSettingsStore.getString(key, UserHandle.USER_CURRENT);
        if (saved != null) {
            boolean enabled = "1".equals(saved);
            if (hw.get(feature) != enabled) {
                hw.set(feature, enabled);
            }
        }
    }

    private final LosHalShimSettingsInternal mLocalSettingsService =
            new LosHalShimSettingsInternal() {
                @Override
                public String getString(String key, int userId) {
                    return LosHalShimSettingsStore.getString(key, userId);
                }

                @Override
                public int getInt(String key, int def, int userId) {
                    return LosHalShimSettingsStore.getInt(key, def, userId);
                }

                @Override
                public float getFloat(String key, float def, int userId) {
                    return LosHalShimSettingsStore.getFloat(key, def, userId);
                }

                @Override
                public void registerListener(Listener listener) {
                    LosHalShimSettingsStore.registerInternalListener(listener);
                }

                @Override
                public void unregisterListener(Listener listener) {
                    LosHalShimSettingsStore.unregisterInternalListener(listener);
                }
            };

    @Override
    public void onStart() {
        publishLocalService(LosHalShimSettingsInternal.class, mLocalSettingsService);
        publishBinderService(LineageContextConstants.LINEAGE_HARDWARE_SERVICE, mService);
    }

    private final IBinder mService = new ILineageHardwareService.Stub() {

        private boolean isSupported(int feature) {
            return (mLineageHwImpl.getSupportedFeatures() & feature) == feature;
        }

        @Override
        public int getSupportedFeatures() {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            mContext.enforceCallingOrSelfPermission(
                    org.avium.loshalshim.Manifest.permission.HARDWARE_ABSTRACTION_ACCESS, null);
            return mLineageHwImpl.getSupportedFeatures();
        }

        @Override
        public boolean get(int feature) {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            mContext.enforceCallingOrSelfPermission(
                    org.avium.loshalshim.Manifest.permission.HARDWARE_ABSTRACTION_ACCESS, null);
            if (!isSupported(feature)) {
                Log.e(TAG, "feature " + feature + " is not supported");
                return false;
            }
            return mLineageHwImpl.get(feature);
        }

        @Override
        public boolean set(int feature, boolean enable) {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            mContext.enforceCallingOrSelfPermission(
                    org.avium.loshalshim.Manifest.permission.HARDWARE_ABSTRACTION_ACCESS, null);
            if (!isSupported(feature)) {
                Log.e(TAG, "feature " + feature + " is not supported");
                return false;
            }
            return mLineageHwImpl.set(feature, enable);
        }

        @Override
        public int[] getDisplayColorCalibration() {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            mContext.enforceCallingOrSelfPermission(
                    org.avium.loshalshim.Manifest.permission.HARDWARE_ABSTRACTION_ACCESS, null);
            if (!isSupported(LineageHardwareManager.FEATURE_DISPLAY_COLOR_CALIBRATION)) {
                Log.e(TAG, "Display color calibration is not supported");
                return null;
            }
            return mLineageHwImpl.getDisplayColorCalibration();
        }

        @Override
        public boolean setDisplayColorCalibration(int[] rgb) {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            mContext.enforceCallingOrSelfPermission(
                    org.avium.loshalshim.Manifest.permission.HARDWARE_ABSTRACTION_ACCESS, null);
            if (!isSupported(LineageHardwareManager.FEATURE_DISPLAY_COLOR_CALIBRATION)) {
                Log.e(TAG, "Display color calibration is not supported");
                return false;
            }
            if (rgb == null || rgb.length < 3) {
                Log.e(TAG, "Invalid color calibration");
                return false;
            }
            return mLineageHwImpl.setDisplayColorCalibration(rgb);
        }

        @Override
        public String getSetting(String key, int userId) {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            return LosHalShimSettingsStore.getString(key, userId);
        }

        @Override
        public boolean putSetting(String key, String value, int userId) {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            return LosHalShimSettingsStore.putString(key, value, userId);
        }

        @Override
        protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
            mContext.enforceCallingOrSelfPermission(Manifest.permission.DUMP, TAG);
            pw.println("LosHalShim Hardware service status:");
            pw.println("  Legacy supported features: 0x"
                    + Integer.toHexString(mLineageHwImpl.getSupportedFeatures()));
            pw.println("  Reading enhancement: "
                    + mLineageHwImpl.get(LineageHardwareManager.FEATURE_READING_ENHANCEMENT));
            pw.println("  Display color calibration: "
                    + Arrays.toString(mLineageHwImpl.getDisplayColorCalibration()));
        }
    };
}
