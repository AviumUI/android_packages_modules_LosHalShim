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
import android.util.DisplayMetrics;
import android.view.WindowManager;

import androidx.annotation.NonNull;

/**
 * Screen form-factor classification helpers matching {@code org.lineageos.internal.util.ScreenType}.
 */
public final class ScreenType {

    private static final int DEVICE_PHONE = 0;
    private static final int DEVICE_HYBRID = 1;
    private static final int DEVICE_TABLET = 2;

    private static volatile int sDeviceType = -1;

    private ScreenType() {
    }

    private static int getScreenType(@NonNull Context context) {
        if (sDeviceType == -1) {
            final WindowManager wm = context.getSystemService(WindowManager.class);
            final DisplayMetrics dm = context.getResources().getDisplayMetrics();
            final float density = dm != null && dm.density > 0f ? dm.density : 1f;
            final int widthPx;
            final int heightPx;
            if (wm != null && wm.getMaximumWindowMetrics() != null) {
                widthPx = wm.getMaximumWindowMetrics().getBounds().width();
                heightPx = wm.getMaximumWindowMetrics().getBounds().height();
            } else if (dm != null) {
                widthPx = dm.widthPixels;
                heightPx = dm.heightPixels;
            } else {
                widthPx = 0;
                heightPx = 0;
            }
            final float shortSideDp = Math.min(widthPx, heightPx) / density;
            if (shortSideDp < 600f) {
                sDeviceType = DEVICE_PHONE;
            } else if (shortSideDp < 720f) {
                sDeviceType = DEVICE_HYBRID;
            } else {
                sDeviceType = DEVICE_TABLET;
            }
        }
        return sDeviceType;
    }

    public static boolean isPhone(@NonNull Context context) {
        return getScreenType(context) == DEVICE_PHONE;
    }

    public static boolean isHybrid(@NonNull Context context) {
        return getScreenType(context) == DEVICE_HYBRID;
    }

    public static boolean isTablet(@NonNull Context context) {
        return getScreenType(context) == DEVICE_TABLET;
    }
}
