/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-FileCopyrightText: 2026 The AviumUI Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.server.loshalshim.health;

import static org.avium.loshalshim.health.HealthInterface.MODE_AUTO;
import static org.avium.loshalshim.health.HealthInterface.MODE_LIMIT;
import static org.avium.loshalshim.health.HealthInterface.MODE_MANUAL;
import static org.avium.loshalshim.health.HealthInterface.MODE_NONE;

import static org.avium.server.loshalshim.health.Util.getTimeMillisFromSecondOfDay;
import static org.avium.server.loshalshim.health.Util.msToString;

import android.app.AlarmManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Handler;
import android.os.RemoteException;
import android.text.format.DateUtils;
import android.util.Log;

import org.avium.loshalshim.internal.hal.LosHalShimResources;
import org.avium.loshalshim.providers.LineageSettings;
import org.avium.server.loshalshim.common.LosHalShimUiController;
import org.avium.server.loshalshim.common.VendorInterfaceManager;
import org.avium.server.loshalshim.health.ccprovider.ChargingControlProvider;
import org.avium.server.loshalshim.health.ccprovider.Deadline;
import org.avium.server.loshalshim.health.ccprovider.Limit;
import org.avium.server.loshalshim.health.ccprovider.Toggle;

import vendor.lineage.health.IChargingControl;

import java.io.PrintWriter;

public class ChargingControlController extends LineageHealthFeature {
    private final VendorInterfaceManager<IChargingControl> mHalManager;
    private ChargingControlNotification mChargingNotification;
    private LineageHealthBatteryBroadcastReceiver mBattReceiver;
    private BroadcastReceiver mAlarmBroadcastReceiver;
    private BroadcastReceiver mCancelDisconnectReceiver;
    private boolean mIsEnabled = false;
    private volatile boolean mStarted = false;

    // Defaults
    private boolean mDefaultEnabled = false;
    private int mDefaultMode;
    private int mDefaultLimit;
    private int mDefaultStartTime;
    private int mDefaultTargetTime;

    // Settings uris
    private final Uri MODE_URI = LineageSettings.System.getUriFor(
            LineageSettings.System.CHARGING_CONTROL_MODE);
    private final Uri LIMIT_URI = LineageSettings.System.getUriFor(
            LineageSettings.System.CHARGING_CONTROL_LIMIT);
    private final Uri ENABLED_URI = LineageSettings.System.getUriFor(
            LineageSettings.System.CHARGING_CONTROL_ENABLED);
    private final Uri START_TIME_URI = LineageSettings.System.getUriFor(
            LineageSettings.System.CHARGING_CONTROL_START_TIME);
    private final Uri TARGET_TIME_URI = LineageSettings.System.getUriFor(
            LineageSettings.System.CHARGING_CONTROL_TARGET_TIME);

    // Internal state
    private float mBatteryPct;
    private boolean mIsPowerConnected;
    private boolean mIsControlCancelledOnce;

    // Current selected provider
    private ChargingControlProvider mCurrentProvider;
    private Deadline mDeadline;
    private Limit mLimit;
    private Toggle mToggle;

    public ChargingControlController(Context context, Handler handler) {
        super(context, handler);

        mDefaultEnabled = LosHalShimResources.getBoolean(
                mContext, "config_chargingControlEnabled", false);
        mDefaultMode = LosHalShimResources.getInteger(
                mContext, "config_defaultChargingControlMode", MODE_AUTO);
        mDefaultStartTime = LosHalShimResources.getInteger(
                mContext, "config_defaultChargingControlStartTime", 79200);
        mDefaultTargetTime = LosHalShimResources.getInteger(
                mContext, "config_defaultChargingControlTargetTime", 21600);
        mDefaultLimit = LosHalShimResources.getInteger(
                mContext, "config_defaultChargingControlLimit", 80);

        mHalManager = new VendorInterfaceManager<>(
                IChargingControl.DESCRIPTOR + "/default",
                IChargingControl.Stub.class,
                this::onHalBound,
                () -> Log.w(TAG, "vendor.lineage.health.IChargingControl died"));

        if (mHalManager.isDeclared()) {
            mHalManager.start();
        } else {
            Log.i(TAG, "Lineage Health IChargingControl HAL not declared");
        }
    }

