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

package lineageos.hardware;

import static lineageos.hardware.LiveDisplayManager.FEATURE_COLOR_BALANCE;
import static lineageos.hardware.LiveDisplayManager.FEATURE_FIRST;
import static lineageos.hardware.LiveDisplayManager.FEATURE_LAST;
import static lineageos.hardware.LiveDisplayManager.FEATURE_PICTURE_ADJUSTMENT;
import static lineageos.hardware.LiveDisplayManager.MODE_FIRST;
import static lineageos.hardware.LiveDisplayManager.MODE_LAST;
import static lineageos.hardware.LiveDisplayManager.MODE_OFF;

import android.os.Parcel;
import android.os.Parcelable;
import android.util.Range;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Arrays;
import java.util.BitSet;
import java.util.List;

/**
 * Compatibility {@link Parcelable} wrapper for LiveDisplay static configuration,
 * converting cleanly from {@link org.avium.loshalshim.hardware.LiveDisplayConfig}.
 */
public class LiveDisplayConfig implements Parcelable {

    private final BitSet mCapabilities;
    private final BitSet mAllModes = new BitSet();

    private final int mDefaultDayTemperature;
    private final int mDefaultNightTemperature;
    private final int mDefaultMode;

    private final boolean mDefaultAutoContrast;
    private final boolean mDefaultAutoOutdoorMode;
    private final boolean mDefaultCABC;
    private final boolean mDefaultColorEnhancement;

    private final Range<Integer> mColorTemperatureRange;
    private final Range<Integer> mColorBalanceRange;
    private final Range<Float> mHueRange;
    private final Range<Float> mSaturationRange;
    private final Range<Float> mIntensityRange;
    private final Range<Float> mContrastRange;
    private final Range<Float> mSaturationThresholdRange;

    /**
     * Constructs a LiveDisplay configuration snapshot.
     */
    public LiveDisplayConfig(@NonNull BitSet capabilities, int defaultMode,
            int defaultDayTemperature, int defaultNightTemperature,
            boolean defaultAutoOutdoorMode, boolean defaultAutoContrast,
            boolean defaultCABC, boolean defaultColorEnhancement,
            @NonNull Range<Integer> colorTemperatureRange,
            @NonNull Range<Integer> colorBalanceRange,
            @NonNull Range<Float> hueRange,
            @NonNull Range<Float> saturationRange,
            @NonNull Range<Float> intensityRange,
            @NonNull Range<Float> contrastRange,
            @NonNull Range<Float> saturationThresholdRange) {
        super();
        mCapabilities = (BitSet) capabilities.clone();
        mAllModes.set(MODE_FIRST, MODE_LAST);
        mDefaultMode = defaultMode;
        mDefaultDayTemperature = defaultDayTemperature;
        mDefaultNightTemperature = defaultNightTemperature;
        mDefaultAutoContrast = defaultAutoContrast;
        mDefaultAutoOutdoorMode = defaultAutoOutdoorMode;
        mDefaultCABC = defaultCABC;
        mDefaultColorEnhancement = defaultColorEnhancement;
        mColorTemperatureRange = colorTemperatureRange;
        mColorBalanceRange = colorBalanceRange;
        mHueRange = hueRange;
        mSaturationRange = saturationRange;
        mIntensityRange = intensityRange;
        mContrastRange = contrastRange;
        mSaturationThresholdRange = saturationThresholdRange;
    }

    private LiveDisplayConfig(@NonNull Parcel parcel) {
        float[] paRanges = new float[10];

        mCapabilities = BitSet.valueOf(new long[] { parcel.readLong() });
        mAllModes.set(MODE_FIRST, MODE_LAST);
        mDefaultMode = parcel.readInt();
        mDefaultDayTemperature = parcel.readInt();
        mDefaultNightTemperature = parcel.readInt();
        mDefaultAutoContrast = parcel.readInt() == 1;
        mDefaultAutoOutdoorMode = parcel.readInt() == 1;
        mDefaultCABC = parcel.readInt() == 1;
        mDefaultColorEnhancement = parcel.readInt() == 1;
        mColorTemperatureRange = Range.create(parcel.readInt(), parcel.readInt());
        mColorBalanceRange = Range.create(parcel.readInt(), parcel.readInt());
        parcel.readFloatArray(paRanges);
        mHueRange = Range.create(paRanges[0], paRanges[1]);
        mSaturationRange = Range.create(paRanges[2], paRanges[3]);
        mIntensityRange = Range.create(paRanges[4], paRanges[5]);
        mContrastRange = Range.create(paRanges[6], paRanges[7]);
        mSaturationThresholdRange = Range.create(paRanges[8], paRanges[9]);
    }

    @Nullable
    static LiveDisplayConfig fromShim(
            @Nullable org.avium.loshalshim.hardware.LiveDisplayConfig shim) {
        if (shim == null) {
            return null;
        }
        BitSet caps = new BitSet();
        // Skip MODE_OFF because hasFeature(MODE_OFF) is always true regardless of capabilities.
        for (int mode = MODE_FIRST + 1; mode <= MODE_LAST; mode++) {
            if (shim.hasFeature(mode)) {
                caps.set(mode);
            }
        }
        for (int feature = FEATURE_FIRST; feature <= FEATURE_LAST; feature++) {
            if (shim.hasFeature(feature)) {
                caps.set(feature);
            }
        }
        return new LiveDisplayConfig(
                caps,
                shim.getDefaultMode(),
                shim.getDefaultDayTemperature(),
                shim.getDefaultNightTemperature(),
                shim.getDefaultAutoOutdoorMode(),
                shim.getDefaultAutoContrast(),
                shim.getDefaultCABC(),
                shim.getDefaultColorEnhancement(),
                shim.getColorTemperatureRange(),
                shim.getColorBalanceRange(),
                shim.getHueRange(),
                shim.getSaturationRange(),
                shim.getIntensityRange(),
                shim.getContrastRange(),
                shim.getSaturationThresholdRange());
    }

