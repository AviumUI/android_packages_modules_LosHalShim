/*
 * SPDX-FileCopyrightText: 2016 The CyanogenMod project
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-FileCopyrightText: 2026 The AviumUI Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.server.loshalshim.touch;

import android.app.ActivityManager;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.PowerManager;
import android.os.SystemClock;
import android.os.UserHandle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.MediaStore;
import android.util.Log;
import android.util.SparseIntArray;
import android.view.KeyEvent;

import com.android.server.LocalServices;
import com.android.server.policy.LosHalShimKeyHandlerInternal;

import org.avium.loshalshim.hardware.LineageHardwareManager;
import org.avium.loshalshim.hardware.TouchscreenGesture;
import org.avium.loshalshim.providers.LineageSettings;
import org.avium.server.loshalshim.common.LosHalShimSettingsStore;

import java.util.List;

/**
 * Handles off-screen vendor touchscreen gesture keycodes inside {@code system_server},
 * mapping each gesture keycode to its configured action stored in
 * {@link LosHalShimSettingsStore}.
 */
public final class TouchscreenGestureKeyHandler implements LosHalShimKeyHandlerInternal {
    private static final String TAG = "LosHalShimKeyHandler";

    public static final int ACTION_NONE = 0;
    public static final int ACTION_FLASHLIGHT = 1;
    public static final int ACTION_CAMERA = 2;
    public static final int ACTION_BROWSER = 3;
    public static final int ACTION_DIALER = 4;
    public static final int ACTION_EMAIL = 5;
    public static final int ACTION_MESSAGES = 6;
    public static final int ACTION_PLAY_PAUSE = 7;
    public static final int ACTION_PREVIOUS_TRACK = 8;
    public static final int ACTION_NEXT_TRACK = 9;
    public static final int ACTION_VOLUME_DOWN = 10;
    public static final int ACTION_VOLUME_UP = 11;
    public static final int ACTION_AMBIENT_DISPLAY = 12;
    public static final int ACTION_WAKE_UP = 13;

    private static final int GESTURE_WAKELOCK_DURATION_MS = 3000;
    private static final int PROXIMITY_CHECK_TIMEOUT_MS = 200;
    private static final String PULSE_ACTION = "com.android.systemui.doze.pulse";

    private final Context mContext;
    private final PowerManager mPowerManager;
    private final PowerManager.WakeLock mGestureWakeLock;
    private final AudioManager mAudioManager;
    private final CameraManager mCameraManager;
    private final Vibrator mVibrator;
    private final SensorManager mSensorManager;
    private final Sensor mProximitySensor;
    private HandlerThread mHandlerThread;
    private Handler mHandler;
    private final SparseIntArray mKeycodeToAction = new SparseIntArray();

    private String mRearCameraId;
    private boolean mTorchEnabled;
    private boolean mRegistered;
    private TouchscreenGesture[] mGestures;

    private final CameraManager.TorchCallback mTorchCallback = new CameraManager.TorchCallback() {
        @Override
        public void onTorchModeChanged(String cameraId, boolean enabled) {
            if (cameraId != null && cameraId.equals(mRearCameraId)) {
                mTorchEnabled = enabled;
            }
        }

        @Override
        public void onTorchModeUnavailable(String cameraId) {
            if (cameraId != null && cameraId.equals(mRearCameraId)) {
                mTorchEnabled = false;
            }
        }
    };

