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

import vendor.lineage.livedisplay.DisplayMode;
import vendor.lineage.livedisplay.FloatRange;
import vendor.lineage.livedisplay.HSIC;
import vendor.lineage.livedisplay.IAdaptiveBacklight;
import vendor.lineage.livedisplay.IAntiFlicker;
import vendor.lineage.livedisplay.IAutoContrast;
import vendor.lineage.livedisplay.IColorBalance;
import vendor.lineage.livedisplay.IColorEnhancement;
import vendor.lineage.livedisplay.IDisplayColorCalibration;
import vendor.lineage.livedisplay.IDisplayModes;
import vendor.lineage.livedisplay.IPictureAdjustment;
import vendor.lineage.livedisplay.IReadingEnhancement;
import vendor.lineage.livedisplay.ISunlightEnhancement;
import vendor.lineage.livedisplay.Range;

import java.util.ArrayList;

/**
 * Bridges legacy {@code vendor.lineage.livedisplay@2.0} and {@code @2.1} HIDL HALs
 * onto the VINTF AIDL {@code vendor.lineage.livedisplay.*} interfaces.
 *
 * @hide
 */
public final class HidlLiveDisplayBridge {

    private static final String FQ_ADAPTIVE_BACKLIGHT =
            "vendor.lineage.livedisplay@2.0::IAdaptiveBacklight";
    private static final String FQ_ANTI_FLICKER =
            "vendor.lineage.livedisplay@2.1::IAntiFlicker";
    private static final String FQ_AUTO_CONTRAST =
            "vendor.lineage.livedisplay@2.0::IAutoContrast";
    private static final String FQ_COLOR_BALANCE =
            "vendor.lineage.livedisplay@2.0::IColorBalance";
    private static final String FQ_COLOR_ENHANCEMENT =
            "vendor.lineage.livedisplay@2.0::IColorEnhancement";
    private static final String FQ_DISPLAY_COLOR_CALIBRATION =
            "vendor.lineage.livedisplay@2.0::IDisplayColorCalibration";
    private static final String FQ_DISPLAY_MODES =
            "vendor.lineage.livedisplay@2.0::IDisplayModes";
    private static final String FQ_PICTURE_ADJUSTMENT =
            "vendor.lineage.livedisplay@2.0::IPictureAdjustment";
    private static final String FQ_READING_ENHANCEMENT =
            "vendor.lineage.livedisplay@2.0::IReadingEnhancement";
    private static final String FQ_SUNLIGHT_ENHANCEMENT =
            "vendor.lineage.livedisplay@2.0::ISunlightEnhancement";

    private final HidlVendorHelper mAdaptiveBacklightHelper =
            new HidlVendorHelper(FQ_ADAPTIVE_BACKLIGHT);
    private final HidlVendorHelper mAntiFlickerHelper =
            new HidlVendorHelper(FQ_ANTI_FLICKER);
    private final HidlVendorHelper mAutoContrastHelper =
            new HidlVendorHelper(FQ_AUTO_CONTRAST);
    private final HidlVendorHelper mColorBalanceHelper =
            new HidlVendorHelper(FQ_COLOR_BALANCE);
    private final HidlVendorHelper mColorEnhancementHelper =
            new HidlVendorHelper(FQ_COLOR_ENHANCEMENT);
    private final HidlVendorHelper mColorCalibrationHelper =
            new HidlVendorHelper(FQ_DISPLAY_COLOR_CALIBRATION);
    private final HidlVendorHelper mDisplayModesHelper =
            new HidlVendorHelper(FQ_DISPLAY_MODES);
    private final HidlVendorHelper mPictureAdjustmentHelper =
            new HidlVendorHelper(FQ_PICTURE_ADJUSTMENT);
    private final HidlVendorHelper mReadingEnhancementHelper =
            new HidlVendorHelper(FQ_READING_ENHANCEMENT);
    private final HidlVendorHelper mSunlightEnhancementHelper =
            new HidlVendorHelper(FQ_SUNLIGHT_ENHANCEMENT);

    private final IAdaptiveBacklight mAdaptiveBacklight = new IAdaptiveBacklight.Default() {
        @Override
        public boolean getEnabled() throws RemoteException {
            return mAdaptiveBacklightHelper.callIsEnabled();
        }

        @Override
        public void setEnabled(boolean enabled) throws RemoteException {
            mAdaptiveBacklightHelper.callSetEnabledStrict(enabled);
        }
    };

