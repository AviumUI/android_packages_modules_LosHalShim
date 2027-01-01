/*
 * SPDX-FileCopyrightText: 2016 The CyanogenMod Project
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */
package org.avium.server.loshalshim.display;

import static org.avium.loshalshim.hardware.LiveDisplayManager.MODE_FIRST;
import static org.avium.loshalshim.hardware.LiveDisplayManager.MODE_LAST;
import static org.avium.loshalshim.hardware.LiveDisplayManager.MODE_OFF;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.hardware.display.DisplayManager;
import android.net.Uri;
import android.os.Handler;
import android.os.IBinder;
import android.os.PowerManager.ServiceType;
import android.os.PowerManagerInternal;
import android.os.PowerSaveState;
import android.os.Process;
import android.os.UserHandle;
import android.util.Log;
import android.view.Display;

import com.android.server.LocalServices;
import com.android.server.ServiceThread;

import org.avium.loshalshim.app.LineageContextConstants;
import org.avium.loshalshim.hardware.HSIC;
import org.avium.loshalshim.hardware.ILiveDisplayService;
import org.avium.loshalshim.hardware.LiveDisplayConfig;
import org.avium.loshalshim.providers.LineageSettings;
import org.avium.loshalshim.internal.hal.LosHalShimResources;

import org.avium.server.loshalshim.LineageSystemService;
import org.avium.server.loshalshim.common.LosHalShimSettingsStore;
import org.avium.server.loshalshim.common.LosHalShimUiController;
import org.avium.server.loshalshim.common.UserContentObserver;
import org.avium.server.loshalshim.display.TwilightTracker.TwilightListener;
import org.avium.server.loshalshim.display.TwilightTracker.TwilightState;

import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

/**
 * LiveDisplay is an advanced set of features for improving
 * display quality under various ambient conditions.
 *
 * The service is constructed with a set of LiveDisplayFeatures
 * which provide capabilities such as outdoor mode, night mode,
 * and calibration. It interacts with LineageHardwareService to relay
 * changes down to the lower layers.
 */
public class LiveDisplayService extends LineageSystemService {

    private static final String TAG = "LiveDisplay";

    private final Context mContext;
    private final Handler mHandler;
    private final ServiceThread mHandlerThread;

    private DisplayManager mDisplayManager;
    private volatile ModeObserver mModeObserver;
    private final TwilightTracker mTwilightTracker;

    private boolean mAwaitingNudge = true;
    private boolean mSunset = false;

    private final List<LiveDisplayFeature> mFeatures = new ArrayList<LiveDisplayFeature>();

    private volatile ColorTemperatureController mCTC;
    private volatile DisplayHardwareController mDHC;
    private volatile OutdoorModeController mOMC;
    private volatile PictureAdjustmentController mPAC;

    private volatile LiveDisplayConfig mConfig;

    static int MODE_CHANGED = 1;
    static int DISPLAY_CHANGED = 2;
    static int TWILIGHT_CHANGED = 4;
    static int ALL_CHANGED = 255;

    // PowerManager ServiceType to use when we're only
    // interested in gleaning global battery saver state.
    private static final int SERVICE_TYPE_DUMMY = ServiceType.LOCATION;

    static class State {
        public boolean mLowPowerMode = false;
        public boolean mScreenOn = false;
        public int mMode = -1;
        public TwilightState mTwilight = null;

        @Override
        public String toString() {
            return String.format(Locale.US,
                    "[mLowPowerMode=%b, mScreenOn=%b, mMode=%d, mTwilight=%s",
                    mLowPowerMode, mScreenOn, mMode,
                    (mTwilight == null ? "NULL" : mTwilight.toString()));
        }
    }

    private final State mState = new State();

    public LiveDisplayService(Context context) {
        super(context);

        mContext = context;

        mHandlerThread = new ServiceThread(TAG,
                Process.THREAD_PRIORITY_DEFAULT, false /*allowIo*/);
        mHandlerThread.start();
        mHandler = new Handler(mHandlerThread.getLooper());

        mTwilightTracker = new TwilightTracker(context, mHandlerThread.getLooper());
    }

    @Override
    public String getFeatureDeclaration() {
        return LineageContextConstants.Features.LIVEDISPLAY;
    }

    @Override
    public boolean isCoreService() {
        return false;
    }

