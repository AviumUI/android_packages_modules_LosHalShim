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
import android.os.Bundle;
import android.os.UserHandle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Base {@link BroadcastReceiver} for LineageOS Parts apps providing dynamic summaries for
 * {@link RemotePreference} entries.
 */
public abstract class RemotePreferenceUpdater extends BroadcastReceiver {

    @Nullable
    protected String getSummary(@NonNull Context context, @NonNull String key) {
        return null;
    }

    protected boolean fillResultExtras(
            @NonNull Context context, @NonNull String key, @NonNull Bundle bundle) {
        final String summary = getSummary(context, key);
        if (summary != null) {
            bundle.putString(RemotePreference.EXTRA_SUMMARY, summary);
            return true;
        }
        return false;
    }

    @Override
    public void onReceive(@NonNull Context context, @Nullable Intent intent) {
        if (intent == null
                || !RemotePreference.ACTION_UPDATE_PREFERENCE.equals(intent.getAction())) {
            return;
        }
        final String key = intent.getStringExtra(RemotePreference.EXTRA_KEY);
        if (key == null) {
            return;
        }
        final Bundle bundle = getResultExtras(true);
        if (bundle != null && fillResultExtras(context, key, bundle)) {
            setResult(Activity.RESULT_OK, null, bundle);
        }
    }

    /**
     * Notifies any listening {@link RemotePreference} instances that the preference for
     * {@code key} should refresh its state.
     */
    public static void notifyChanged(@NonNull Context context, @NonNull String key) {
        final Intent intent = new Intent(RemotePreference.ACTION_REFRESH_PREFERENCE);
        intent.putExtra(RemotePreference.EXTRA_KEY, key);
        context.sendBroadcastAsUser(intent, UserHandle.CURRENT);
    }
}
