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

import android.content.res.Resources;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Locale;

/**
 * Dynamic string resource lookup helpers matching {@code org.lineageos.internal.util.ResourceUtils}.
 */
public final class ResourceUtils {

    private static final String TAG = "ResourceUtils";

    private ResourceUtils() {
    }

    /**
     * Resolves a localized string resource formatted via {@code stringFormat} using the lower-cased
     * {@code stringName}, falling back to {@code stringName} if not found.
     */
    @Nullable
    public static String getLocalizedString(
            @NonNull Resources res, @Nullable String stringName, @NonNull String stringFormat) {
        if (stringName == null) {
            return null;
        }
        final String name = stringName.toLowerCase(Locale.ROOT).replace(" ", "_");
        final String nameRes = String.format(stringFormat, name);
        return getStringForResourceName(res, nameRes, stringName);
    }

    /**
     * Resolves a string resource by name from {@code res}, returning {@code null} if absent.
     */
    @Nullable
    public static String getString(@NonNull Resources res, @Nullable String stringName) {
        if (stringName == null || stringName.isEmpty()) {
            return null;
        }
        return getStringForResourceName(res, stringName, null);
    }

    @Nullable
    private static String getStringForResourceName(
            @NonNull Resources res, @NonNull String resourceName, @Nullable String defaultValue) {
        try {
            final int resId = res.getIdentifier(resourceName, "string", "android");
            if (resId > 0) {
                return res.getString(resId);
            }
            final int shimResId = res.getIdentifier(
                    resourceName, "string", "org.avium.loshalshim.res");
            if (shimResId > 0) {
                return res.getString(shimResId);
            }
        } catch (Resources.NotFoundException e) {
            Log.w(TAG, "Resource not found: " + resourceName, e);
        }
        return defaultValue;
    }
}
