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

package lineageos.os;

import android.os.Parcel;

import androidx.annotation.NonNull;

/**
 * Compatibility bridge for {@code lineageos.os.Concierge} providing versioned
 * {@link Parcel} framing for LineageOS {@link android.os.Parcelable} implementations.
 */
public final class Concierge {

    /** Current parcelable wire format version matching LineageOS SDK Ilama (9). */
    public static final int PARCELABLE_VERSION = Build.LINEAGE_VERSION_CODES.ILAMA;

    private Concierge() {
    }

    /**
     * Begins reading a versioned {@link Parcel} framed by {@link #prepareParcel(Parcel)}.
     */
    @NonNull
    public static ParcelInfo receiveParcel(@NonNull Parcel parcel) {
        return new ParcelInfo(parcel);
    }

    /**
     * Begins writing a versioned {@link Parcel} header using {@link #PARCELABLE_VERSION}.
     */
    @NonNull
    public static ParcelInfo prepareParcel(@NonNull Parcel parcel) {
        return new ParcelInfo(parcel, PARCELABLE_VERSION);
    }

    /**
     * Tracks framing boundaries for reading or writing a versioned {@link Parcel}.
     */
    public static final class ParcelInfo {
        private final Parcel mParcel;
        private final int mParcelableVersion;
        private int mParcelableSize;
        private int mStartPosition;
        private int mSizePosition;
        private boolean mCreation;

        ParcelInfo(@NonNull Parcel parcel) {
            mCreation = false;
            mParcel = parcel;
            mParcelableVersion = parcel.readInt();
            mParcelableSize = parcel.readInt();
            mStartPosition = parcel.dataPosition();
        }

        ParcelInfo(@NonNull Parcel parcel, int parcelableVersion) {
            mCreation = true;
            mParcel = parcel;
            mParcelableVersion = parcelableVersion;
            mParcel.writeInt(mParcelableVersion);
            mSizePosition = parcel.dataPosition();
            mParcel.writeInt(0);
            mStartPosition = parcel.dataPosition();
        }

        /**
         * Returns the parcelable version header read from or written to the {@link Parcel}.
         */
        public int getParcelVersion() {
            return mParcelableVersion;
        }

        /**
         * Finalizes parcel reading (advancing to the end of the frame) or writing (backfilling
         * the frame payload length).
         */
        public void complete() {
            if (mCreation) {
                mParcelableSize = mParcel.dataPosition() - mStartPosition;
                mParcel.setDataPosition(mSizePosition);
                mParcel.writeInt(mParcelableSize);
                mParcel.setDataPosition(mStartPosition + mParcelableSize);
            } else {
                mParcel.setDataPosition(mStartPosition + mParcelableSize);
            }
        }
    }
}
