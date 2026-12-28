/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.server.loshalshim.accessories;

import android.Manifest;
import android.content.Context;
import android.os.Handler;
import android.os.IBinder;
import android.os.Process;
import android.util.Log;

import com.android.server.ServiceThread;

import org.avium.loshalshim.accessories.IAccessoriesCallback;
import org.avium.loshalshim.accessories.IAccessoriesInterface;
import org.avium.loshalshim.accessories.IAccessory;
import org.avium.loshalshim.app.LineageContextConstants;
import org.avium.loshalshim.internal.hal.LosHalShimResources;

import org.avium.server.loshalshim.LineageSystemService;

import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;

public class AccessoriesInterfaceService extends LineageSystemService {
    private static final String TAG = "AccessoriesInterfaceService";

    private final Context mContext;
    private final ServiceThread mHandlerThread;
    private final Handler mHandler;

    // Features
    private final AccessoriesController mAccessoriesController;
    private final List<LineageAccessoriesFeature> mFeatures = new ArrayList<>();

    private final IBinder mService = new IAccessoriesInterface.Stub() {
        @Override
        public IAccessory[] getAccessories() {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            return mAccessoriesController.getAccessories();
        }

        @Override
        public void registerCallback(IAccessoriesCallback callback) {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            mAccessoriesController.registerCallback(callback);
        }

        @Override
        public void unregisterCallback(IAccessoriesCallback callback) {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            mAccessoriesController.unregisterCallback(callback);
        }

        @Override
        protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
            mContext.enforceCallingOrSelfPermission(Manifest.permission.DUMP, TAG);

            pw.println();
            pw.println("LineageAccessories service status:");

            for (LineageAccessoriesFeature feature : mFeatures) {
                feature.dump(pw);
            }
        }
    };

    public AccessoriesInterfaceService(Context context) {
        super(context);
        mContext = context;

        mHandlerThread = new ServiceThread(TAG, Process.THREAD_PRIORITY_DEFAULT, false);
        mHandlerThread.start();
        mHandler = new Handler(mHandlerThread.getLooper());

        mAccessoriesController = new AccessoriesController(mContext, mHandler);
        if (mAccessoriesController.isSupported()) {
            mFeatures.add(mAccessoriesController);
        }
    }

    @Override
    public boolean isCoreService() {
        return false;
    }

    @Override
    public void onStart() {
        if (!mFeatures.isEmpty()) {
            publishBinderService(LineageContextConstants.LINEAGE_ACCESSORIES_INTERFACE, mService);
        } else {
            mHandlerThread.quitSafely();
        }
    }

    @Override
    public void onBootPhase(int phase) {
        if (phase != PHASE_BOOT_COMPLETED) {
            return;
        }

        for (LineageAccessoriesFeature feature : mFeatures) {
            feature.start();
        }
    }

    @Override
    public String getFeatureDeclaration() {
        return LineageContextConstants.Features.ACCESSORIES;
    }
}