    private final IAntiFlicker mAntiFlicker = new IAntiFlicker.Default() {
        @Override
        public boolean getEnabled() throws RemoteException {
            return mAntiFlickerHelper.callIsEnabled();
        }

        @Override
        public void setEnabled(boolean enabled) throws RemoteException {
            mAntiFlickerHelper.callSetEnabledStrict(enabled);
        }
    };

    private final IAutoContrast mAutoContrast = new IAutoContrast.Default() {
        @Override
        public boolean getEnabled() throws RemoteException {
            return mAutoContrastHelper.callIsEnabled();
        }

        @Override
        public void setEnabled(boolean enabled) throws RemoteException {
            mAutoContrastHelper.callSetEnabledStrict(enabled);
        }
    };

    private final IColorEnhancement mColorEnhancement = new IColorEnhancement.Default() {
        @Override
        public boolean getEnabled() throws RemoteException {
            return mColorEnhancementHelper.callIsEnabled();
        }

        @Override
        public void setEnabled(boolean enabled) throws RemoteException {
            mColorEnhancementHelper.callSetEnabledStrict(enabled);
        }
    };

    private final IReadingEnhancement mReadingEnhancement = new IReadingEnhancement.Default() {
        @Override
        public boolean getEnabled() throws RemoteException {
            return mReadingEnhancementHelper.callIsEnabled();
        }

        @Override
        public void setEnabled(boolean enabled) throws RemoteException {
            mReadingEnhancementHelper.callSetEnabledStrict(enabled);
        }
    };

    private final ISunlightEnhancement mSunlightEnhancement = new ISunlightEnhancement.Default() {
        @Override
        public boolean getEnabled() throws RemoteException {
            return mSunlightEnhancementHelper.callIsEnabled();
        }

        @Override
        public void setEnabled(boolean enabled) throws RemoteException {
            mSunlightEnhancementHelper.callSetEnabledStrict(enabled);
        }
    };

    private final IColorBalance mColorBalance = new IColorBalance.Default() {
        private static final int CODE_GET_RANGE = 1;
        private static final int CODE_GET_BALANCE = 2;
        private static final int CODE_SET_BALANCE = 3;

        @Override
        public Range getColorBalanceRange() throws RemoteException {
            return mColorBalanceHelper.transact(
                    CODE_GET_RANGE, null, HidlVendorHelper::readRange);
        }

        @Override
        public int getColorBalance() throws RemoteException {
            return mColorBalanceHelper.transact(
                    CODE_GET_BALANCE, null, HwParcel::readInt32);
        }

        @Override
        public void setColorBalance(int value) throws RemoteException {
            final boolean ok = Boolean.TRUE.equals(mColorBalanceHelper.transact(
                    CODE_SET_BALANCE,
                    req -> req.writeInt32(value),
                    HwParcel::readBool));
            if (!ok) {
                throw new ServiceSpecificException(-1,
                        FQ_COLOR_BALANCE + ".setColorBalance returned false");
            }
        }
    };

    private final IDisplayColorCalibration mColorCalibration =
            new IDisplayColorCalibration.Default() {
        private static final int CODE_GET_MAX_VALUE = 1;
        private static final int CODE_GET_MIN_VALUE = 2;
        private static final int CODE_GET_CALIBRATION = 3;
        private static final int CODE_SET_CALIBRATION = 4;

        @Override
        public int getMaxValue() throws RemoteException {
            return mColorCalibrationHelper.transact(
                    CODE_GET_MAX_VALUE, null, HwParcel::readInt32);
        }

        @Override
        public int getMinValue() throws RemoteException {
            return mColorCalibrationHelper.transact(
                    CODE_GET_MIN_VALUE, null, HwParcel::readInt32);
        }

        @Override
        public int[] getCalibration() throws RemoteException {
            final ArrayList<Integer> list = mColorCalibrationHelper.transact(
                    CODE_GET_CALIBRATION, null, HwParcel::readInt32Vector);
            if (list == null) {
                return new int[0];
            }
            final int[] rgb = new int[list.size()];
            for (int i = 0; i < list.size(); i++) {
                final Integer v = list.get(i);
                rgb[i] = v != null ? v : 0;
            }
            return rgb;
        }

        @Override
        public void setCalibration(int[] rgb) throws RemoteException {
            if (rgb == null) {
                throw new IllegalArgumentException("rgb must not be null");
            }
            final ArrayList<Integer> list = new ArrayList<>(rgb.length);
            for (int value : rgb) {
                list.add(value);
            }
            final boolean ok = Boolean.TRUE.equals(mColorCalibrationHelper.transact(
                    CODE_SET_CALIBRATION,
                    req -> req.writeInt32Vector(list),
                    HwParcel::readBool));
            if (!ok) {
                throw new ServiceSpecificException(-1,
                        FQ_DISPLAY_COLOR_CALIBRATION + ".setCalibration returned false");
            }
        }
    };

