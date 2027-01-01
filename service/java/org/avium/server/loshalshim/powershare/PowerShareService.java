/*
 * Copyright (C) 2026 The AviumUI Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.server.loshalshim.powershare;

import android.Manifest;
import android.content.Context;
import android.os.IBinder;
import android.os.RemoteException;
import android.os.UserHandle;
import android.util.Log;

import androidx.annotation.Nullable;

import org.avium.loshalshim.app.LineageContextConstants;
import org.avium.loshalshim.internal.hal.LosHalShimResources;
import org.avium.loshalshim.powershare.IPowerShareService;
import org.avium.loshalshim.providers.LineageSettings;
import org.avium.server.loshalshim.LineageSystemService;
import org.avium.server.loshalshim.common.LosHalShimSettingsStore;
import org.avium.server.loshalshim.common.LosHalShimUiController;
import org.avium.server.loshalshim.common.VendorInterfaceManager;
import org.avium.server.loshalshim.hidl.HidlPowerShareBridge;

import vendor.lineage.powershare.IPowerShare;

import java.io.FileDescriptor;
import java.io.PrintWriter;

/**
 * System service wrapping {@code vendor.lineage.powershare.IPowerShare/default}
 * with fallback to legacy HIDL {@code vendor.lineage.powershare@1.0::IPowerShare}.
 */
public class PowerShareService extends LineageSystemService {
    private static final String TAG = "PowerShareService";

    private final Context mContext;
    private final VendorInterfaceManager<IPowerShare> mHalManager;
    private final HidlPowerShareBridge mHidlBridge;
    private volatile boolean mBootCompleted = false;

    @Nullable
    private IPowerShare getHal() {
        IPowerShare aidl = mHalManager.getInterface();
        if (aidl != null) {
            return aidl;
        }
        if (!mHalManager.isDeclared() && mHidlBridge.isAvailable()) {
            return mHidlBridge;
        }
        return null;
    }

    private boolean isHalAvailable() {
        return mHalManager.isAvailable()
                || (!mHalManager.isDeclared() && mHidlBridge.isAvailable());
    }

    private final IBinder mService = new IPowerShareService.Stub() {
        @Override
        public boolean isSupported() {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            return isHalAvailable();
        }

        @Override
        public boolean isEnabled() {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            IPowerShare hal = getHal();
            if (hal == null) return false;
            try {
                return hal.isEnabled();
            } catch (RemoteException | RuntimeException e) {
                Log.e(TAG, "IPowerShare.isEnabled failed", e);
                return false;
            }
        }

        @Override
        public boolean setEnabled(boolean enable) {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            mContext.enforceCallingOrSelfPermission(
                    org.avium.loshalshim.Manifest.permission.HARDWARE_ABSTRACTION_ACCESS, TAG);
            IPowerShare hal = getHal();
            if (hal == null) return false;
            try {
                hal.setEnabled(enable);
                return hal.isEnabled();
            } catch (RemoteException | RuntimeException e) {
                Log.e(TAG, "IPowerShare.setEnabled failed", e);
                return false;
            }
        }

        @Override
        public int getMinBattery() {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            IPowerShare hal = getHal();
            if (hal == null) return 0;
            try {
                return hal.getMinBattery();
            } catch (RemoteException | RuntimeException e) {
                Log.e(TAG, "IPowerShare.getMinBattery failed", e);
                return 0;
            }
        }

        @Override
        public int setMinBattery(int minBattery) {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            mContext.enforceCallingOrSelfPermission(
                    org.avium.loshalshim.Manifest.permission.HARDWARE_ABSTRACTION_ACCESS, TAG);
            IPowerShare hal = getHal();
            if (hal == null) return 0;
            int clamped = Math.max(0, Math.min(100, minBattery));
            try {
                hal.setMinBattery(clamped);
                int applied = hal.getMinBattery();
                LosHalShimSettingsStore.putString(
                        LineageSettings.System.POWERSHARE_MIN_BATTERY,
                        Integer.toString(applied), UserHandle.USER_CURRENT);
                return applied;
            } catch (RemoteException | RuntimeException e) {
                Log.e(TAG, "IPowerShare.setMinBattery failed", e);
                return 0;
            }
        }

        @Override
        protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
            mContext.enforceCallingOrSelfPermission(Manifest.permission.DUMP, TAG);
            pw.println("LosHalShim PowerShare service status:");
            pw.println("  AIDL HAL declared: " + mHalManager.isDeclared());
            pw.println("  AIDL HAL available: " + mHalManager.isAvailable());
            pw.println("  HIDL HAL available: "
                    + (!mHalManager.isDeclared() && mHidlBridge.isAvailable()));
            IPowerShare hal = getHal();
            if (hal != null) {
                try {
                    pw.println("  Enabled: " + hal.isEnabled());
                    pw.println("  MinBattery: " + hal.getMinBattery());
                } catch (RemoteException | RuntimeException e) {
                    pw.println("  HAL query error: " + e.getMessage());
                }
            }
        }
    };

    public PowerShareService(Context context) {
        super(context);
        mContext = context;
        mHalManager = new VendorInterfaceManager<>(
                IPowerShare.DESCRIPTOR + "/default",
                IPowerShare.Stub.class,
                hal -> {
                    Log.i(TAG, "Bound to vendor.lineage.powershare.IPowerShare");
                    restoreMinBattery(hal);
                    if (mBootCompleted) {
                        LosHalShimUiController.syncAll(mContext);
                    }
                },
                () -> Log.w(TAG, "vendor.lineage.powershare.IPowerShare died"));
        mHidlBridge = new HidlPowerShareBridge(
                () -> Log.w(TAG, "vendor.lineage.powershare@1.0::IPowerShare died"));
    }

    private void restoreMinBattery(IPowerShare hal) {
        if (hal == null) return;
        String saved = LosHalShimSettingsStore.getString(
                LineageSettings.System.POWERSHARE_MIN_BATTERY, UserHandle.USER_CURRENT);
        if (saved != null) {
            try {
                hal.setMinBattery(Integer.parseInt(saved));
            } catch (Exception e) {
                Log.w(TAG, "Failed restoring PowerShare minBattery", e);
            }
        }
    }

    @Override
    public String getFeatureDeclaration() {
        return LineageContextConstants.Features.POWERSHARE;
    }

    @Override
    public void onStart() {
        final boolean aidlDeclared = mHalManager.isDeclared();
        final boolean hidlAvailable = !aidlDeclared && mHidlBridge.isAvailable();
        if (aidlDeclared || hidlAvailable) {
            if (aidlDeclared) {
                mHalManager.start();
            } else {
                Log.i(TAG, "Using legacy HIDL vendor.lineage.powershare@1.0::IPowerShare");
            }
            publishBinderService(LineageContextConstants.LINEAGE_POWERSHARE_SERVICE, mService);
        } else {
            Log.i(TAG, "vendor.lineage.powershare.IPowerShare (AIDL/HIDL) not available.");
        }
    }

    @Override
    public void onBootPhase(int phase) {
        if (phase == PHASE_BOOT_COMPLETED) {
            mBootCompleted = true;
            restoreMinBattery(getHal());
        }
    }
}
