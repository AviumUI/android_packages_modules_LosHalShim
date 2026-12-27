/*
 * Copyright (C) 2026 The AviumUI Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.loshalshim.powershare;

import android.content.Context;
import android.os.IBinder;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.util.Log;

import org.avium.loshalshim.app.LineageContextConstants;

/**
 * Manages reverse wireless charging (PowerShare) backed by
 * {@code vendor.lineage.powershare.IPowerShare}.
 */
public final class PowerShareManager {
    private static final String TAG = "PowerShareManager";
    private static PowerShareManager sInstance;
    private static volatile IPowerShareService sService;

    private PowerShareManager(Context context) {
        sService = getService();
    }

    public static synchronized PowerShareManager getInstance(Context context) {
        if (sInstance == null) {
            sInstance = new PowerShareManager(context.getApplicationContext() != null
                    ? context.getApplicationContext() : context);
        }
        return sInstance;
    }

    public static synchronized IPowerShareService getService() {
        if (sService != null && sService.asBinder().isBinderAlive()) {
            return sService;
        }
        IBinder b = ServiceManager.getService(LineageContextConstants.LINEAGE_POWERSHARE_SERVICE);
        sService = IPowerShareService.Stub.asInterface(b);
        return sService;
    }

    public boolean isSupported() {
        IPowerShareService svc = getService();
        if (svc == null) return false;
        try {
            return svc.isSupported();
        } catch (RemoteException | RuntimeException e) {
            Log.e(TAG, "isSupported failed", e);
            return false;
        }
    }

    public boolean isEnabled() {
        IPowerShareService svc = getService();
        if (svc == null) return false;
        try {
            return svc.isEnabled();
        } catch (RemoteException | RuntimeException e) {
            Log.e(TAG, "isEnabled failed", e);
            return false;
        }
    }

    public boolean setEnabled(boolean enable) {
        IPowerShareService svc = getService();
        if (svc == null) return false;
        try {
            return svc.setEnabled(enable);
        } catch (RemoteException | RuntimeException e) {
            Log.e(TAG, "setEnabled failed", e);
            return false;
        }
    }

    public int getMinBattery() {
        IPowerShareService svc = getService();
        if (svc == null) return 0;
        try {
            return svc.getMinBattery();
        } catch (RemoteException | RuntimeException e) {
            Log.e(TAG, "getMinBattery failed", e);
            return 0;
        }
    }

    public int setMinBattery(int minBattery) {
        IPowerShareService svc = getService();
        if (svc == null) return 0;
        try {
            return svc.setMinBattery(minBattery);
        } catch (RemoteException | RuntimeException e) {
            Log.e(TAG, "setMinBattery failed", e);
            return 0;
        }
    }
}
