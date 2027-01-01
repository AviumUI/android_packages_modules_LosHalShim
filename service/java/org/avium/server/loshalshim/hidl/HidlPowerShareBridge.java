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

package org.avium.server.loshalshim.hidl;

import android.os.HwParcel;
import android.os.RemoteException;

import androidx.annotation.Nullable;

import org.avium.loshalshim.internal.hidl.HidlVendorHelper;

import vendor.lineage.powershare.IPowerShare;

/**
 * Bridges legacy {@code vendor.lineage.powershare@1.0::IPowerShare} HIDL HAL
 * onto the VINTF AIDL {@link IPowerShare} interface.
 */
public final class HidlPowerShareBridge extends IPowerShare.Default {
    private static final String FQ_NAME = "vendor.lineage.powershare@1.0::IPowerShare";

    private static final int CODE_IS_ENABLED = 1;
    private static final int CODE_SET_ENABLED = 2;
    private static final int CODE_GET_MIN_BATTERY = 3;
    private static final int CODE_SET_MIN_BATTERY = 4;

    private final HidlVendorHelper mHelper;

    /**
     * Creates a new HIDL PowerShare fallback bridge.
     *
     * @param onDeath optional callback invoked when the remote HIDL service dies
     */
    public HidlPowerShareBridge(@Nullable Runnable onDeath) {
        mHelper = new HidlVendorHelper(FQ_NAME, HidlVendorHelper.DEFAULT_INSTANCE, onDeath);
    }

    /**
     * Returns {@code true} if the legacy HIDL PowerShare HAL is available.
     */
    public boolean isAvailable() {
        return mHelper.isAvailable();
    }

    @Override
    public boolean isEnabled() throws RemoteException {
        return Boolean.TRUE.equals(
                mHelper.transact(CODE_IS_ENABLED, null, HwParcel::readBool));
    }

    @Override
    public void setEnabled(boolean enable) throws RemoteException {
        // HIDL IPowerShare.setEnabled returns the resulting enabled state (not an error flag).
        mHelper.transact(
                CODE_SET_ENABLED,
                req -> req.writeBool(enable),
                HwParcel::readBool);
    }

    @Override
    public int getMinBattery() throws RemoteException {
        return mHelper.transact(CODE_GET_MIN_BATTERY, null, HwParcel::readInt32);
    }

    @Override
    public void setMinBattery(int minBattery) throws RemoteException {
        mHelper.transact(
                CODE_SET_MIN_BATTERY,
                req -> req.writeInt32(minBattery),
                HwParcel::readInt32);
    }

    /**
     * Releases any linked {@link android.os.IHwBinder.DeathRecipient}.
     */
    public void close() {
        mHelper.close();
    }
}
