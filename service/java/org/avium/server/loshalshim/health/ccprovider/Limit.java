/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.server.loshalshim.health.ccprovider;

import static org.avium.loshalshim.health.HealthInterface.MODE_LIMIT;

import android.content.Context;
import android.util.Log;

import org.avium.loshalshim.internal.hal.LosHalShimResources;

import vendor.lineage.health.ChargingControlSupportedMode;
import vendor.lineage.health.ChargingLimitInfo;
import vendor.lineage.health.IChargingControl;

import java.io.PrintWriter;
import java.util.function.Supplier;

public class Limit extends ChargingControlProvider {
    protected final int mChargingLimitMargin;

    public Limit(Supplier<IChargingControl> chargingControlSupplier, Context context) {
        super(context, chargingControlSupplier);

        boolean isBypassSupported = isHALModeSupported(ChargingControlSupportedMode.BYPASS);
        if (!isBypassSupported) {
            mChargingLimitMargin = LosHalShimResources.getInteger(
                    mContext, "config_chargingControlBatteryRechargeMargin", 10);
        } else {
            mChargingLimitMargin = 1;
        }
        Log.i(TAG, "isBypassSupported: " + isBypassSupported);
    }

    @Override
    protected boolean onBatteryChanged(float currentPct, int targetPct) {
        Log.i(TAG, "Current battery level: " + currentPct + ", target: " + targetPct);
        return setChargingLimit(targetPct);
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
        setChargingLimit(100);
    }

    private boolean setChargingLimit(int targetPct) {
        IChargingControl hal = getChargingControl();
        if (hal == null) {
            return false;
        }
        try {
            ChargingLimitInfo current = hal.getChargingLimit();
            if (current == null || current.max != targetPct) {
                ChargingLimitInfo limit = new ChargingLimitInfo();
                if (targetPct == 100) {
                    limit.min = 0;
                } else {
                    limit.min = Math.max(0, targetPct - mChargingLimitMargin);
                }
                limit.max = targetPct;
                hal.setChargingLimit(limit);
            }
            return true;
        } catch (Exception e) {
            Log.e(TAG, "Failed to set charging limit", e);
            return false;
        }
    }

    @Override
    public boolean isSupported() {
        return isHALModeSupported(ChargingControlSupportedMode.LIMIT);
    }

    @Override
    public boolean requiresBatteryLevelMonitoring() {
        return !isHALModeSupported(ChargingControlSupportedMode.BYPASS);
    }

    @Override
    public boolean isChargingControlModeSupported(int mode) {
        return mode == MODE_LIMIT;
    }

    @Override
    public void dump(PrintWriter pw) {
        pw.println("Provider: " + getClass().getName());
    }
}
