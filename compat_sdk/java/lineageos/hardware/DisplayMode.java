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
 * Compatibility {@link Parcelable} wrapper representing a hardware display mode,
 * converting cleanly to and from {@link org.avium.loshalshim.hardware.DisplayMode}.
 */
public class DisplayMode implements Parcelable {
    public final int id;
    @Nullable
    public final String name;

    /**
     * Constructs a display mode with the given identifier and name.
     */
    public DisplayMode(int id, @Nullable String name) {
        this.id = id;
        this.name = name;
    }

    private DisplayMode(@NonNull Parcel parcel) {
        this.id = parcel.readInt();
        this.name = parcel.readInt() != 0 ? parcel.readString() : null;
    }

    @NonNull
    org.avium.loshalshim.hardware.DisplayMode toShim() {
        return new org.avium.loshalshim.hardware.DisplayMode(id, name);
    }

    @Nullable
    static DisplayMode fromShim(@Nullable org.avium.loshalshim.hardware.DisplayMode mode) {
        if (mode == null) {
            return null;
        }
        return new DisplayMode(mode.id, mode.name);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof DisplayMode)) {
            return false;
        }
        DisplayMode that = (DisplayMode) other;
        return this.id == that.id && Objects.equals(this.name, that.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, name);
    }

    @Override
    @NonNull
    public String toString() {
        return "DisplayMode{id=" + id + ", name=" + name + "}";
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(@NonNull Parcel out, int flags) {
        out.writeInt(id);
        if (name != null) {
            out.writeInt(1);
            out.writeString(name);
        } else {
            out.writeInt(0);
        }
    }

    public static final Parcelable.Creator<DisplayMode> CREATOR =
            new Parcelable.Creator<DisplayMode>() {
                @Override
                public DisplayMode createFromParcel(Parcel in) {
                    return new DisplayMode(in);
                }

                @Override
                public DisplayMode[] newArray(int size) {
                    return new DisplayMode[size];
                }
            };
}