    @Override
    public void onStart() {
        publishBinderService(LineageContextConstants.LINEAGE_LIVEDISPLAY_SERVICE, mBinder);
    }

    @Override
    public void onBootPhase(int phase) {
        if (phase == PHASE_BOOT_COMPLETED) {
            if (!LosHalShimResources.getBoolean(mContext, "config_enableLiveDisplay", true)) {
                Log.i(TAG, "LiveDisplay disabled via config_enableLiveDisplay");
                mHandler.post(() -> LosHalShimUiController.syncAll(mContext));
                return;
            }

            mAwaitingNudge = getSunsetCounter() < 1;

            mDHC = new DisplayHardwareController(mContext, mHandler);
            mFeatures.add(mDHC);

            mCTC = new ColorTemperatureController(mContext, mHandler, mDHC);
            mFeatures.add(mCTC);

            mOMC = new OutdoorModeController(mContext, mHandler);
            mFeatures.add(mOMC);

            mPAC = new PictureAdjustmentController(mContext, mHandler);
            mFeatures.add(mPAC);

            // Get capabilities, throw out any unused features
            final BitSet capabilities = new BitSet();
            for (Iterator<LiveDisplayFeature> it = mFeatures.iterator(); it.hasNext();) {
                final LiveDisplayFeature feature = it.next();
                if (!feature.getCapabilities(capabilities)) {
                    it.remove();
                }
            }

            // static config
            int defaultMode = LosHalShimResources.getInteger(
                    mContext, "config_defaultLiveDisplayMode",
                    org.avium.loshalshim.hardware.LiveDisplayManager.MODE_AUTO);

            mConfig = new LiveDisplayConfig(capabilities, defaultMode,
                    mCTC.getDefaultDayTemperature(), mCTC.getDefaultNightTemperature(),
                    mOMC.getDefaultAutoOutdoorMode(), mDHC.getDefaultAutoContrast(),
                    mDHC.getDefaultCABC(), mDHC.getDefaultColorEnhancement(),
                    mCTC.getColorTemperatureRange(), mCTC.getColorBalanceRange(),
                    mPAC.getHueRange(), mPAC.getSaturationRange(),
                    mPAC.getIntensityRange(), mPAC.getContrastRange(),
                    mPAC.getSaturationThresholdRange());

            // listeners
            mDisplayManager = (DisplayManager) getContext().getSystemService(
                    Context.DISPLAY_SERVICE);
            mDisplayManager.registerDisplayListener(mDisplayListener, null);
            mState.mScreenOn = isScreenOn();

            PowerManagerInternal pmi = LocalServices.getService(PowerManagerInternal.class);
            pmi.registerLowPowerModeObserver(mLowPowerModeListener);
            // ServiceType does not matter when retrieving global saver mode.
            mState.mLowPowerMode =
                    pmi.getLowPowerState(SERVICE_TYPE_DUMMY).globalBatterySaverEnabled;

            mTwilightTracker.registerListener(mTwilightListener, mHandler);
            mState.mTwilight = mTwilightTracker.getCurrentState();

            if (mConfig.hasModeSupport()) {
                mModeObserver = new ModeObserver(mHandler);
                mState.mMode = mModeObserver.getMode();
            }

            // start and update all features
            for (int i = 0; i < mFeatures.size(); i++) {
                mFeatures.get(i).start();
            }

            updateFeatures(ALL_CHANGED);

            Intent intent = new Intent(org.avium.loshalshim.content.Intent.ACTION_INITIALIZE_LIVEDISPLAY);
            intent.setPackage("com.android.systemui");
            mContext.sendBroadcastAsUser(intent, UserHandle.SYSTEM, android.Manifest.permission.WRITE_SECURE_SETTINGS);
            mHandler.post(() -> LosHalShimUiController.syncAll(mContext));
        }
    }

    private void updateFeatures(final int flags) {
        mHandler.post(() -> {
            for (int i = 0; i < mFeatures.size(); i++) {
                mFeatures.get(i).update(flags, mState);
            }
        });
    }

