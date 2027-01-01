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

package lineageos.preference;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.os.UserHandle;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.List;

/**
 * {@link SelfRemovingPreference} subclass that dynamically refreshes its summary and enabled state
 * from a remote Settings / Parts {@link RemotePreferenceUpdater} broadcast receiver, unregistering
 * cleanly in {@link #onDetached()} to prevent leaks.
 */
public class RemotePreference extends SelfRemovingPreference {

    private static final String TAG = "RemotePreference";

    public static final String ACTION_REFRESH_PREFERENCE =
            "lineageos.intent.action.REFRESH_PREFERENCE";
    public static final String ACTION_UPDATE_PREFERENCE =
            "lineageos.intent.action.UPDATE_PREFERENCE";

    public static final String META_REMOTE_KEY = "org.lineageos.settings.summary.key";
    public static final String META_REMOTE_RECEIVER = "org.lineageos.settings.summary.receiver";

    public static final String EXTRA_KEY = ":lineage:pref_key";
    public static final String EXTRA_SUMMARY = ":lineage:pref_summary";
    public static final String EXTRA_ENABLED = ":lineage:pref_enabled";

    private final Context mContext;
    private boolean mReceiverRegistered;

    private final BroadcastReceiver mRefreshReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent == null || !ACTION_REFRESH_PREFERENCE.equals(intent.getAction())) {
                return;
            }
            final String key = intent.getStringExtra(EXTRA_KEY);
            if (key == null || key.equals(getKey())) {
                requestRemoteUpdate();
            }
        }
    };

    public RemotePreference(
            @NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr,
            int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        mContext = context;
    }

    public RemotePreference(
            @NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        mContext = context;
    }

    public RemotePreference(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        mContext = context;
    }

    public RemotePreference(@NonNull Context context) {
        this(context, null);
    }

    public void onRemoteUpdated(@NonNull Bundle bundle) {
        if (bundle.containsKey(EXTRA_ENABLED)) {
            final boolean enabled = bundle.getBoolean(EXTRA_ENABLED, true);
            if (enabled != isAvailable()) {
                setAvailable(enabled);
            }
        }
        if (isAvailable() && bundle.containsKey(EXTRA_SUMMARY)) {
            setSummary(bundle.getString(EXTRA_SUMMARY));
        }
    }

    @Nullable
    protected String getRemoteKey(@NonNull Bundle metaData) {
        final String remoteKey = metaData.getString(META_REMOTE_KEY);
        return (remoteKey == null || remoteKey.equals(getKey())) ? getKey() : null;
    }

    @Nullable
    public Intent getReceiverIntent() {
        final Intent intent = getIntent();
        if (intent == null) {
            return null;
        }
        final PackageManager pm = mContext.getPackageManager();
        final List<ResolveInfo> results = pm.queryIntentActivitiesAsUser(
                intent, PackageManager.MATCH_SYSTEM_ONLY | PackageManager.GET_META_DATA,
                UserHandle.myUserId());
        for (ResolveInfo resolved : results) {
            final ActivityInfo info = resolved.activityInfo;
            if (info == null || info.metaData == null) {
                continue;
            }
            final String remoteKey = getRemoteKey(info.metaData);
            final String receiver = info.metaData.getString(META_REMOTE_RECEIVER);
            if (!TextUtils.isEmpty(remoteKey) && !TextUtils.isEmpty(receiver)) {
                final Intent updateIntent = new Intent(ACTION_UPDATE_PREFERENCE);
                updateIntent.setClassName(info.packageName, receiver);
                updateIntent.putExtra(EXTRA_KEY, remoteKey);
                return updateIntent;
            }
        }
        return null;
    }

    @Override
    public void onAttached() {
        super.onAttached();
        if (isAvailable()) {
            if (!mReceiverRegistered) {
                final IntentFilter filter = new IntentFilter(ACTION_REFRESH_PREFERENCE);
                mContext.registerReceiver(
                        mRefreshReceiver, filter,
                        android.Manifest.permission.WRITE_SECURE_SETTINGS, null,
                        Context.RECEIVER_EXPORTED);
                mReceiverRegistered = true;
            }
            requestRemoteUpdate();
        }
    }

    @Override
    public void onDetached() {
        if (mReceiverRegistered) {
            try {
                mContext.unregisterReceiver(mRefreshReceiver);
            } catch (IllegalArgumentException e) {
                Log.w(TAG, "Receiver already unregistered", e);
            }
            mReceiverRegistered = false;
        }
        super.onDetached();
    }

    private void requestRemoteUpdate() {
        final Intent receiverIntent = getReceiverIntent();
        if (receiverIntent == null) {
            return;
        }
        try {
            mContext.sendOrderedBroadcastAsUser(
                    receiverIntent,
                    UserHandle.CURRENT,
                    null,
                    new BroadcastReceiver() {
                        @Override
                        public void onReceive(Context context, Intent intent) {
                            final Bundle bundle = getResultExtras(true);
                            if (bundle != null && !bundle.isEmpty()) {
                                onRemoteUpdated(bundle);
                            }
                        }
                    },
                    null,
                    Activity.RESULT_OK,
                    null,
                    null);
        } catch (RuntimeException e) {
            Log.w(TAG, "Failed requesting remote preference update for " + getKey(), e);
        }
    }
}
