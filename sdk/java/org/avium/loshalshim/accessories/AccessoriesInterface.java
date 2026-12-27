/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.loshalshim.accessories;

import android.content.Context;
import android.os.IBinder;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.util.Log;

import org.avium.loshalshim.app.LineageContextConstants;

public class AccessoriesInterface {
    private static final String TAG = "AccessoriesInterface";

    private static volatile IAccessoriesInterface sService;
    private static AccessoriesInterface sInstance;

    private final Context mContext;

    private AccessoriesInterface(Context context) {
        Context appContext = context.getApplicationContext();
        mContext = appContext == null ? context : appContext;
        sService = getService();

        // The service is only published when an accessories feature is supported
        if (true && sService == null) {
            Log.w(TAG, "AccessoriesInterfaceService is not available");
        }
    }

    /**
     * Get or create an instance of the {@link org.avium.loshalshim.accessories.AccessoriesInterface}
     *
     * @param context Used to get the service
     * @return {@link AccessoriesInterface}
     */
    public static synchronized AccessoriesInterface getInstance(Context context) {
        if (sInstance == null) {
            sInstance = new AccessoriesInterface(context);
        }

        return sInstance;
    }

    /** @hide **/
    public static synchronized IAccessoriesInterface getService() {
        if (sService != null && sService.asBinder().isBinderAlive()) {
            return sService;
        }
        try {
            IBinder b = ServiceManager.getService(
                    LineageContextConstants.LINEAGE_ACCESSORIES_INTERFACE);
            sService = IAccessoriesInterface.Stub.asInterface(b);
        } catch (Throwable t) {
            Log.w(TAG, "Failed fetching AccessoriesInterfaceService", t);
            sService = null;
        }
        return sService;
    }

    /**
     * @return true if service is valid
     */
    public boolean checkService() {
        if (sService == null || !sService.asBinder().isBinderAlive()) {
            sService = getService();
        }
        if (sService == null) {
            Log.w(TAG, "not connected to AccessoriesInterfaceService");
            return false;
        }

        return true;
    }

    /**
     * @return The currently known accessories
     */
    public IAccessory[] getAccessories() {
        if (!checkService()) {
            return new IAccessory[0];
        }

        try {
            return sService.getAccessories();
        } catch (RemoteException | RuntimeException e) {
            Log.e(TAG, e.getLocalizedMessage(), e);
        }

        return new IAccessory[0];
    }

    /**
     * Register a callback to be notified when accessories are added or removed.
     *
     * @param callback The callback
     */
    public void registerCallback(IAccessoriesCallback callback) {
        if (!checkService()) {
            return;
        }

        try {
            sService.registerCallback(callback);
        } catch (RemoteException | RuntimeException e) {
            Log.e(TAG, e.getLocalizedMessage(), e);
        }
    }

    /**
     * Unregister a previously registered callback.
     *
     * @param callback The callback
     */
    public void unregisterCallback(IAccessoriesCallback callback) {
        if (!checkService()) {
            return;
        }

        try {
            sService.unregisterCallback(callback);
        } catch (RemoteException | RuntimeException e) {
            Log.e(TAG, e.getLocalizedMessage(), e);
        }
    }
}