    private final IDisplayModes mDisplayModes = new IDisplayModes.Default() {
        private static final int CODE_GET_DISPLAY_MODES = 1;
        private static final int CODE_GET_CURRENT_DISPLAY_MODE = 2;
        private static final int CODE_GET_DEFAULT_DISPLAY_MODE = 3;
        private static final int CODE_SET_DISPLAY_MODE = 4;

        @Override
        public DisplayMode[] getDisplayModes() throws RemoteException {
            return mDisplayModesHelper.transact(
                    CODE_GET_DISPLAY_MODES, null, HidlVendorHelper::readDisplayModeVector);
        }

        @Override
        public DisplayMode getCurrentDisplayMode() throws RemoteException {
            return mDisplayModesHelper.transact(
                    CODE_GET_CURRENT_DISPLAY_MODE, null, HidlVendorHelper::readDisplayMode);
        }

        @Override
        public DisplayMode getDefaultDisplayMode() throws RemoteException {
            return mDisplayModesHelper.transact(
                    CODE_GET_DEFAULT_DISPLAY_MODE, null, HidlVendorHelper::readDisplayMode);
        }

        @Override
        public void setDisplayMode(int modeID, boolean makeDefault) throws RemoteException {
            final boolean ok = Boolean.TRUE.equals(mDisplayModesHelper.transact(
                    CODE_SET_DISPLAY_MODE,
                    req -> {
                        req.writeInt32(modeID);
                        req.writeBool(makeDefault);
                    },
                    HwParcel::readBool));
            if (!ok) {
                throw new ServiceSpecificException(-1,
                        FQ_DISPLAY_MODES + ".setDisplayMode returned false");
            }
        }
    };

    private final IPictureAdjustment mPictureAdjustment = new IPictureAdjustment.Default() {
        private static final int CODE_GET_HUE_RANGE = 1;
        private static final int CODE_GET_SATURATION_RANGE = 2;
        private static final int CODE_GET_INTENSITY_RANGE = 3;
        private static final int CODE_GET_CONTRAST_RANGE = 4;
        private static final int CODE_GET_SATURATION_THRESHOLD_RANGE = 5;
        private static final int CODE_GET_PICTURE_ADJUSTMENT = 6;
        private static final int CODE_GET_DEFAULT_PICTURE_ADJUSTMENT = 7;
        private static final int CODE_SET_PICTURE_ADJUSTMENT = 8;

        @Override
        public FloatRange getHueRange() throws RemoteException {
            return mPictureAdjustmentHelper.transact(
                    CODE_GET_HUE_RANGE, null, HidlVendorHelper::readFloatRange);
        }

        @Override
        public FloatRange getSaturationRange() throws RemoteException {
            return mPictureAdjustmentHelper.transact(
                    CODE_GET_SATURATION_RANGE, null, HidlVendorHelper::readFloatRange);
        }

        @Override
        public FloatRange getIntensityRange() throws RemoteException {
            return mPictureAdjustmentHelper.transact(
                    CODE_GET_INTENSITY_RANGE, null, HidlVendorHelper::readFloatRange);
        }

        @Override
        public FloatRange getContrastRange() throws RemoteException {
            return mPictureAdjustmentHelper.transact(
                    CODE_GET_CONTRAST_RANGE, null, HidlVendorHelper::readFloatRange);
        }

        @Override
        public FloatRange getSaturationThresholdRange() throws RemoteException {
            return mPictureAdjustmentHelper.transact(
                    CODE_GET_SATURATION_THRESHOLD_RANGE, null, HidlVendorHelper::readFloatRange);
        }

        @Override
        public HSIC getPictureAdjustment() throws RemoteException {
            return mPictureAdjustmentHelper.transact(
                    CODE_GET_PICTURE_ADJUSTMENT, null, HidlVendorHelper::readHsic);
        }

        @Override
        public HSIC getDefaultPictureAdjustment() throws RemoteException {
            return mPictureAdjustmentHelper.transact(
                    CODE_GET_DEFAULT_PICTURE_ADJUSTMENT, null, HidlVendorHelper::readHsic);
        }

        @Override
        public void setPictureAdjustment(@NonNull HSIC hsic) throws RemoteException {
            if (hsic == null) {
                throw new IllegalArgumentException("hsic must not be null");
            }
            final boolean ok = Boolean.TRUE.equals(mPictureAdjustmentHelper.transact(
                    CODE_SET_PICTURE_ADJUSTMENT,
                    req -> HidlVendorHelper.writeHsic(req, hsic),
                    HwParcel::readBool));
            if (!ok) {
                throw new ServiceSpecificException(-1,
                        FQ_PICTURE_ADJUSTMENT + ".setPictureAdjustment returned false");
            }
        }
    };

