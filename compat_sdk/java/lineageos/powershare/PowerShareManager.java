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

package lineageos.powershare;

import android.content.Context;

import androidx.annotation.NonNull;

import java.util.Objects;

/**
 * Compatibility bridge for {@code lineageos.powershare.PowerShareManager}
 * delegating directly to {@link org.avium.loshalshim.powershare.PowerShareManager}.
 */
public final class PowerShareManager {
    private static PowerShareManager sInstance;
    private final org.avium.loshalshim.powershare.PowerShareManager mDelegate;

    private PowerShareManager(@NonNull Context context) {
        final Context appContext = context.getApplicationContext();
        mDelegate = org.avium.loshalshim.powershare.PowerShareManager.getInstance(
                appContext != null ? appContext : context);
    }

    /**
     * Returns the singleton {@link PowerShareManager} instance.
     */
    @NonNull
    public static synchronized PowerShareManager getInstance(@NonNull Context context) {
        Objects.requireNonNull(context, "context");
        if (sInstance == null) {
            sInstance = new PowerShareManager(context);
        }
        return sInstance;
    }

    public boolean isSupported() {
        return mDelegate.isSupported();
    }

    public boolean isEnabled() {
        return mDelegate.isEnabled();
    }

    public boolean setEnabled(boolean enable) {
        return mDelegate.setEnabled(enable);
    }

    public int getMinBattery() {
        return mDelegate.getMinBattery();
    }

    public int setMinBattery(int minBattery) {
        return mDelegate.setMinBattery(minBattery);
    }
}
