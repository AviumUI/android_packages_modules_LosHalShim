/*
 * Copyright (C) 2026 The AviumUI Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.lineageos.internal.util;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Package lookup helpers matching {@code org.lineageos.internal.util.PackageManagerUtils}.
 */
public final class PackageManagerUtils {

    private PackageManagerUtils() {
    }

    /**
     * Checks whether the package {@code appUri} is installed (including disabled packages).
     */
    public static boolean isAppInstalled(@NonNull Context context, @Nullable String appUri) {
        if (appUri == null || appUri.isEmpty()) {
            return false;
        }
        try {
            final PackageManager pm = context.getPackageManager();
            pm.getPackageInfo(appUri, PackageManager.GET_ACTIVITIES);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    /**
     * Checks whether the package {@code appUri} is installed and enabled using {@code flags}.
     */
    public static boolean isAppEnabled(
            @NonNull Context context, @Nullable String appUri, int flags) {
        if (appUri == null || appUri.isEmpty()) {
            return false;
        }
        try {
            final PackageManager pm = context.getPackageManager();
            final ApplicationInfo info = pm.getApplicationInfo(appUri, flags);
            return info != null && info.enabled;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    /**
     * Checks whether the package {@code appUri} is installed and enabled.
     */
    public static boolean isAppEnabled(@NonNull Context context, @Nullable String appUri) {
        return isAppEnabled(context, appUri, 0);
    }

    /**
     * Checks whether the package {@code appUri} is both installed and enabled.
     */
    public static boolean isAppInstalledAndEnabled(
            @NonNull Context context, @Nullable String appUri) {
        return isAppInstalled(context, appUri) && isAppEnabled(context, appUri);
    }

    /**
     * Checks whether the package {@code appUri} is installed on external storage.
     */
    public static boolean isAppOnSdcard(@NonNull Context context, @Nullable String appUri) {
        if (appUri == null || appUri.isEmpty()) {
            return false;
        }
        try {
            final PackageInfo info = context.getPackageManager().getPackageInfo(appUri, 0);
            return info != null && info.applicationInfo != null
                    && (info.applicationInfo.flags & ApplicationInfo.FLAG_EXTERNAL_STORAGE) != 0;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }
}