    private synchronized void initProvidersLocked() {
        if (mChargingNotification == null) {
            mChargingNotification = new ChargingControlNotification(mContext, this);
        }
        mDeadline = new Deadline(mHalManager::getInterface, mContext);
        mLimit = new Limit(mHalManager::getInterface, mContext);
        mToggle = new Toggle(mHalManager::getInterface, mContext);

        mCurrentProvider = getProviderForMode(getMode());
        if (mCurrentProvider == null) {
            if (mLimit.isSupported()) {
                mCurrentProvider = mLimit;
            } else if (mToggle.isSupported()) {
                mCurrentProvider = mToggle;
            } else if (mDeadline.isSupported()) {
                mCurrentProvider = mDeadline;
            } else {
                Log.w(TAG, "No charging control provider is supported by HAL");
            }
        }
    }

    private void onHalBound(IChargingControl hal) {
        initProvidersLocked();
        if (mStarted) {
            mHandler.post(() -> {
                handleSettingChange();
                LosHalShimUiController.syncAll(mContext);
            });
        }
    }

    public boolean isDeclared() {
        return mHalManager.isDeclared();
    }

    @Override
    public synchronized boolean isSupported() {
        return mHalManager.isAvailable() && mCurrentProvider != null;
    }

    public boolean isEnabled() {
        return getBoolean(LineageSettings.System.CHARGING_CONTROL_ENABLED, mDefaultEnabled);
    }

    public boolean setEnabled(boolean enabled) {
        if (!isSupported()) {
            return false;
        }
        putBoolean(LineageSettings.System.CHARGING_CONTROL_ENABLED, enabled);
        return true;
    }

    public int getMode() {
        return getInt(LineageSettings.System.CHARGING_CONTROL_MODE, mDefaultMode);
    }

    private synchronized void switchProvider(ChargingControlProvider next) {
        if (mCurrentProvider != null && mCurrentProvider != next) {
            mCurrentProvider.disable();
        }
        mCurrentProvider = next;
    }

    public synchronized boolean setMode(int mode) {
        if (!isSupported() || mode < MODE_NONE || mode > MODE_LIMIT) {
            return false;
        }

        ChargingControlProvider provider = getProviderForMode(mode);
        if (provider == null) {
            return false;
        }

        switchProvider(provider);
        putInt(LineageSettings.System.CHARGING_CONTROL_MODE, mode);
        return true;
    }

    ChargingControlProvider getProviderForMode(int mode) {
        if (!mHalManager.isAvailable() || mode < MODE_NONE || mode > MODE_LIMIT) {
            return null;
        }

        if (mode == MODE_LIMIT) {
            if (mLimit != null && mLimit.isSupported()) {
                return mLimit;
            }
            if (mToggle != null && mToggle.isSupported()) {
                return mToggle;
            }
        } else if (mode == MODE_AUTO || mode == MODE_MANUAL) {
            if (mDeadline != null && mDeadline.isSupported()) {
                return mDeadline;
            }
            if (mToggle != null && mToggle.isSupported()) {
                return mToggle;
            }
        }

        return null;
    }

    private int getFallbackSupportedMode() {
        if (getProviderForMode(mDefaultMode) != null) {
            return mDefaultMode;
        }
        if (mDeadline != null && mDeadline.isSupported()) {
            return MODE_AUTO;
        }
        if (mToggle != null && mToggle.isSupported()) {
            return MODE_AUTO;
        }
        if (mLimit != null && mLimit.isSupported()) {
            return MODE_LIMIT;
        }
        return MODE_NONE;
    }

    public int getStartTime() {
        return getInt(LineageSettings.System.CHARGING_CONTROL_START_TIME, mDefaultStartTime);
    }

    public boolean setStartTime(int time) {
        if (time < 0 || time >= 24 * 60 * 60) {
            return false;
        }

        putInt(LineageSettings.System.CHARGING_CONTROL_START_TIME, time);
        return true;
    }

    public int getTargetTime() {
        return getInt(LineageSettings.System.CHARGING_CONTROL_TARGET_TIME, mDefaultTargetTime);
    }

    public boolean setTargetTime(int time) {
        if (time < 0 || time >= 24 * 60 * 60) {
            return false;
        }

        putInt(LineageSettings.System.CHARGING_CONTROL_TARGET_TIME, time);
        return true;
    }

