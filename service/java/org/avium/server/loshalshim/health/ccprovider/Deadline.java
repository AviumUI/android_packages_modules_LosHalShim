/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.server.loshalshim.health.ccprovider;

import static org.avium.loshalshim.health.HealthInterface.MODE_AUTO;
import static org.avium.loshalshim.health.HealthInterface.MODE_MANUAL;

import android.content.Context;
import android.util.Log;

import vendor.lineage.health.ChargingControlSupportedMode;
import vendor.lineage.health.IChargingControl;

import java.io.PrintWriter;
import java.util.function.Supplier;

public class Deadline extends ChargingControlProvider {
    private long mSavedTargetTime;

    public Deadline(Supplier<IChargingControl> chargingControlSupplier, Context context) {
        super(context, chargingControlSupplier);
    }

    @Override
    protected boolean onBatteryChanged(float batteryPct, long startTime, long targetTime,
            int configMode) {
        if (targetTime == mSavedTargetTime) {
            return true;
        }

        final long currentTime = System.currentTimeMillis();
        final long deadline = (targetTime - currentTime) / 1000;

        Log.i(TAG, "Setting charge deadline: Deadline (seconds): " + deadline);

        IChargingControl hal = getChargingControl();
        if (hal == null) {
            return false;
        }
        try {
            hal.setChargingDeadline(deadline);
            mSavedTargetTime = targetTime;
        } catch (Exception e) {
            Log.e(TAG, "Failed to set charging deadline", e);
            return false;
        }

        return true;
    }

    @Override
    protected void onEnabled() {
        onReset();
    }

    @Override
    protected void onDisable() {
        onReset();
    }

    @Override
    protected void onReset() {
        mSavedTargetTime = 0;

        IChargingControl hal = getChargingControl();
        if (hal == null) {
            return;
        }
        try {
            hal.setChargingDeadline(-1);
        } catch (Exception e) {
            Log.e(TAG, "Failed to reset charging deadline", e);
        }
    }

    @Override
    public void dump(PrintWriter pw) {
        pw.println("Provider: " + getClass().getName());
        pw.println("  mSavedTargetTime: " + mSavedTargetTime);
    }

    @Override
    public boolean isSupported() {
        return isHALModeSupported(ChargingControlSupportedMode.DEADLINE);
    }

    @Override
    public boolean isChargingControlModeSupported(int mode) {
        return mode == MODE_AUTO || mode == MODE_MANUAL;
    }

    @Override
    public boolean requiresBatteryLevelMonitoring() {
        return false;
    }
}