    /** Returns an AIDL-compatible proxy for HIDL {@code IAdaptiveBacklight}, or {@code null}. */
    @Nullable
    public IAdaptiveBacklight getAdaptiveBacklight() {
        return mAdaptiveBacklightHelper.isAvailable() ? mAdaptiveBacklight : null;
    }

    /** Returns an AIDL-compatible proxy for HIDL {@code IAntiFlicker}, or {@code null}. */
    @Nullable
    public IAntiFlicker getAntiFlicker() {
        return mAntiFlickerHelper.isAvailable() ? mAntiFlicker : null;
    }

    /** Returns an AIDL-compatible proxy for HIDL {@code IAutoContrast}, or {@code null}. */
    @Nullable
    public IAutoContrast getAutoContrast() {
        return mAutoContrastHelper.isAvailable() ? mAutoContrast : null;
    }

    /** Returns an AIDL-compatible proxy for HIDL {@code IColorBalance}, or {@code null}. */
    @Nullable
    public IColorBalance getColorBalance() {
        return mColorBalanceHelper.isAvailable() ? mColorBalance : null;
    }

    /** Returns an AIDL-compatible proxy for HIDL {@code IColorEnhancement}, or {@code null}. */
    @Nullable
    public IColorEnhancement getColorEnhancement() {
        return mColorEnhancementHelper.isAvailable() ? mColorEnhancement : null;
    }

    /** Returns an AIDL-compatible proxy for HIDL {@code IDisplayColorCalibration}, or {@code null}. */
    @Nullable
    public IDisplayColorCalibration getDisplayColorCalibration() {
        return mColorCalibrationHelper.isAvailable() ? mColorCalibration : null;
    }

    /** Returns an AIDL-compatible proxy for HIDL {@code IDisplayModes}, or {@code null}. */
    @Nullable
    public IDisplayModes getDisplayModes() {
        return mDisplayModesHelper.isAvailable() ? mDisplayModes : null;
    }

    /** Returns an AIDL-compatible proxy for HIDL {@code IPictureAdjustment}, or {@code null}. */
    @Nullable
    public IPictureAdjustment getPictureAdjustment() {
        return mPictureAdjustmentHelper.isAvailable() ? mPictureAdjustment : null;
    }

    /** Returns an AIDL-compatible proxy for HIDL {@code IReadingEnhancement}, or {@code null}. */
    @Nullable
    public IReadingEnhancement getReadingEnhancement() {
        return mReadingEnhancementHelper.isAvailable() ? mReadingEnhancement : null;
    }

    /** Returns an AIDL-compatible proxy for HIDL {@code ISunlightEnhancement}, or {@code null}. */
    @Nullable
    public ISunlightEnhancement getSunlightEnhancement() {
        return mSunlightEnhancementHelper.isAvailable() ? mSunlightEnhancement : null;
    }

    /** Releases all active HIDL death recipients held by this bridge. */
    public void close() {
        mAdaptiveBacklightHelper.close();
        mAntiFlickerHelper.close();
        mAutoContrastHelper.close();
        mColorBalanceHelper.close();
        mColorEnhancementHelper.close();
        mColorCalibrationHelper.close();
        mDisplayModesHelper.close();
        mPictureAdjustmentHelper.close();
        mReadingEnhancementHelper.close();
        mSunlightEnhancementHelper.close();
    }
}
