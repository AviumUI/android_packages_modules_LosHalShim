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

import android.graphics.Color;
import android.os.Parcel;
import android.os.Parcelable;
import android.text.TextUtils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Locale;

/**
 * Compatibility {@link Parcelable} wrapper for Hue/Saturation/Intensity/Contrast
 * picture adjustment values, converting cleanly to and from
 * {@link org.avium.loshalshim.hardware.HSIC}.
 */
public class HSIC implements Parcelable {

    private final float mHue;
    private final float mSaturation;
    private final float mIntensity;
    private final float mContrast;
    private final float mSaturationThreshold;

    /**
     * Constructs an HSIC picture adjustment tuple.
     */
    public HSIC(float hue, float saturation, float intensity,
            float contrast, float saturationThreshold) {
        mHue = hue;
        mSaturation = saturation;
        mIntensity = intensity;
        mContrast = contrast;
        mSaturationThreshold = saturationThreshold;
    }

    @NonNull
    org.avium.loshalshim.hardware.HSIC toShim() {
        return new org.avium.loshalshim.hardware.HSIC(
                mHue, mSaturation, mIntensity, mContrast, mSaturationThreshold);
    }

    @Nullable
    static HSIC fromShim(@Nullable org.avium.loshalshim.hardware.HSIC hsic) {
        if (hsic == null) {
            return null;
        }
        return new HSIC(hsic.getHue(), hsic.getSaturation(), hsic.getIntensity(),
                hsic.getContrast(), hsic.getSaturationThreshold());
    }

    public float getHue() {
        return mHue;
    }

    public float getSaturation() {
        return mSaturation;
    }

    public float getIntensity() {
        return mIntensity;
    }

    public float getContrast() {
        return mContrast;
    }

    public float getSaturationThreshold() {
        return mSaturationThreshold;
    }

    @NonNull
    public String flatten() {
        return String.format(Locale.US, "%f|%f|%f|%f|%f", mHue, mSaturation,
                mIntensity, mContrast, mSaturationThreshold);
    }

    @NonNull
    public static HSIC unflattenFrom(@NonNull String flat) throws NumberFormatException {
        final String[] unflat = TextUtils.split(flat, "\\|");
        if (unflat.length != 4 && unflat.length != 5) {
            throw new NumberFormatException("Failed to unflatten HSIC values: " + flat);
        }
        return new HSIC(Float.parseFloat(unflat[0]), Float.parseFloat(unflat[1]),
                Float.parseFloat(unflat[2]), Float.parseFloat(unflat[3]),
                unflat.length == 5 ? Float.parseFloat(unflat[4]) : 0.0f);
    }

    @NonNull
    public int[] toRGB() {
        final int c = Color.HSVToColor(toFloatArray());
        return new int[] { Color.red(c), Color.green(c), Color.blue(c) };
    }

    @NonNull
    public float[] toFloatArray() {
        return new float[] { mHue, mSaturation, mIntensity, mContrast, mSaturationThreshold };
    }

    @Nullable
    public static HSIC fromFloatArray(@Nullable float[] hsic) {
        if (hsic == null) {
            return null;
        }
        if (hsic.length == 5) {
            return new HSIC(hsic[0], hsic[1], hsic[2], hsic[3], hsic[4]);
        } else if (hsic.length == 4) {
            return new HSIC(hsic[0], hsic[1], hsic[2], hsic[3], 0.0f);
        }
        return null;
    }

    @Override
    @NonNull
    public String toString() {
        return String.format(Locale.US,
                "HSIC={ hue=%f saturation=%f intensity=%f contrast=%f saturationThreshold=%f }",
                mHue, mSaturation, mIntensity, mContrast, mSaturationThreshold);
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(@NonNull Parcel parcel, int flags) {
        parcel.writeFloatArray(toFloatArray());
    }

    public static final Parcelable.Creator<HSIC> CREATOR =
            new Parcelable.Creator<HSIC>() {
                @Override
                public HSIC createFromParcel(Parcel in) {
                    float[] fromParcel = new float[5];
                    in.readFloatArray(fromParcel);
                    return HSIC.fromFloatArray(fromParcel);
                }

                @Override
                public HSIC[] newArray(int size) {
                    return new HSIC[size];
                }
            };
}
