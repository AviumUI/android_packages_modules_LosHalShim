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

import android.os.RemoteException;

import androidx.annotation.Nullable;

import org.avium.loshalshim.internal.hidl.HidlVendorHelper;

import vendor.lineage.health.FastChargeMode;
import vendor.lineage.health.IFastCharge;

/**
 * Bridges legacy binary {@code vendor.lineage.fastcharge@1.0::IFastCharge} HIDL HAL
 * ({@code isEnabled()} / {@code setEnabled(bool)}) onto the VINTF AIDL
 * {@link IFastCharge} interface ({@link FastChargeMode#NONE} and
 * {@link FastChargeMode#FAST_CHARGE}).
 */
public final class HidlFastChargeBridge extends IFastCharge.Default {
    private static final String FQ_NAME = "vendor.lineage.fastcharge@1.0::IFastCharge";
    private static final long SUPPORTED_MODES =
            FastChargeMode.NONE | FastChargeMode.FAST_CHARGE;

    private final HidlVendorHelper mHelper;

    /**
     * Creates a new HIDL FastCharge fallback bridge.
     *
     * @param onDeath optional callback invoked when the remote HIDL service dies
     */
    public HidlFastChargeBridge(@Nullable Runnable onDeath) {
        mHelper = new HidlVendorHelper(FQ_NAME, HidlVendorHelper.DEFAULT_INSTANCE, onDeath);
    }

    /**
     * Returns {@code true} if the legacy HIDL FastCharge HAL is available.
     */
    public boolean isAvailable() {
        return mHelper.isAvailable();
    }

    @Override
    public long getSupportedFastChargeModes() throws RemoteException {
        if (!mHelper.isAvailable()) {
            throw new RemoteException(FQ_NAME + " is unavailable");
        }
        return SUPPORTED_MODES;
    }

    @Override
    public int getFastChargeMode() throws RemoteException {
        return mHelper.callIsEnabled() ? FastChargeMode.FAST_CHARGE : FastChargeMode.NONE;
    }

    @Override
    public int setFastChargeMode(int mode) throws RemoteException {
        final boolean enable = (mode != FastChargeMode.NONE);
        mHelper.callSetEnabledRaw(enable);
        return getFastChargeMode();
    }

    /**
     * Releases any linked {@link android.os.IHwBinder.DeathRecipient}.
     */
    public void close() {
        mHelper.close();
    }
}