    @Override
    @NonNull
    public String toString() {
        final StringBuilder sb = new StringBuilder();
        sb.append("capabilities=").append(mCapabilities.toString());
        sb.append(" defaultMode=").append(mDefaultMode);
        sb.append(" defaultDayTemperature=").append(mDefaultDayTemperature);
        sb.append(" defaultNightTemperature=").append(mDefaultNightTemperature);
        sb.append(" defaultAutoOutdoorMode=").append(mDefaultAutoOutdoorMode);
        sb.append(" defaultAutoContrast=").append(mDefaultAutoContrast);
        sb.append(" defaultCABC=").append(mDefaultCABC);
        sb.append(" defaultColorEnhancement=").append(mDefaultColorEnhancement);
        sb.append(" colorTemperatureRange=").append(mColorTemperatureRange);
        if (mCapabilities.get(FEATURE_COLOR_BALANCE)) {
            sb.append(" colorBalanceRange=").append(mColorBalanceRange);
        }
        if (mCapabilities.get(FEATURE_PICTURE_ADJUSTMENT)) {
            sb.append(" hueRange=").append(mHueRange);
            sb.append(" saturationRange=").append(mSaturationRange);
            sb.append(" intensityRange=").append(mIntensityRange);
            sb.append(" contrastRange=").append(mContrastRange);
            sb.append(" saturationThresholdRange=").append(mSaturationThresholdRange);
        }
        return sb.toString();
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(@NonNull Parcel out, int flags) {
        long[] caps = mCapabilities.toLongArray();
        out.writeLong(caps != null && caps.length > 0 ? caps[0] : 0L);
        out.writeInt(mDefaultMode);
        out.writeInt(mDefaultDayTemperature);
        out.writeInt(mDefaultNightTemperature);
        out.writeInt(mDefaultAutoContrast ? 1 : 0);
        out.writeInt(mDefaultAutoOutdoorMode ? 1 : 0);
        out.writeInt(mDefaultCABC ? 1 : 0);
        out.writeInt(mDefaultColorEnhancement ? 1 : 0);
        out.writeInt(mColorTemperatureRange.getLower());
        out.writeInt(mColorTemperatureRange.getUpper());
        out.writeInt(mColorBalanceRange.getLower());
        out.writeInt(mColorBalanceRange.getUpper());
        out.writeFloatArray(new float[] {
                mHueRange.getLower(), mHueRange.getUpper(),
                mSaturationRange.getLower(), mSaturationRange.getUpper(),
                mIntensityRange.getLower(), mIntensityRange.getUpper(),
                mContrastRange.getLower(), mContrastRange.getUpper(),
                mSaturationThresholdRange.getLower(), mSaturationThresholdRange.getUpper() });
    }

    public boolean hasFeature(int feature) {
        return ((feature >= MODE_FIRST && feature <= MODE_LAST)
                || (feature >= FEATURE_FIRST && feature <= FEATURE_LAST))
                && (feature == MODE_OFF || mCapabilities.get(feature));
    }

    public boolean isAvailable() {
        return !mCapabilities.isEmpty();
    }

    public boolean hasModeSupport() {
        return isAvailable() && mCapabilities.intersects(mAllModes);
    }

    public int getDefaultDayTemperature() {
        return mDefaultDayTemperature;
    }

    public int getDefaultNightTemperature() {
        return mDefaultNightTemperature;
    }

    public int getDefaultMode() {
        return mDefaultMode;
    }

    public boolean getDefaultAutoContrast() {
        return mDefaultAutoContrast;
    }

    public boolean getDefaultAutoOutdoorMode() {
        return mDefaultAutoOutdoorMode;
    }

    public boolean getDefaultCABC() {
        return mDefaultCABC;
    }

    public boolean getDefaultColorEnhancement() {
        return mDefaultColorEnhancement;
    }

    @NonNull
    public Range<Integer> getColorTemperatureRange() {
        return mColorTemperatureRange;
    }

    @NonNull
    public Range<Integer> getColorBalanceRange() {
        return mColorBalanceRange;
    }

    @NonNull
    public Range<Float> getHueRange() {
        return mHueRange;
    }

    @NonNull
    public Range<Float> getSaturationRange() {
        return mSaturationRange;
    }

    @NonNull
    public Range<Float> getIntensityRange() {
        return mIntensityRange;
    }

    @NonNull
    public Range<Float> getContrastRange() {
        return mContrastRange;
    }

    @NonNull
    public Range<Float> getSaturationThresholdRange() {
        return mSaturationThresholdRange;
    }

    @NonNull
    public List<Range<Float>> getPictureAdjustmentRanges() {
        return Arrays.asList(mHueRange, mSaturationRange, mIntensityRange,
                mContrastRange, mSaturationThresholdRange);
    }

    public static final Parcelable.Creator<LiveDisplayConfig> CREATOR =
            new Parcelable.Creator<LiveDisplayConfig>() {
                @Override
                public LiveDisplayConfig createFromParcel(Parcel in) {
                    return new LiveDisplayConfig(in);
                }

                @Override
                public LiveDisplayConfig[] newArray(int size) {
                    return new LiveDisplayConfig[size];
                }
            };
}