    private final IBinder mBinder = new ILiveDisplayService.Stub() {

        @Override
        public LiveDisplayConfig getConfig() {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            return mConfig;
        }

        @Override
        public int getMode() {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            final LiveDisplayConfig cfg = mConfig;
            final ModeObserver obs = mModeObserver;
            if (cfg != null && obs != null && cfg.hasModeSupport()) {
                return obs.getMode();
            } else {
                return MODE_OFF;
            }
        }

        @Override
        public boolean setMode(int mode) {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            mContext.enforceCallingOrSelfPermission(
                    org.avium.loshalshim.Manifest.permission.MANAGE_LIVEDISPLAY, null);
            final LiveDisplayConfig cfg = mConfig;
            final ModeObserver obs = mModeObserver;
            if (cfg == null || obs == null || !cfg.hasModeSupport()) {
                return false;
            }
            return obs.setMode(mode);
        }

        @Override
        public float[] getColorAdjustment() {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            final DisplayHardwareController dhc = mDHC;
            return dhc != null ? dhc.getColorAdjustment() : new float[] { 1.0f, 1.0f, 1.0f };
        }

        @Override
        public boolean setColorAdjustment(float[] adj) {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            mContext.enforceCallingOrSelfPermission(
                    org.avium.loshalshim.Manifest.permission.MANAGE_LIVEDISPLAY, null);
            final DisplayHardwareController dhc = mDHC;
            return dhc != null && dhc.setColorAdjustment(adj);
        }

        @Override
        public boolean isAutoContrastEnabled() {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            final DisplayHardwareController dhc = mDHC;
            return dhc != null && dhc.isAutoContrastEnabled();
        }

        @Override
        public boolean setAutoContrastEnabled(boolean enabled) {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            mContext.enforceCallingOrSelfPermission(
                    org.avium.loshalshim.Manifest.permission.MANAGE_LIVEDISPLAY, null);
            final DisplayHardwareController dhc = mDHC;
            return dhc != null && dhc.setAutoContrastEnabled(enabled);
        }

        @Override
        public boolean isCABCEnabled() {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            final DisplayHardwareController dhc = mDHC;
            return dhc != null && dhc.isCABCEnabled();
        }

        @Override
        public boolean setCABCEnabled(boolean enabled) {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            mContext.enforceCallingOrSelfPermission(
                    org.avium.loshalshim.Manifest.permission.MANAGE_LIVEDISPLAY, null);
            final DisplayHardwareController dhc = mDHC;
            return dhc != null && dhc.setCABCEnabled(enabled);
        }

        @Override
        public boolean isColorEnhancementEnabled() {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            final DisplayHardwareController dhc = mDHC;
            return dhc != null && dhc.isColorEnhancementEnabled();
        }

        @Override
        public boolean setColorEnhancementEnabled(boolean enabled) {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            mContext.enforceCallingOrSelfPermission(
                    org.avium.loshalshim.Manifest.permission.MANAGE_LIVEDISPLAY, null);
            final DisplayHardwareController dhc = mDHC;
            return dhc != null && dhc.setColorEnhancementEnabled(enabled);
        }

        @Override
        public boolean isAutomaticOutdoorModeEnabled() {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            final OutdoorModeController omc = mOMC;
            return omc != null && omc.isAutomaticOutdoorModeEnabled();
        }

        @Override
        public boolean setAutomaticOutdoorModeEnabled(boolean enabled) {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            mContext.enforceCallingOrSelfPermission(
                    org.avium.loshalshim.Manifest.permission.MANAGE_LIVEDISPLAY, null);
            final OutdoorModeController omc = mOMC;
            return omc != null && omc.setAutomaticOutdoorModeEnabled(enabled);
        }

        @Override
        public int getDayColorTemperature() {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            final ColorTemperatureController ctc = mCTC;
            return ctc != null ? ctc.getDayColorTemperature() : -1;
        }

        @Override
        public boolean setDayColorTemperature(int temperature) {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            mContext.enforceCallingOrSelfPermission(
                    org.avium.loshalshim.Manifest.permission.MANAGE_LIVEDISPLAY, null);
            final ColorTemperatureController ctc = mCTC;
            if (ctc == null) return false;
            ctc.setDayColorTemperature(temperature);
            return true;
        }

        @Override
        public int getNightColorTemperature() {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            final ColorTemperatureController ctc = mCTC;
            return ctc != null ? ctc.getNightColorTemperature() : -1;
        }

        @Override
        public boolean setNightColorTemperature(int temperature) {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            mContext.enforceCallingOrSelfPermission(
                    org.avium.loshalshim.Manifest.permission.MANAGE_LIVEDISPLAY, null);
            final ColorTemperatureController ctc = mCTC;
            if (ctc == null) return false;
            ctc.setNightColorTemperature(temperature);
            return true;
        }

        @Override
        public int getColorTemperature() {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            final ColorTemperatureController ctc = mCTC;
            return ctc != null ? ctc.getColorTemperature() : -1;
        }

        @Override
        public HSIC getPictureAdjustment() {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            final PictureAdjustmentController pac = mPAC;
            return pac != null ? pac.getPictureAdjustment() : null;
        }

        @Override
        public boolean setPictureAdjustment(final HSIC hsic) {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            mContext.enforceCallingOrSelfPermission(
                    org.avium.loshalshim.Manifest.permission.MANAGE_LIVEDISPLAY, null);
            final PictureAdjustmentController pac = mPAC;
            return pac != null && pac.setPictureAdjustment(hsic);
        }

        @Override
        public HSIC getDefaultPictureAdjustment() {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            final PictureAdjustmentController pac = mPAC;
            return pac != null ? pac.getDefaultPictureAdjustment() : null;
        }

        @Override
        public void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
            mContext.enforceCallingOrSelfPermission(android.Manifest.permission.DUMP, TAG);

            pw.println();
            pw.println("LiveDisplay Service State:");
            pw.println("  mState=" + mState.toString());
            final LiveDisplayConfig cfg = mConfig;
            pw.println("  mConfig=" + (cfg != null ? cfg.toString() : "null"));
            pw.println("  mAwaitingNudge=" + mAwaitingNudge);

            for (int i = 0; i < mFeatures.size(); i++) {
                mFeatures.get(i).dump(pw);
            }
        }

