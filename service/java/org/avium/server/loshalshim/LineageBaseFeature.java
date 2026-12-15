/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-FileCopyrightText: 2026 The AviumUI Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.server.loshalshim;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.UserHandle;

import org.avium.loshalshim.providers.LineageSettings;
import org.avium.server.loshalshim.common.LosHalShimSettingsStore;
import org.avium.server.loshalshim.common.UserContentObserver;

import java.io.PrintWriter;

public abstract class LineageBaseFeature {
    protected final Context mContext;
    protected final Handler mHandler;
    protected SettingsObserver mSettingsObserver;

    public LineageBaseFeature(Context context, Handler handler) {
        mContext = context;
        mHandler = handler;
    }

    public abstract void onStart();

    protected abstract void onSettingsChanged(Uri uri);

    public abstract void dump(PrintWriter pw);

    public void start() {
        if (mSettingsObserver == null) {
            mSettingsObserver = new SettingsObserver(mHandler);
            onStart();
        }
    }

    protected final void registerSettings(Uri... settings) {
        mSettingsObserver.register(settings);
    }

    protected final boolean getBoolean(String setting, boolean defaultValue) {
        return LineageSettings.System.getIntForUser(mContext.getContentResolver(),
                setting, (defaultValue ? 1 : 0), UserHandle.USER_CURRENT) == 1;
    }

    protected final void putBoolean(String setting, boolean value) {
        LineageSettings.System.putIntForUser(mContext.getContentResolver(),
                setting, (value ? 1 : 0), UserHandle.USER_CURRENT);
    }

    protected final int getInt(String setting, int defaultValue) {
        return LineageSettings.System.getIntForUser(mContext.getContentResolver(),
                setting, defaultValue, UserHandle.USER_CURRENT);
    }

    protected final void putInt(String setting, int value) {
        LineageSettings.System.putIntForUser(mContext.getContentResolver(),
                setting, value, UserHandle.USER_CURRENT);
    }

    protected final String getString(String setting) {
        return LineageSettings.System.getStringForUser(mContext.getContentResolver(),
                setting, UserHandle.USER_CURRENT);
    }

    protected final void putString(String setting, String value) {
        LineageSettings.System.putStringForUser(mContext.getContentResolver(),
                setting, value, UserHandle.USER_CURRENT);
    }

    public void onDestroy() {
        if (mSettingsObserver != null) {
            mSettingsObserver.unregister();
        }
    }

    final class SettingsObserver extends UserContentObserver
            implements LosHalShimSettingsStore.OnSettingChangedListener {
        private final Handler mObserverHandler;

        public SettingsObserver(Handler handler) {
            super(handler);
            mObserverHandler = handler;
        }

        public void register(Uri... uris) {
            LosHalShimSettingsStore.registerListener(mObserverHandler, this, uris);
            observe();
        }

        public void unregister() {
            LosHalShimSettingsStore.unregisterListener(this);
            unobserve();
        }

        @Override
        protected void update() {
            onSettingsChanged(null);
        }

        @Override
        public void onSettingChanged(Uri uri) {
            onSettingsChanged(uri);
        }

        @Override
        public void onChange(boolean selfChange, Uri uri) {
            onSettingsChanged(uri);
        }
    }
}