    public TouchscreenGestureKeyHandler(Context context) {
        mContext = context;
        mPowerManager = context.getSystemService(PowerManager.class);
        mGestureWakeLock = mPowerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, TAG);
        mAudioManager = context.getSystemService(AudioManager.class);
        mCameraManager = context.getSystemService(CameraManager.class);
        mVibrator = context.getSystemService(Vibrator.class);
        mSensorManager = context.getSystemService(SensorManager.class);
        mProximitySensor = mSensorManager != null
                ? mSensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY) : null;
    }

    public void start() {
        final LineageHardwareManager hw = LineageHardwareManager.getInstance(mContext);
        if (!hw.isSupported(LineageHardwareManager.FEATURE_TOUCHSCREEN_GESTURES)) {
            return;
        }
        final TouchscreenGesture[] gestures = hw.getTouchscreenGestures();
        if (gestures == null || gestures.length == 0) {
            return;
        }

        if (mHandler == null) {
            mHandlerThread = new HandlerThread(TAG);
            mHandlerThread.start();
            mHandler = new Handler(mHandlerThread.getLooper());
        }

        mGestures = gestures;
        findRearCamera();
        reloadMapping(gestures);

        android.net.Uri[] uris = new android.net.Uri[gestures.length * 2];
        for (int i = 0; i < gestures.length; i++) {
            uris[i * 2] = LineageSettings.System.getUriFor(
                    LineageSettings.System.TOUCHSCREEN_GESTURE_ACTION_PREFIX + gestures[i].id);
            uris[i * 2 + 1] = LineageSettings.System.getUriFor(
                    LineageSettings.System.TOUCHSCREEN_GESTURE_PREFIX + gestures[i].id);
        }
        LosHalShimSettingsStore.registerListener(mHandler, uri -> reloadMapping(gestures), uris);

        if (!mRegistered) {
            LocalServices.addService(LosHalShimKeyHandlerInternal.class, this);
            mRegistered = true;
            Log.i(TAG, "Registered off-screen touchscreen gesture handler ("
                    + gestures.length + " gestures)");
        }
    }

    private void findRearCamera() {
        if (mCameraManager == null) return;
        try {
            for (String id : mCameraManager.getCameraIdList()) {
                CameraCharacteristics c = mCameraManager.getCameraCharacteristics(id);
                Integer facing = c.get(CameraCharacteristics.LENS_FACING);
                Boolean flash = c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                if (facing != null && facing == CameraCharacteristics.LENS_FACING_BACK
                        && Boolean.TRUE.equals(flash)) {
                    mRearCameraId = id;
                    mCameraManager.registerTorchCallback(mTorchCallback, mHandler);
                    break;
                }
            }
        } catch (CameraAccessException e) {
            Log.w(TAG, "Failed probing rear camera for torch gesture", e);
        }
    }

    public void onUserSwitched() {
        final TouchscreenGesture[] gestures = mGestures;
        if (mHandler != null && gestures != null) {
            mHandler.post(() -> reloadMapping(gestures));
        }
    }

    private void reloadMapping(TouchscreenGesture[] gestures) {
        synchronized (mKeycodeToAction) {
            mKeycodeToAction.clear();
            for (TouchscreenGesture g : gestures) {
                if (g == null) continue;
                String enabled = LosHalShimSettingsStore.getString(
                        LineageSettings.System.TOUCHSCREEN_GESTURE_PREFIX + g.id,
                        UserHandle.USER_CURRENT);
                if ("0".equals(enabled)) {
                    continue;
                }
                String val = LosHalShimSettingsStore.getString(
                        LineageSettings.System.TOUCHSCREEN_GESTURE_ACTION_PREFIX + g.id,
                        UserHandle.USER_CURRENT);
                int action = ACTION_NONE;
                if (val != null) {
                    try {
                        action = Integer.parseInt(val);
                    } catch (NumberFormatException ignored) {
                    }
                }
                if (action != ACTION_NONE) {
                    mKeycodeToAction.put(g.keycode, action);
                }
            }
        }
    }

    @Override
    public boolean handleKeyEvent(KeyEvent event) {
        try {
            return handleKeyEventInternal(event);
        } catch (Throwable t) {
            Log.w(TAG, "Error handling touchscreen gesture key event", t);
            return false;
        }
    }

    private boolean handleKeyEventInternal(KeyEvent event) {
        if (event == null) return false;
        if (event.getAction() != KeyEvent.ACTION_UP) {
            final int scanAction;
            synchronized (mKeycodeToAction) {
                scanAction = mKeycodeToAction.get(event.getScanCode(), ACTION_NONE);
            }
            return scanAction != ACTION_NONE;
        }
        final int action;
        synchronized (mKeycodeToAction) {
            action = mKeycodeToAction.get(event.getScanCode(), ACTION_NONE);
        }
        if (action == ACTION_NONE) {
            return false;
        }

        mGestureWakeLock.acquire(GESTURE_WAKELOCK_DURATION_MS);
        if (mProximitySensor != null && mSensorManager != null) {
            checkProximityAndDispatch(action);
        } else {
            mHandler.post(() -> dispatchAction(action));
        }
        return true;
    }

    private void checkProximityAndDispatch(int action) {
        final boolean[] handled = {false};
        final SensorEventListener listener = new SensorEventListener() {
            @Override
            public void onSensorChanged(SensorEvent event) {
                if (handled[0]) return;
                handled[0] = true;
                mSensorManager.unregisterListener(this);
                boolean isNear = event.values.length > 0
                        && event.values[0] < mProximitySensor.getMaximumRange();
                if (!isNear) {
                    dispatchAction(action);
                }
            }

            @Override
            public void onAccuracyChanged(Sensor sensor, int accuracy) {
            }
        };
        mSensorManager.registerListener(listener, mProximitySensor,
                SensorManager.SENSOR_DELAY_FASTEST, mHandler);
        mHandler.postDelayed(() -> {
            if (!handled[0]) {
                handled[0] = true;
                mSensorManager.unregisterListener(listener);
                dispatchAction(action);
            }
        }, PROXIMITY_CHECK_TIMEOUT_MS);
    }

    private void dispatchAction(int action) {
        try {
            dispatchActionInternal(action);
        } catch (Throwable t) {
            Log.w(TAG, "Error dispatching touchscreen gesture action " + action, t);
        }
    }

    private void dispatchActionInternal(int action) {
        doHapticFeedback();
        switch (action) {
            case ACTION_FLASHLIGHT:
                toggleFlashlight();
                break;
            case ACTION_CAMERA:
                wakeAndStartActivity(new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA_SECURE));
                break;
            case ACTION_BROWSER:
                wakeAndStartCategory(Intent.CATEGORY_APP_BROWSER);
                break;
            case ACTION_DIALER:
                wakeAndStartActivity(new Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", "", null)));
                break;
            case ACTION_EMAIL:
                wakeAndStartCategory(Intent.CATEGORY_APP_EMAIL);
                break;
            case ACTION_MESSAGES:
                wakeAndStartCategory(Intent.CATEGORY_APP_MESSAGING);
                break;
            case ACTION_PLAY_PAUSE:
                dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE);
                break;
            case ACTION_PREVIOUS_TRACK:
                dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS);
                break;
            case ACTION_NEXT_TRACK:
                dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT);
                break;
            case ACTION_VOLUME_DOWN:
                if (mAudioManager != null) {
                    mAudioManager.adjustSuggestedStreamVolume(
                            AudioManager.ADJUST_LOWER, AudioManager.USE_DEFAULT_STREAM_TYPE, 0);
                }
                break;
            case ACTION_VOLUME_UP:
                if (mAudioManager != null) {
                    mAudioManager.adjustSuggestedStreamVolume(
                            AudioManager.ADJUST_RAISE, AudioManager.USE_DEFAULT_STREAM_TYPE, 0);
                }
                break;
            case ACTION_AMBIENT_DISPLAY:
                mContext.sendBroadcastAsUser(new Intent(PULSE_ACTION), UserHandle.CURRENT);
                break;
            case ACTION_WAKE_UP:
                mPowerManager.wakeUp(SystemClock.uptimeMillis(),
                        PowerManager.WAKE_REASON_GESTURE, TAG);
                break;
            default:
                break;
        }
    }

    private void toggleFlashlight() {
        if (mCameraManager == null) return;
        if (mRearCameraId == null) {
            findRearCamera();
        }
        if (mRearCameraId == null) return;
        try {
            mCameraManager.setTorchMode(mRearCameraId, !mTorchEnabled);
        } catch (CameraAccessException e) {
            Log.w(TAG, "Failed toggling torch", e);
        }
    }

    private void dispatchMediaKey(int keyCode) {
        if (mAudioManager == null) return;
        long now = SystemClock.uptimeMillis();
        mAudioManager.dispatchMediaKeyEvent(new KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0));
        mAudioManager.dispatchMediaKeyEvent(new KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0));
    }

    private void wakeAndStartCategory(String category) {
        Intent intent = new Intent(Intent.ACTION_MAIN);
        intent.addCategory(category);
        PackageManager pm = mContext.getPackageManager();
        List<ResolveInfo> list = pm.queryIntentActivitiesAsUser(
                intent, PackageManager.MATCH_DEFAULT_ONLY, ActivityManager.getCurrentUser());
        if (list != null && !list.isEmpty()) {
            wakeAndStartActivity(intent);
        }
    }

    private void wakeAndStartActivity(Intent intent) {
        mPowerManager.wakeUp(SystemClock.uptimeMillis(), PowerManager.WAKE_REASON_GESTURE, TAG);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        try {
            mContext.startActivityAsUser(intent, UserHandle.CURRENT);
        } catch (ActivityNotFoundException e) {
            Log.w(TAG, "No activity found for gesture intent " + intent, e);
        }
    }

    private void doHapticFeedback() {
        if (mVibrator == null || !mVibrator.hasVibrator()) return;
        String enabled = LosHalShimSettingsStore.getString(
                LineageSettings.System.TOUCHSCREEN_GESTURE_HAPTIC_FEEDBACK,
                UserHandle.USER_CURRENT);
        if (enabled == null || "1".equals(enabled)) {
            mVibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK));
        }
    }
}
