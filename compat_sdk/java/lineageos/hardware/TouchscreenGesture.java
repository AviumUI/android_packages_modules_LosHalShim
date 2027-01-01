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

import android.os.Parcel;
import android.os.Parcelable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Objects;

/**
 * Compatibility {@link Parcelable} wrapper representing a screen-off touchscreen gesture,
 * converting cleanly to and from {@link org.avium.loshalshim.hardware.TouchscreenGesture}.
 */
public class TouchscreenGesture implements Parcelable {

    public final int id;
    @Nullable
    public final String name;
    public final int keycode;

    /**
     * Constructs a touchscreen gesture descriptor.
     */
    public TouchscreenGesture(int id, @Nullable String name, int keycode) {
        this.id = id;
        this.name = name;
        this.keycode = keycode;
    }

    @NonNull
    org.avium.loshalshim.hardware.TouchscreenGesture toShim() {
        return new org.avium.loshalshim.hardware.TouchscreenGesture(id, name, keycode);
    }

    @Nullable
    static TouchscreenGesture fromShim(
            @Nullable org.avium.loshalshim.hardware.TouchscreenGesture gesture) {
        if (gesture == null) {
            return null;
        }
        return new TouchscreenGesture(gesture.id, gesture.name, gesture.keycode);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof TouchscreenGesture)) {
            return false;
        }
        TouchscreenGesture that = (TouchscreenGesture) other;
        return this.id == that.id && this.keycode == that.keycode
                && Objects.equals(this.name, that.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, name, keycode);
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(@NonNull Parcel parcel, int flags) {
        parcel.writeInt(id);
        parcel.writeString(name);
        parcel.writeInt(keycode);
    }

    public static final Parcelable.Creator<TouchscreenGesture> CREATOR =
            new Parcelable.Creator<TouchscreenGesture>() {
                @Override
                public TouchscreenGesture createFromParcel(Parcel in) {
                    return new TouchscreenGesture(in.readInt(), in.readString(), in.readInt());
                }

                @Override
                public TouchscreenGesture[] newArray(int size) {
                    return new TouchscreenGesture[size];
                }
            };
}
