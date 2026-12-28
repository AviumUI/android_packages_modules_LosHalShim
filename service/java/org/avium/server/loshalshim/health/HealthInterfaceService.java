/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.server.loshalshim.health;

import android.Manifest;
import android.content.Context;
import android.os.Handler;
import android.os.IBinder;
import android.os.Process;
import android.util.Log;

import com.android.server.ServiceThread;

import org.avium.loshalshim.app.LineageContextConstants;
import org.avium.loshalshim.health.IHealthInterface;
import org.avium.loshalshim.internal.hal.LosHalShimResources;

import org.avium.server.loshalshim.LineageSystemService;

import vendor.lineage.health.ChargingControlSupportedMode;

import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;

public class HealthInterfaceService extends LineageSystemService {

    private static final String TAG = "LineageHealth";
    private final Context mContext;
    private final Handler mHandler;
    private final ServiceThread mHandlerThread;

    private final List<LineageHealthFeature> mFeatures = new ArrayList<LineageHealthFeature>();

    // Health features
    private ChargingControlController mCCC;
    private FastChargeController mFCC;

    public HealthInterfaceService(Context context) {
        super(context);
        mContext = context;

        mHandlerThread = new ServiceThread(TAG, Process.THREAD_PRIORITY_DEFAULT, false);
        mHandlerThread.start();
        mHandler = new Handler(mHandlerThread.getLooper());
    }

    @Override
    public String getFeatureDeclaration() {
        return LineageContextConstants.Features.HEALTH;
    }

    @Override
    public boolean isCoreService() {
        return false;
    }

    @Override
    public void onStart() {
        mCCC = new ChargingControlController(mContext, mHandler);
        if (mCCC.isDeclared() || mCCC.isSupported()) {
            mFeatures.add(mCCC);
        }
        mFCC = new FastChargeController(mContext, mHandler);
        if (mFCC.isDeclared() || mFCC.isSupported()) {
            mFeatures.add(mFCC);
        }

        if (!mFeatures.isEmpty()) {
            publishBinderService(LineageContextConstants.LINEAGE_HEALTH_INTERFACE, mService);
        } else {
            mHandlerThread.quitSafely();
        }
    }

    @Override
    public void onBootPhase(int phase) {
        if (phase != PHASE_BOOT_COMPLETED) {
            return;
        }

        // start and update all features
        for (LineageHealthFeature feature : mFeatures) {
            feature.start();
        }
    }

    /* Service */
    private final IBinder mService = new IHealthInterface.Stub() {
        @Override
        public boolean isChargingControlSupported() {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            return mCCC.isSupported();
        }

        @Override
        public boolean getChargingControlEnabled() {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            return mCCC.isEnabled();
        }

        @Override
        public boolean setChargingControlEnabled(boolean enabled) {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            return mCCC.setEnabled(enabled);
        }

        @Override
        public int getChargingControlMode() {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            return mCCC.getMode();
        }

        @Override
        public boolean setChargingControlMode(int mode) {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            return mCCC.setMode(mode);
        }

        @Override
        public int getChargingControlStartTime() {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            return mCCC.getStartTime();
        }

        @Override
        public boolean setChargingControlStartTime(int startTime) {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            return mCCC.setStartTime(startTime);
        }

        @Override
        public int getChargingControlTargetTime() {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            return mCCC.getTargetTime();
        }

        @Override
        public boolean setChargingControlTargetTime(int targetTime) {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            return mCCC.setTargetTime(targetTime);
        }

        @Override
        public int getChargingControlLimit() {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            return mCCC.getLimit();
        }

        @Override
        public boolean setChargingControlLimit(int limit) {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            return mCCC.setLimit(limit);
        }

        @Override
        public boolean resetChargingControl() {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            return mCCC.reset();
        }

        @Override
        public boolean allowFineGrainedSettings() {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            // We allow fine-grained settings if bypass and toggle or limit modes are supported
            return mCCC.isChargingModeSupported(ChargingControlSupportedMode.TOGGLE)
                    || mCCC.isChargingModeSupported(ChargingControlSupportedMode.LIMIT);
        }

        @Override
        public boolean isFastChargeSupported() {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            return mFCC.isSupported();
        }

        @Override
        public int[] getSupportedFastChargeModes() {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            return mFCC.getSupportedFastChargeModes();
        }

        @Override
        public int getFastChargeMode() {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            return mFCC.getFastChargeMode();
        }

        @Override
        public boolean setFastChargeMode(int mode) {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            return mFCC.setFastChargeMode(mode);
        }

        @Override
        public void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
            mContext.enforceCallingOrSelfPermission(Manifest.permission.DUMP, TAG);

            pw.println();
            pw.println("LineageHealth Service State:");

            for (LineageHealthFeature feature : mFeatures) {
                feature.dump(pw);
            }
        }
    };
}
