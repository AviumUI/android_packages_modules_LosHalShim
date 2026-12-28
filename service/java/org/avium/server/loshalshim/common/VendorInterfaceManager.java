/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-FileCopyrightText: 2026 The AviumUI Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.server.loshalshim.common;

import android.os.IBinder;
import android.os.IInterface;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.util.Log;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.function.Consumer;

/**
 * A thread-safe manager for AIDL vendor interfaces with non-blocking fast-path binding
 * and asynchronous wait/reconnection on binder death so SystemServer boot and binder
 * threads never stall on slow or crash-looping vendor HALs.
 *
 * @param <T> The interface type
 */
public class VendorInterfaceManager<T extends IInterface> {
    private static final String TAG = "VendorInterfaceManager";
    private static final long RECONNECT_INITIAL_BACKOFF_MS = 1000L;
    private static final long RECONNECT_MAX_BACKOFF_MS = 30000L;

    private final String mInterfaceName;
    private final Method mAsInterfaceMethod;
    private final Consumer<T> mOnBind;
    private final Runnable mOnDeath;

    private final Object mLock = new Object();
    private volatile T mService;
    private boolean mConnecting;
    private long mConnectGeneration;

    private final IBinder.DeathRecipient mDeathRecipient = new IBinder.DeathRecipient() {
        @Override
        public void binderDied() {
            Log.w(TAG, mInterfaceName + ": Service died");

            synchronized (mLock) {
                mService = null;
            }

            if (mOnDeath != null) {
                try {
                    mOnDeath.run();
                } catch (Throwable t) {
                    Log.w(TAG, mInterfaceName + ": onDeath callback threw", t);
                }
            }

            // Reconnect asynchronously off the binder thread
            scheduleAsyncConnect();
        }
    };

    public VendorInterfaceManager(String interfaceName, Class<?> stubClass, Consumer<T> onBind,
            Runnable onDeath) {
        mInterfaceName = interfaceName;
        try {
            mAsInterfaceMethod = stubClass.getMethod("asInterface", IBinder.class);
        } catch (NoSuchMethodException e) {
            throw new IllegalArgumentException(stubClass + " is not an AIDL stub", e);
        }
        mOnBind = onBind;
        mOnDeath = onDeath;
    }

    /**
     * Attach to the interface. Uses non-blocking checkService first for immediate availability;
     * if declared but not yet registered, waits asynchronously on a background thread.
     */
    public void start() {
        if (!isDeclared()) {
            return;
        }
        IBinder binder = ServiceManager.checkService(mInterfaceName);
        if (binder != null && binder.isBinderAlive()) {
            if (attachBinder(binder)) {
                return;
            }
        }
        scheduleAsyncConnect();
    }

    public boolean isDeclared() {
        try {
            return ServiceManager.isDeclared(mInterfaceName);
        } catch (Throwable t) {
            Log.w(TAG, mInterfaceName + ": isDeclared check failed", t);
            return false;
        }
    }

    public boolean isAvailable() {
        T svc = mService;
        return svc != null && svc.asBinder().isBinderAlive();
    }

    public T getInterface() {
        return mService;
    }

    private void scheduleAsyncConnect() {
        final long generation;
        synchronized (mLock) {
            if (mService != null || mConnecting) {
                return;
            }
            if (!isDeclared()) {
                return;
            }
            mConnecting = true;
            generation = ++mConnectGeneration;
        }

        Thread t = new Thread(() -> {
            long backoffMs = RECONNECT_INITIAL_BACKOFF_MS;
            try {
                while (true) {
                    try {
                        Log.i(TAG, mInterfaceName + ": Waiting for declared service");
                        IBinder binder = ServiceManager.waitForDeclaredService(mInterfaceName);
                        if (binder != null && attachBinder(binder)) {
                            return;
                        }
                        Log.w(TAG, mInterfaceName + ": Failed to attach binder, retrying in "
                                + backoffMs + "ms");
                    } catch (Throwable e) {
                        Log.e(TAG, mInterfaceName + ": Failed waiting for service", e);
                    }

                    boolean stillDeclared = isDeclared();
                    synchronized (mLock) {
                        if (mService != null || !stillDeclared) {
                            return;
                        }
                    }

                    try {
                        Thread.sleep(backoffMs);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                    backoffMs = Math.min(backoffMs * 2, RECONNECT_MAX_BACKOFF_MS);
                }
            } finally {
                synchronized (mLock) {
                    if (mConnectGeneration == generation) {
                        mConnecting = false;
                    }
                }
            }
        }, "LosHalBind-" + mInterfaceName);
        t.setDaemon(true);
        t.start();
    }

    private boolean attachBinder(IBinder binder) {
        T service = asInterface(binder);
        if (service == null) {
            return false;
        }

        synchronized (mLock) {
            if (mService != null && mService.asBinder().isBinderAlive()) {
                mConnecting = false;
                return true;
            }
            try {
                service.asBinder().linkToDeath(mDeathRecipient, 0);
            } catch (RemoteException e) {
                Log.e(TAG, mInterfaceName + ": Died while connecting", e);
                return false;
            }
            mService = service;
            mConnecting = false;
        }

        Log.i(TAG, mInterfaceName + ": Connected");
        if (mOnBind != null) {
            try {
                mOnBind.accept(service);
            } catch (Throwable t) {
                Log.w(TAG, mInterfaceName + ": onBind callback threw", t);
            }
        }
        return true;
    }

    @SuppressWarnings("unchecked")
    private T asInterface(IBinder binder) {
        if (binder == null) {
            return null;
        }
        try {
            return (T) mAsInterfaceMethod.invoke(null, binder);
        } catch (IllegalAccessException | InvocationTargetException e) {
            throw new IllegalStateException("Failed to call asInterface", e);
        }
    }
}