    public int getLimit() {
        return getInt(LineageSettings.System.CHARGING_CONTROL_LIMIT, mDefaultLimit);
    }

    public boolean setLimit(int limit) {
        if (limit < 0 || limit > 100) {
            return false;
        }

        putInt(LineageSettings.System.CHARGING_CONTROL_LIMIT, limit);
        return true;
    }

    public boolean reset() {
        if (!isSupported()) {
            return false;
        }
        int targetMode = getFallbackSupportedMode();
        return setEnabled(mDefaultEnabled)
                && (targetMode == MODE_NONE || setMode(targetMode))
                && setLimit(mDefaultLimit)
                && setStartTime(mDefaultStartTime)
                && setTargetTime(mDefaultTargetTime);
    }

    private void updateBatteryInfo(Intent intent) {
        if (mCurrentProvider == null) {
            return;
        }
        int battStatus = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        int battPlugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0);

        if (battStatus == BatteryManager.BATTERY_STATUS_FULL) {
            mIsControlCancelledOnce = false;
        }

        if (mCurrentProvider.requiresBatteryLevelMonitoring()) {
            mIsPowerConnected = true;
        } else {
            mIsPowerConnected =
                    battPlugged != 0 || (battStatus != BatteryManager.BATTERY_STATUS_DISCHARGING &&
                            battStatus != BatteryManager.BATTERY_STATUS_UNKNOWN);
        }

        int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
        if (level == -1 || scale <= 0) {
            return;
        }

        mBatteryPct = level * 100 / (float) scale;

