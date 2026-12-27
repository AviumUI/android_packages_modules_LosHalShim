/*
 * Copyright (C) 2026 The AviumUI Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.server.loshalshim.common;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Binder;
import android.util.Log;

import org.avium.loshalshim.accessories.AccessoriesInterface;
import org.avium.loshalshim.hardware.LineageHardwareManager;
import org.avium.loshalshim.hardware.LiveDisplayConfig;
import org.avium.loshalshim.hardware.LiveDisplayManager;
import org.avium.loshalshim.hardware.TouchscreenGesture;
import org.avium.loshalshim.health.HealthInterface;
import org.avium.loshalshim.powershare.PowerShareManager;

/**
 * Dynamically enables or disables each Activity inside the APEX-bundled
 * {@code org.avium.loshalshim.settings} APK based on the real vendor HALs
 * detected on the device at boot.
 */
public final class LosHalShimUiController {
    private static final String TAG = "LosHalShimUiController";
    public static final String UI_PACKAGE = "org.avium.loshalshim.settings";

    private LosHalShimUiController() {
    }

    public static void syncAll(Context context) {
        try {
            final LineageHardwareManager hw = LineageHardwareManager.getInstance(context);

            // 1. LiveDisplay & Touch Display
            LiveDisplayConfig ldCfg = LiveDisplayManager.getInstance(context).getConfig();
            boolean hasDisplay = (ldCfg != null && ldCfg.isAvailable())
                    || hw.isSupported(LineageHardwareManager.FEATURE_READING_ENHANCEMENT)
                    || hw.isSupported(LineageHardwareManager.FEATURE_HIGH_TOUCH_POLLING_RATE)
                    || hw.isSupported(LineageHardwareManager.FEATURE_HIGH_TOUCH_SENSITIVITY)
                    || hw.isSupported(LineageHardwareManager.FEATURE_TOUCH_HOVERING);
            setEnabled(context, UI_PACKAGE + ".LiveDisplayActivity", hasDisplay);

            // 2. Charging Control & Fast Charge
            HealthInterface hi = HealthInterface.getInstance(context);
            boolean hasCharging = hi != null
                    && (hi.isChargingControlSupported() || hi.isFastChargeSupported());
            setEnabled(context, UI_PACKAGE + ".ChargingControlActivity", hasCharging);

            // 3. PowerShare
            boolean hasPowerShare = PowerShareManager.getInstance(context).isSupported();
            setEnabled(context, UI_PACKAGE + ".PowerShareActivity", hasPowerShare);

            // 4. Touchscreen Gestures & Hardware Keys
            TouchscreenGesture[] gestures = hw.isSupported(
                    LineageHardwareManager.FEATURE_TOUCHSCREEN_GESTURES)
                    ? hw.getTouchscreenGestures() : null;
            boolean hasGestures = (gestures != null && gestures.length > 0)
                    || hw.isSupported(LineageHardwareManager.FEATURE_KEY_DISABLE)
                    || hw.isSupported(LineageHardwareManager.FEATURE_KEY_SWAP);
            setEnabled(context, UI_PACKAGE + ".TouchGesturesActivity", hasGestures);

            // 5. Accessories
            AccessoriesInterface ai = AccessoriesInterface.getInstance(context);
            boolean hasAccessories = ai != null && ai.checkService();
            setEnabled(context, UI_PACKAGE + ".AccessoriesActivity", hasAccessories);

            // 6. Dynamic Quick Settings TileServices
            setEnabled(context, UI_PACKAGE + ".tiles.ReadingModeTileService",
                    hw.isSupported(LineageHardwareManager.FEATURE_READING_ENHANCEMENT));
            setEnabled(context, UI_PACKAGE + ".tiles.AntiFlickerTileService",
                    ldCfg != null && ldCfg.hasFeature(LiveDisplayManager.FEATURE_ANTI_FLICKER));
            setEnabled(context, UI_PACKAGE + ".tiles.LiveDisplayTileService",
                    ldCfg != null && ldCfg.isAvailable()
                            && ldCfg.hasFeature(LiveDisplayManager.MODE_AUTO));
            setEnabled(context, UI_PACKAGE + ".tiles.PowerShareTileService", hasPowerShare);
            setEnabled(context, UI_PACKAGE + ".tiles.HighTouchPollingRateTileService",
                    hw.isSupported(LineageHardwareManager.FEATURE_HIGH_TOUCH_POLLING_RATE));
        } catch (Throwable t) {
            Log.w(TAG, "Failed syncing LosHalShimSettings activity availability", t);
        }
    }

    private static void setEnabled(Context context, String className, boolean enabled) {
        final long token = Binder.clearCallingIdentity();
        try {
            PackageManager pm = context.getPackageManager();
            ComponentName cn = new ComponentName(UI_PACKAGE, className);
            int state = enabled
                    ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                    : PackageManager.COMPONENT_ENABLED_STATE_DISABLED;
            if (pm.getComponentEnabledSetting(cn) != state) {
                pm.setComponentEnabledSetting(cn, state, PackageManager.DONT_KILL_APP);
            }
        } catch (Throwable t) {
            Log.w(TAG, "Failed setting component state for " + className, t);
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }
}
