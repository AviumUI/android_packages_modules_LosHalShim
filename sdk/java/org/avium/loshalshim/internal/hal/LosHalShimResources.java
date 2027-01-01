/*
 * Copyright (C) 2026 The AviumUI Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.loshalshim.internal.hal;

import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.graphics.drawable.Icon;
import android.os.Binder;
import android.os.Process;
import android.util.Log;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;

/**
 * Resolves LosHalShim configuration values, localized strings, and icons from the
 * APEX-bundled {@code LosHalShimRes} resource APK ({@code org.avium.loshalshim.res})
 * with full RRO overlay support. Device trees may also optionally override defaults
 * with highest priority via {@code /vendor/etc/loshalshim.properties} or
 * {@code /odm/etc/loshalshim.properties}.
 */
public final class LosHalShimResources {
    private static final String TAG = "LosHalShimResources";
    public static final String RES_PACKAGE = "org.avium.loshalshim.res";
    private static final String[] CONFIG_PATHS = {
        "/vendor/etc/loshalshim.properties",
        "/odm/etc/loshalshim.properties",
    };

    private static volatile Properties sConfigProps;
    private static volatile Context sResContext;

    private LosHalShimResources() {
    }

    /**
     * Enforces that the binder caller is system_server/root or holds WRITE_SECURE_SETTINGS.
     * Prevents any untrusted user app from invoking shim interfaces.
     */
    public static void enforcePrivilegedCaller(Context context, String tag) {
        final int uid = Binder.getCallingUid();
        if (uid == Process.SYSTEM_UID || uid == Process.ROOT_UID) {
            return;
        }
        context.enforceCallingOrSelfPermission(
                android.Manifest.permission.WRITE_SECURE_SETTINGS, tag);
    }

    private static Properties getProps() {
        Properties props = sConfigProps;
        if (props != null) {
            return props;
        }
        props = new Properties();
        for (String path : CONFIG_PATHS) {
            File f = new File(path);
            if (f.isFile() && f.canRead()) {
                try (FileInputStream fis = new FileInputStream(f)) {
                    props.load(fis);
                } catch (IOException e) {
                    Log.w(TAG, "Failed reading " + path, e);
                }
            }
        }
        sConfigProps = props;
        return props;
    }

    private static Context getResContext(Context hostContext) {
        Context ctx = sResContext;
        if (ctx != null || hostContext == null) {
            return ctx;
        }
        synchronized (LosHalShimResources.class) {
            ctx = sResContext;
            if (ctx != null) {
                return ctx;
            }
            final Context baseContext = hostContext.getApplicationContext() != null
                    ? hostContext.getApplicationContext()
                    : hostContext;
            final long token = Binder.clearCallingIdentity();
            try {
                ctx = baseContext.createPackageContext(
                        RES_PACKAGE, Context.CONTEXT_IGNORE_SECURITY);
                sResContext = ctx;
                return ctx;
            } catch (PackageManager.NameNotFoundException | SecurityException e) {
                Log.w(TAG, "Failed creating package context for " + RES_PACKAGE, e);
                return null;
            } finally {
                Binder.restoreCallingIdentity(token);
            }
        }
    }

    private static Resources resolveResources(
            Context hostContext, String name, String type, int[] outResId) {
        if (hostContext != null) {
            final Resources hostRes = hostContext.getResources();
            if (hostRes != null) {
                final int id = hostRes.getIdentifier(name, type, RES_PACKAGE);
                if (id != 0) {
                    outResId[0] = id;
                    return hostRes;
                }
            }
            final Context resCtx = getResContext(hostContext);
            if (resCtx != null) {
                final Resources pkgRes = resCtx.getResources();
                if (pkgRes != null) {
                    final int id = pkgRes.getIdentifier(name, type, RES_PACKAGE);
                    if (id != 0) {
                        outResId[0] = id;
                        return pkgRes;
                    }
                }
            }
        }
        outResId[0] = 0;
        return null;
    }

    public static boolean getBoolean(Context hostContext, String name, boolean fallback) {
        String val = getProps().getProperty(name);
        if (val != null) {
            return Boolean.parseBoolean(val.trim());
        }
        final int[] resId = new int[1];
        final Resources res = resolveResources(hostContext, name, "bool", resId);
        if (res != null && resId[0] != 0) {
            try {
                return res.getBoolean(resId[0]);
            } catch (Resources.NotFoundException e) {
                Log.w(TAG, "Failed loading bool resource " + name, e);
            }
        }
        return fallback;
    }

    public static int getInteger(Context hostContext, String name, int fallback) {
        String val = getProps().getProperty(name);
        if (val != null) {
            try {
                return Integer.parseInt(val.trim());
            } catch (NumberFormatException e) {
                Log.w(TAG, "Invalid int config " + name + "=" + val);
            }
        }
        final int[] resId = new int[1];
        final Resources res = resolveResources(hostContext, name, "integer", resId);
        if (res != null && resId[0] != 0) {
            try {
                return res.getInteger(resId[0]);
            } catch (Resources.NotFoundException e) {
                Log.w(TAG, "Failed loading integer resource " + name, e);
            }
        }
        return fallback;
    }

    public static String getString(Context hostContext, String name, String fallback) {
        String val = getProps().getProperty(name);
        if (val != null) {
            return val;
        }
        final int[] resId = new int[1];
        final Resources res = resolveResources(hostContext, name, "string", resId);
        if (res != null && resId[0] != 0) {
            try {
                return res.getString(resId[0]);
            } catch (Resources.NotFoundException e) {
                Log.w(TAG, "Failed loading string resource " + name, e);
            }
        }
        return fallback;
    }

    public static String[] getStringArray(Context hostContext, String name, String[] fallback) {
        String val = getProps().getProperty(name);
        if (val != null) {
            String trimmed = val.trim();
            if (trimmed.isEmpty()) {
                return new String[0];
            }
            return trimmed.split(",");
        }
        final int[] resId = new int[1];
        final Resources res = resolveResources(hostContext, name, "array", resId);
        if (res != null && resId[0] != 0) {
            try {
                return res.getStringArray(resId[0]);
            } catch (Resources.NotFoundException e) {
                Log.w(TAG, "Failed loading string-array resource " + name, e);
            }
        }
        return fallback;
    }

    public static Icon getIcon(Context hostContext, String name) {
        final int[] resId = new int[1];
        final Resources res = resolveResources(hostContext, name, "drawable", resId);
        if (res != null && resId[0] != 0) {
            return Icon.createWithResource(RES_PACKAGE, resId[0]);
        }
        final int fallbackId = "ic_charging_control".equals(name)
                ? android.R.drawable.ic_lock_idle_charging
                : android.R.drawable.ic_menu_view;
        return hostContext != null
                ? Icon.createWithResource(hostContext, fallbackId)
                : Icon.createWithResource("android", fallbackId);
    }
}
