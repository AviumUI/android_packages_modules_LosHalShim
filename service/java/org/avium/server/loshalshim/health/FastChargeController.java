/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-FileCopyrightText: 2026 The AviumUI Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.server.loshalshim.health;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.RemoteException;
import android.util.Log;

import androidx.annotation.Nullable;

import com.android.internal.util.ArrayUtils;

import org.avium.loshalshim.internal.hal.LosHalShimResources;
import org.avium.loshalshim.providers.LineageSettings;
import org.avium.server.loshalshim.common.LosHalShimUiController;
import org.avium.server.loshalshim.common.VendorInterfaceManager;
import org.avium.server.loshalshim.hidl.HidlFastChargeBridge;

import vendor.lineage.health.FastChargeMode;
import vendor.lineage.health.IFastCharge;

import java.io.PrintWriter;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public class FastChargeController extends LineageHealthFeature {
    private final int[] mChargingSpeedValues;
    private final VendorInterfaceManager<IFastCharge> mHalManager;
    private final HidlFastChargeBridge mHidlBridge;
    private volatile boolean mStarted = false;

    private final Uri MODE_URI = LineageSettings.System.getUriFor(
            LineageSettings.System.FAST_CHARGE_MODE);

    public FastChargeController(Context context, Handler handler) {
        super(context, handler);

        mChargingSpeedValues = Stream.of(LosHalShimResources.getStringArray(
                mContext, "charging_speed_values", new String[]{"1", "2", "4"}))
                .mapToInt(Integer::parseInt)
                .toArray();

        mHalManager = new VendorInterfaceManager<>(
                IFastCharge.DESCRIPTOR + "/default",
                IFastCharge.Stub.class,
                hal -> {
                    if (mStarted) {
                        mHandler.post(() -> {
                            handleSettingChange();
                            LosHalShimUiController.syncAll(mContext);
                        });
                    }
                },
                () -> Log.w(TAG, "vendor.lineage.health.IFastCharge died"));
        mHidlBridge = new HidlFastChargeBridge(
                () -> Log.w(TAG, "vendor.lineage.fastcharge@1.0::IFastCharge died"));

        if (mHalManager.isDeclared()) {
            mHalManager.start();
        } else if (mHidlBridge.isAvailable()) {
            Log.i(TAG, "Using legacy HIDL vendor.lineage.fastcharge@1.0::IFastCharge");
        } else {
            Log.i(TAG, "Lineage Health IFastCharge HAL (AIDL/HIDL) not available");
        }
    }

    @Nullable
    private IFastCharge getHal() {
        IFastCharge aidl = mHalManager.getInterface();
        if (aidl != null) {
            return aidl;
        }
        if (!mHalManager.isDeclared() && mHidlBridge.isAvailable()) {
            return mHidlBridge;
        }
        return null;
    }

    public boolean isDeclared() {
        return mHalManager.isDeclared() || mHidlBridge.isAvailable();
    }

    @Override
    public boolean isSupported() {
        IFastCharge hal = getHal();
        if (hal == null) {
            return false;
        }
        try {
            return hal.getSupportedFastChargeModes() > 0;
        } catch (RemoteException | RuntimeException e) {
            return false;
        }
    }

    public int[] getSupportedFastChargeModes() {
        IFastCharge hal = getHal();
        if (hal == null) {
            return new int[0];
        }
        try {
            long supportedFastChargeModes = hal.getSupportedFastChargeModes();
            return IntStream.of(mChargingSpeedValues)
                    .filter(mode -> (supportedFastChargeModes & mode) != 0)
                    .toArray();
        } catch (RemoteException | RuntimeException e) {
            return new int[0];
        }
    }

    public int getFastChargeMode() {
        int[] supportedFastChargeModes = getSupportedFastChargeModes();
        if (supportedFastChargeModes.length == 0) {
            return FastChargeMode.NONE;
        }
        int defaultMode = supportedFastChargeModes[supportedFastChargeModes.length - 1];

        int mode = getInt(LineageSettings.System.FAST_CHARGE_MODE, defaultMode);
        if (mode != defaultMode && !ArrayUtils.contains(supportedFastChargeModes, mode)) {
            return defaultMode;
        }

        return mode;
    }

    public boolean setFastChargeMode(int mode) {
        int[] supported = getSupportedFastChargeModes();
        if (supported.length == 0 || !ArrayUtils.contains(supported, mode)) {
            return false;
        }
        putInt(LineageSettings.System.FAST_CHARGE_MODE, mode);
        return true;
    }

    @Override
    public void onStart() {
        mStarted = true;
        if (!isDeclared()) {
            return;
        }

        registerSettings(MODE_URI);
        if (isSupported()) {
            handleSettingChange();
        }
    }

    private void handleSettingChange() {
        IFastCharge hal = getHal();
        if (hal == null || !isSupported()) {
            return;
        }
        try {
            hal.setFastChargeMode(getFastChargeMode());
        } catch (Exception e) {
            Log.w(TAG, "Failed setting fast charge mode", e);
        }
    }

    @Override
    protected void onSettingsChanged(Uri uri) {
        handleSettingChange();
    }

    @Override
    public void dump(PrintWriter pw) {
        pw.println();
        pw.println("FastChargeController Configuration:");
        pw.println("  AIDL HAL declared: " + mHalManager.isDeclared());
        pw.println("  AIDL HAL available: " + mHalManager.isAvailable());
        pw.println("  HIDL HAL available: "
                + (!mHalManager.isDeclared() && mHidlBridge.isAvailable()));
        pw.println("  Supported: " + isSupported());
        pw.println("  Mode: " + getFastChargeMode());
        pw.println();
    }
}