        @Override
        public boolean isNight() {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            final TwilightState twilight = mTwilightTracker.getCurrentState();
            return twilight != null && twilight.isNight();
        }

        @Override
        public boolean isAntiFlickerEnabled() {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            final DisplayHardwareController dhc = mDHC;
            return dhc != null && dhc.isAntiFlickerEnabled();
        }

        @Override
        public boolean setAntiFlickerEnabled(boolean enabled) {
            LosHalShimResources.enforcePrivilegedCaller(mContext, TAG);
            mContext.enforceCallingOrSelfPermission(
                    org.avium.loshalshim.Manifest.permission.MANAGE_LIVEDISPLAY, null);
            final DisplayHardwareController dhc = mDHC;
            return dhc != null && dhc.setAntiFlickerEnabled(enabled);
        }
    };

    // Listener for screen on/off events
    private final DisplayManager.DisplayListener mDisplayListener =
            new DisplayManager.DisplayListener() {
        @Override
        public void onDisplayAdded(int displayId) {
        }

        @Override
        public void onDisplayRemoved(int displayId) {
        }

        @Override
        public void onDisplayChanged(int displayId) {
            if (displayId == Display.DEFAULT_DISPLAY) {
                boolean screenOn = isScreenOn();
                if (screenOn != mState.mScreenOn) {
                    mState.mScreenOn = screenOn;
                    updateFeatures(DISPLAY_CHANGED);
                }
            }
        }
    };


    // Display postprocessing can have power impact.
    private final PowerManagerInternal.LowPowerModeListener mLowPowerModeListener =
            new PowerManagerInternal.LowPowerModeListener() {
        @Override
        public void onLowPowerModeChanged(PowerSaveState state) {
            final boolean lowPowerMode = state.globalBatterySaverEnabled;
            if (lowPowerMode != mState.mLowPowerMode) {
                mState.mLowPowerMode = lowPowerMode;
                updateFeatures(MODE_CHANGED);
            }
         }

         @Override
         public int getServiceType() {
             return SERVICE_TYPE_DUMMY;
         }
    };

    // Watch for mode changes
    private final class ModeObserver extends UserContentObserver
            implements LosHalShimSettingsStore.OnSettingChangedListener {

        private final Uri MODE_SETTING =
                LineageSettings.System.getUriFor(LineageSettings.System.DISPLAY_TEMPERATURE_MODE);

        ModeObserver(Handler handler) {
            super(handler);

            LosHalShimSettingsStore.registerListener(handler, this, MODE_SETTING);
            observe();
        }

        @Override
        public void onSettingChanged(Uri uri) {
            update();
        }

        @Override
        protected void update() {
            int mode = getMode();
            if (mode != mState.mMode) {
                mState.mMode = mode;

                updateFeatures(MODE_CHANGED);
            }
        }

        int getMode() {
            return getInt(LineageSettings.System.DISPLAY_TEMPERATURE_MODE,
                    mConfig.getDefaultMode());
        }

        boolean setMode(int mode) {
            if (mConfig.hasFeature(mode) && mode >= MODE_FIRST && mode <= MODE_LAST) {
                putInt(LineageSettings.System.DISPLAY_TEMPERATURE_MODE, mode);
                if (mode != mConfig.getDefaultMode()) {
                    stopNudgingMe();
                }
                return true;
            }
            return false;
        }
    }

    // Night watchman
    private final TwilightListener mTwilightListener = new TwilightListener() {
        @Override
        public void onTwilightStateChanged() {
            mState.mTwilight = mTwilightTracker.getCurrentState();
            updateFeatures(TWILIGHT_CHANGED);
            nudge();
        }
    };

    private boolean isScreenOn() {
        if (mDisplayManager == null) return false;
        Display d = mDisplayManager.getDisplay(Display.DEFAULT_DISPLAY);
        return d != null && d.getState() == Display.STATE_ON;
    }

    private int getSunsetCounter() {
        // Counter used to determine when we should tell the user about this feature.
        // If it's not used after 3 sunsets, we'll show the hint once.
        return getInt(LineageSettings.System.LIVE_DISPLAY_HINTED, -3);
    }

    private void updateSunsetCounter(int count) {
        putInt(LineageSettings.System.LIVE_DISPLAY_HINTED, count);
        mAwaitingNudge = count < 1;
    }

    private void stopNudgingMe() {
        if (mAwaitingNudge) {
            updateSunsetCounter(1);
        }
    }

    /**
     * Show a friendly notification to the user about the potential benefits of decreasing
     * blue light at night. Do this only once if the feature has not been used after
     * three sunsets. It would be great to enable this by default, but we don't want
     * the change of screen color to be considered a "bug" by a user who doesn't
     * understand what's happening.
     *
     * @param state
     */
    private void nudge() {
        final TwilightState twilight = mTwilightTracker.getCurrentState();
        if (!mAwaitingNudge || twilight == null) {
            return;
        }

        int counter = getSunsetCounter();

        // check if we should send the hint only once after sunset
        boolean transition = twilight.isNight() && !mSunset;
        mSunset = twilight.isNight();
        if (!transition) {
            return;
        }

        if (counter <= 0) {
            counter++;
            updateSunsetCounter(counter);
        }
        if (counter == 0) {
            //show the notification and don't come back here
            final Intent intent = new Intent()
                    .setClassName("org.avium.loshalshim.settings",
                            "org.avium.loshalshim.settings.LiveDisplayActivity")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            PendingIntent result = PendingIntent.getActivityAsUser(mContext, 0, intent,
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT,
                    null, UserHandle.CURRENT);
            final String channelId = "LosHalShimLiveDisplay";
            final String title = LosHalShimResources.getString(
                    mContext, "live_display_title", "LiveDisplay");
            final String hint = LosHalShimResources.getString(
                    mContext, "live_display_hint",
                    "LiveDisplay can help reduce eyestrain and help you sleep at night.");
            NotificationManager nm =
                    (NotificationManager) mContext.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm.getNotificationChannel(channelId) == null) {
                NotificationChannel ch = new NotificationChannel(
                        channelId, title, NotificationManager.IMPORTANCE_LOW);
                ch.setBlockable(true);
                nm.createNotificationChannel(ch);
            }
            Notification.Builder builder = new Notification.Builder(mContext, channelId)
                    .setContentTitle(title)
                    .setContentText(hint)
                    .setSmallIcon(LosHalShimResources.getIcon(mContext, "ic_livedisplay_notif"))
                    .setStyle(new Notification.BigTextStyle().bigText(hint))
                    .setContentIntent(result)
                    .setAutoCancel(true);
            nm.notifyAsUser(null, 1, builder.build(), UserHandle.CURRENT);

            updateSunsetCounter(1);
        }
    }

    private int getInt(String setting, int defValue) {
        String val = LosHalShimSettingsStore.getString(setting, UserHandle.USER_CURRENT);
        if (val == null) return defValue;
        try {
            return Integer.parseInt(val);
        } catch (NumberFormatException e) {
            return defValue;
        }
    }

    private void putInt(String setting, int value) {
        LosHalShimSettingsStore.putString(setting, Integer.toString(value),
                UserHandle.USER_CURRENT);
    }
}