        Log.i(TAG, "mIsPowerConnected: " + mIsPowerConnected + ", mBatteryPct: " + mBatteryPct);
    }

    private void updateBatteryInfo() {
        IntentFilter ifilter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        Intent batteryStatus = mContext.registerReceiver(null, ifilter, Context.RECEIVER_EXPORTED);
        if (batteryStatus == null) {
            Log.e(TAG, "batteryStatus is NULL!");
            return;
        }
        updateBatteryInfo(batteryStatus);
    }

    @Override
    public void onStart() {
        mStarted = true;
        if (!mHalManager.isDeclared()) {
            return;
        }

        // Register setting observer
        registerSettings(MODE_URI, LIMIT_URI, ENABLED_URI, START_TIME_URI, TARGET_TIME_URI);

        if (isSupported()) {
            handleSettingChange();
        }
    }

    public boolean isChargingModeSupported(int mode) {
        IChargingControl hal = mHalManager.getInterface();
        if (hal == null) {
            return false;
        }
        try {
            return (hal.getSupportedMode() & mode) != 0;
        } catch (RemoteException | RuntimeException e) {
            Log.w(TAG, "isChargingModeSupported failed", e);
            return false;
        }
    }

    private void unregisterAlarmReceiverLocked() {
        if (mAlarmBroadcastReceiver != null) {
            try {
                mContext.unregisterReceiver(mAlarmBroadcastReceiver);
            } catch (IllegalArgumentException ignored) {
            }
            mAlarmBroadcastReceiver = null;
        }
    }

    protected synchronized void resetInternalState() {
        mIsControlCancelledOnce = false;
        unregisterAlarmReceiverLocked();
        if (mCancelDisconnectReceiver != null) {
            try {
                mContext.unregisterReceiver(mCancelDisconnectReceiver);
            } catch (IllegalArgumentException ignored) {
            }
            mCancelDisconnectReceiver = null;
        }
        if (mChargingNotification != null) {
            mChargingNotification.cancel();
        }
        if (mCurrentProvider != null) {
            mCurrentProvider.reset();
        }
    }

    protected synchronized void setChargingCancelledOnce() {
        if (mCurrentProvider == null) {
            return;
        }
        mIsControlCancelledOnce = true;

        if (mCurrentProvider.requiresBatteryLevelMonitoring()) {
            if (mCancelDisconnectReceiver != null) {
                try {
                    mContext.unregisterReceiver(mCancelDisconnectReceiver);
                } catch (IllegalArgumentException ignored) {
                }
            }
            IntentFilter disconnectFilter = new IntentFilter(
                    Intent.ACTION_POWER_DISCONNECTED);

            // Register a one-time receiver that resets internal state on power disconnection
            mCancelDisconnectReceiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    Log.i(TAG, "Power disconnected, reset internal states");
                    resetInternalState();
                }
            };
            mContext.registerReceiver(mCancelDisconnectReceiver, disconnectFilter,
                    Context.RECEIVER_EXPORTED);
        }

        mCurrentProvider.disable();
        if (mChargingNotification != null) {
            mChargingNotification.cancel();
        }
    }

    private ChargeTime getChargeTime() {
        final long currentTime = System.currentTimeMillis();
        Log.i(TAG, "Current time is " + msToString(mContext, currentTime));
        long targetTime = 0, startTime = currentTime;
        int mode = getMode();

        if (mode == MODE_AUTO) {
            AlarmManager m = mContext.getSystemService(AlarmManager.class);
            if (m == null) {
                Log.e(TAG, "Failed to get alarm service!");
                if (mChargingNotification != null) mChargingNotification.cancel();
                return null;
            }
            AlarmManager.AlarmClockInfo alarmClockInfo = m.getNextAlarmClock();
            if (alarmClockInfo == null) {
                Log.w(TAG, "No alarm found, auto charging control has no effect");
                if (mChargingNotification != null) mChargingNotification.cancel();
                return null;
            }
            targetTime = alarmClockInfo.getTriggerTime();
            startTime = targetTime - DateUtils.HOUR_IN_MILLIS * 9;
        } else if (mode == MODE_MANUAL) {
            startTime = getTimeMillisFromSecondOfDay(getStartTime());
            targetTime = getTimeMillisFromSecondOfDay(getTargetTime());

            if (startTime > targetTime) {
                if (currentTime > targetTime) {
                    targetTime += DateUtils.DAY_IN_MILLIS;
                } else {
                    startTime -= DateUtils.DAY_IN_MILLIS;
                }
            } else if (currentTime >= targetTime) {
                startTime += DateUtils.DAY_IN_MILLIS;
                targetTime += DateUtils.DAY_IN_MILLIS;
            }
        } else {
            Log.e(TAG, "invalid charging control mode " + mode);
            return null;
        }

        Log.i(TAG, "Got target time " + msToString(mContext, targetTime)
                + ", start time " + msToString(mContext, startTime)
                + ", current time " + msToString(mContext, currentTime));

        return new ChargeTime(startTime, targetTime);
    }

    protected synchronized void updateChargeControl() {
        if (mCurrentProvider == null) {
            unregisterAlarmReceiverLocked();
            return;
        }
        if (!isEnabled() || mIsControlCancelledOnce || !mIsPowerConnected) {
            unregisterAlarmReceiverLocked();
            mCurrentProvider.disable();
            if (mChargingNotification != null) {
                mChargingNotification.cancel();
            }
            return;
        }

        int mode = getMode();
        int limit = getLimit();

        if (!isProvideSupportCCMode(mode)) {
            ChargingControlProvider provider = getProviderForMode(mode);
            if (provider != null) {
                switchProvider(provider);
            } else {
                unregisterAlarmReceiverLocked();
                mCurrentProvider.disable();
                if (mChargingNotification != null) {
                    mChargingNotification.cancel();
                }
                return;
            }
        }

        mCurrentProvider.enable();

        if (mode == MODE_LIMIT) {
            if (mCurrentProvider.update(mBatteryPct, limit)) {
                if (mChargingNotification != null) {
                    mChargingNotification.post(limit, mBatteryPct >= limit);
                }
            }
        } else {
            ChargeTime chargeTime = getChargeTime();
            if (chargeTime != null) {
                if (mCurrentProvider.update(mBatteryPct, chargeTime.getStartTime(),
                        chargeTime.getTargetTime(), mode)) {
                    if (mChargingNotification != null) {
                        mChargingNotification.post(chargeTime.getTargetTime(),
                                mBatteryPct == 100);
                    }
                } else if (mChargingNotification != null) {
                    mChargingNotification.cancel();
                }
            }
        }

        if (mode == MODE_AUTO) {
            if (mAlarmBroadcastReceiver == null) {
                IntentFilter alarmChangedFilter = new IntentFilter(
                        android.app.AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED);
                mAlarmBroadcastReceiver = new BroadcastReceiver() {
                    @Override
                    public void onReceive(Context context, Intent intent) {
                        Log.i(TAG, "Alarm changed, update charge times");
                        updateChargeControl();
                    }
                };
                mContext.registerReceiver(mAlarmBroadcastReceiver, alarmChangedFilter,
                        Context.RECEIVER_EXPORTED);
            }
        } else {
            unregisterAlarmReceiverLocked();
        }
    }

    private boolean isProvideSupportCCMode(int mode) {
        return mCurrentProvider != null && mCurrentProvider.isChargingControlModeSupported(mode);
    }

    private synchronized void handleSettingChange() {
        if (!isSupported()) {
            return;
        }

        int mode = getMode();
        ChargingControlProvider desiredProvider = getProviderForMode(mode);
        if (desiredProvider != null) {
            switchProvider(desiredProvider);
        } else {
            int fallbackMode = getFallbackSupportedMode();
            if (fallbackMode != MODE_NONE && fallbackMode != mode) {
                Log.w(TAG, "Mode " + mode + " is not supported by HAL, falling back to "
                        + fallbackMode);
                setMode(fallbackMode);
            }
        }

        boolean enabledNow = isEnabled();
        if (mIsEnabled != enabledNow) {
            mIsEnabled = enabledNow;

            if (mIsEnabled) {
                if (mBattReceiver == null) {
                    mBattReceiver = new LineageHealthBatteryBroadcastReceiver();
                } else {
                    try {
                        mContext.unregisterReceiver(mBattReceiver);
                    } catch (IllegalArgumentException ignored) {
                    }
                }
                IntentFilter battFilter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
                mContext.registerReceiver(mBattReceiver, battFilter, Context.RECEIVER_EXPORTED);
                Log.i(TAG, "Enabled charging control, start monitoring battery");
            } else {
                if (mBattReceiver != null) {
                    try {
                        mContext.unregisterReceiver(mBattReceiver);
                    } catch (IllegalArgumentException ignored) {
                    }
                    mBattReceiver = null;
                }
                unregisterAlarmReceiverLocked();
                Log.i(TAG, "Disabled charging control, stop monitoring battery");
            }
        }

        // Reset internal states
        resetInternalState();

        // Update battery info
        updateBatteryInfo();

        // Update based on those values
        updateChargeControl();
    }

    @Override
    protected void onSettingsChanged(Uri uri) {
        handleSettingChange();
    }

    @Override
    public synchronized void dump(PrintWriter pw) {
        pw.println();
        pw.println("ChargingControlController Configuration:");
        pw.println("  HAL declared: " + mHalManager.isDeclared());
        pw.println("  HAL available: " + mHalManager.isAvailable());
        pw.println("  Enabled: " + isEnabled());
        pw.println("  Mode: " + getMode());
        pw.println("  Limit: " + getLimit());
        pw.println("  StartTime: " + getStartTime());
        pw.println("  TargetTime: " + getTargetTime());
        pw.println();
        pw.println("ChargingControlController State:");
        pw.println("  mIsEnabled: " + mIsEnabled);
        pw.println("  mBatteryPct: " + mBatteryPct);
        pw.println("  mIsPowerConnected: " + mIsPowerConnected);
        if (mChargingNotification != null) {
            pw.println("  mIsNotificationPosted: " + mChargingNotification.isPosted());
            pw.println("  mIsDoneNotification: " + mChargingNotification.isDoneNotification());
        }
        pw.println("  mIsControlCancelledOnce: " + mIsControlCancelledOnce);
        pw.println();
        if (mCurrentProvider != null) {
            mCurrentProvider.dump(pw);
        } else {
            pw.println("  mCurrentProvider: null");
        }
    }

    /* Battery Broadcast Receiver */
    private class LineageHealthBatteryBroadcastReceiver extends BroadcastReceiver {
        @Override
        public void onReceive(Context context, Intent intent) {
            updateBatteryInfo(intent);
            updateChargeControl();
        }
    }

    static final class ChargeTime {
        private final long mStartTime;
        private final long mTargetTime;

        ChargeTime(long startTime, long targetTime) {
            mStartTime = startTime;
            mTargetTime = targetTime;
        }

        public long getStartTime() {
            return mStartTime;
        }

        public long getTargetTime() {
            return mTargetTime;
        }
    }
}
