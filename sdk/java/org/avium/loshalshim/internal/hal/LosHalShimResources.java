/*
 * Copyright (C) 2026 The AviumUI Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.loshalshim.internal.hal;

import android.content.Context;
import android.graphics.drawable.Icon;
import android.os.Binder;
import android.os.Process;
import android.util.Log;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

/**
 * Self-contained HAL configuration and localization store requiring zero extra APK
 * or custom permissions in PackageManager. Device trees may optionally override
 * defaults via {@code /vendor/etc/loshalshim.properties} or {@code /odm/etc/loshalshim.properties}.
 */
public final class LosHalShimResources {
    private static final String TAG = "LosHalShimResources";
    private static final String[] CONFIG_PATHS = {
        "/vendor/etc/loshalshim.properties",
        "/odm/etc/loshalshim.properties",
    };

    private static volatile Properties sConfigProps;

    private static final Map<String, String> EN_STRINGS = new HashMap<>();
    private static final Map<String, String> ZH_STRINGS = new HashMap<>();

    static {
        EN_STRINGS.put("live_display_title", "LiveDisplay");
        EN_STRINGS.put("live_display_hint",
                "LiveDisplay can help reduce eyestrain and help you sleep at night. Click here to try it out!");
        EN_STRINGS.put("charging_control_notification_channel", "Charging control");
        EN_STRINGS.put("charging_control_notification_title", "Charging control");
        EN_STRINGS.put("charging_control_notification_cancel_once", "Cancel");
        EN_STRINGS.put("charging_control_notification_content_limit",
                "Battery will be charged to %1$d%%");
        EN_STRINGS.put("charging_control_notification_content_limit_reached",
                "Battery is charged to %1$d%%");
        EN_STRINGS.put("charging_control_notification_content_target",
                "Battery will be fully charged at %1$s");
        EN_STRINGS.put("charging_control_notification_content_target_reached",
                "Battery is charged");

        ZH_STRINGS.put("live_display_title", "LiveDisplay");
        ZH_STRINGS.put("live_display_hint",
                "LiveDisplay 可以帮助减轻眼疲劳，并有助于您的夜间睡眠。点击此处尝试它！");
        ZH_STRINGS.put("charging_control_notification_channel", "充电控制");
        ZH_STRINGS.put("charging_control_notification_title", "充电控制");
        ZH_STRINGS.put("charging_control_notification_cancel_once", "取消");
        ZH_STRINGS.put("charging_control_notification_content_limit",
                "电池将会被充电至 %1$d%%");
        ZH_STRINGS.put("charging_control_notification_content_limit_reached",
                "电池已充电 %1$d%%");
        ZH_STRINGS.put("charging_control_notification_content_target",
                "电池将在 %1$s 完全充满");
        ZH_STRINGS.put("charging_control_notification_content_target_reached",
                "电池已充满");
    }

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

    public static boolean getBoolean(Context hostContext, String name, boolean fallback) {
        String val = getProps().getProperty(name);
        if (val != null) {
            return Boolean.parseBoolean(val.trim());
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
        return fallback;
    }

    public static String getString(Context hostContext, String name, String fallback) {
        String val = getProps().getProperty(name);
        if (val != null) {
            return val;
        }
        boolean isZh = "zh".equalsIgnoreCase(Locale.getDefault().getLanguage());
        String localized = (isZh ? ZH_STRINGS : EN_STRINGS).get(name);
        return localized != null ? localized : fallback;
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
        return fallback;
    }

    public static Icon getIcon(Context hostContext, String name) {
        int resId = "ic_charging_control".equals(name)
                ? android.R.drawable.ic_lock_idle_charging
                : android.R.drawable.ic_menu_view;
        return Icon.createWithResource(hostContext, resId);
    }
}
