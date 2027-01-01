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

package org.avium.loshalshim.internal.hidl;

import android.os.HwParcel;
import android.os.RemoteException;
import android.os.ServiceSpecificException;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import vendor.lineage.touch.Gesture;
import vendor.lineage.touch.IGloveMode;
import vendor.lineage.touch.IHighTouchPollingRate;
import vendor.lineage.touch.IKeyDisabler;
import vendor.lineage.touch.IKeySwapper;
import vendor.lineage.touch.IStylusMode;
import vendor.lineage.touch.ITouchscreenGesture;

/**
 * Bridges legacy {@code vendor.lineage.touch@1.0} HIDL HALs onto the VINTF AIDL
 * {@code vendor.lineage.touch.*} interfaces.
 *
 * @hide
 */
public final class HidlTouchBridge {

    private static final String FQ_GLOVE_MODE =
            "vendor.lineage.touch@1.0::IGloveMode";
    private static final String FQ_HIGH_TOUCH_POLLING_RATE =
            "vendor.lineage.touch@1.0::IHighTouchPollingRate";
    private static final String FQ_KEY_DISABLER =
            "vendor.lineage.touch@1.0::IKeyDisabler";
    private static final String FQ_KEY_SWAPPER =
            "vendor.lineage.touch@1.0::IKeySwapper";
    private static final String FQ_STYLUS_MODE =
            "vendor.lineage.touch@1.0::IStylusMode";
    private static final String FQ_TOUCHSCREEN_GESTURE =
            "vendor.lineage.touch@1.0::ITouchscreenGesture";

    private final HidlVendorHelper mGloveModeHelper =
            new HidlVendorHelper(FQ_GLOVE_MODE);
    private final HidlVendorHelper mHighTouchPollingRateHelper =
            new HidlVendorHelper(FQ_HIGH_TOUCH_POLLING_RATE);
    private final HidlVendorHelper mKeyDisablerHelper =
            new HidlVendorHelper(FQ_KEY_DISABLER);
    private final HidlVendorHelper mKeySwapperHelper =
            new HidlVendorHelper(FQ_KEY_SWAPPER);
    private final HidlVendorHelper mStylusModeHelper =
            new HidlVendorHelper(FQ_STYLUS_MODE);
    private final HidlVendorHelper mTouchscreenGestureHelper =
            new HidlVendorHelper(FQ_TOUCHSCREEN_GESTURE);

    private final IGloveMode mGloveMode = new IGloveMode.Default() {
        @Override
        public boolean getEnabled() throws RemoteException {
            return mGloveModeHelper.callIsEnabled();
        }

        @Override
        public void setEnabled(boolean enabled) throws RemoteException {
            mGloveModeHelper.callSetEnabledStrict(enabled);
        }
    };

    private final IHighTouchPollingRate mHighTouchPollingRate =
            new IHighTouchPollingRate.Default() {
        @Override
        public boolean getEnabled() throws RemoteException {
            return mHighTouchPollingRateHelper.callIsEnabled();
        }

        @Override
        public void setEnabled(boolean enabled) throws RemoteException {
            mHighTouchPollingRateHelper.callSetEnabledStrict(enabled);
        }
    };

    private final IKeyDisabler mKeyDisabler = new IKeyDisabler.Default() {
        @Override
        public boolean getEnabled() throws RemoteException {
            return mKeyDisablerHelper.callIsEnabled();
        }

        @Override
        public void setEnabled(boolean enabled) throws RemoteException {
            mKeyDisablerHelper.callSetEnabledStrict(enabled);
        }
    };

    private final IKeySwapper mKeySwapper = new IKeySwapper.Default() {
        @Override
        public boolean getEnabled() throws RemoteException {
            return mKeySwapperHelper.callIsEnabled();
        }

        @Override
        public void setEnabled(boolean enabled) throws RemoteException {
            mKeySwapperHelper.callSetEnabledStrict(enabled);
        }
    };

    private final IStylusMode mStylusMode = new IStylusMode.Default() {
        @Override
        public boolean getEnabled() throws RemoteException {
            return mStylusModeHelper.callIsEnabled();
        }

        @Override
        public void setEnabled(boolean enabled) throws RemoteException {
            mStylusModeHelper.callSetEnabledStrict(enabled);
        }
    };

    private final ITouchscreenGesture mTouchscreenGesture = new ITouchscreenGesture.Default() {
        private static final int CODE_GET_SUPPORTED_GESTURES = 1;
        private static final int CODE_SET_GESTURE_ENABLED = 2;

        @Override
        public Gesture[] getSupportedGestures() throws RemoteException {
            return mTouchscreenGestureHelper.transact(
                    CODE_GET_SUPPORTED_GESTURES, null, HidlVendorHelper::readGestureVector);
        }

        @Override
        public void setGestureEnabled(@NonNull Gesture gesture, boolean enabled)
                throws RemoteException {
            if (gesture == null) {
                throw new IllegalArgumentException("gesture must not be null");
            }
            final boolean ok = Boolean.TRUE.equals(mTouchscreenGestureHelper.transact(
                    CODE_SET_GESTURE_ENABLED,
                    req -> {
                        HidlVendorHelper.writeGesture(req, gesture);
                        req.writeBool(enabled);
                    },
                    HwParcel::readBool));
            if (!ok) {
                throw new ServiceSpecificException(-1,
                        FQ_TOUCHSCREEN_GESTURE + ".setGestureEnabled returned false");
            }
        }
    };

    /** Returns an AIDL-compatible proxy for HIDL {@code IGloveMode}, or {@code null}. */
    @Nullable
    public IGloveMode getGloveMode() {
        return mGloveModeHelper.isAvailable() ? mGloveMode : null;
    }

    /** Returns an AIDL-compatible proxy for HIDL {@code IHighTouchPollingRate}, or {@code null}. */
    @Nullable
    public IHighTouchPollingRate getHighTouchPollingRate() {
        return mHighTouchPollingRateHelper.isAvailable() ? mHighTouchPollingRate : null;
    }

    /** Returns an AIDL-compatible proxy for HIDL {@code IKeyDisabler}, or {@code null}. */
    @Nullable
    public IKeyDisabler getKeyDisabler() {
        return mKeyDisablerHelper.isAvailable() ? mKeyDisabler : null;
    }

    /** Returns an AIDL-compatible proxy for HIDL {@code IKeySwapper}, or {@code null}. */
    @Nullable
    public IKeySwapper getKeySwapper() {
        return mKeySwapperHelper.isAvailable() ? mKeySwapper : null;
    }

    /** Returns an AIDL-compatible proxy for HIDL {@code IStylusMode}, or {@code null}. */
    @Nullable
    public IStylusMode getStylusMode() {
        return mStylusModeHelper.isAvailable() ? mStylusMode : null;
    }

    /** Returns an AIDL-compatible proxy for HIDL {@code ITouchscreenGesture}, or {@code null}. */
    @Nullable
    public ITouchscreenGesture getTouchscreenGesture() {
        return mTouchscreenGestureHelper.isAvailable() ? mTouchscreenGesture : null;
    }

    /** Releases all active HIDL death recipients held by this bridge. */
    public void close() {
        mGloveModeHelper.close();
        mHighTouchPollingRateHelper.close();
        mKeyDisablerHelper.close();
        mKeySwapperHelper.close();
        mStylusModeHelper.close();
        mTouchscreenGestureHelper.close();
    }
}
