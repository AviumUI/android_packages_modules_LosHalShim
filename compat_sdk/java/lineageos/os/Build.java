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

import android.os.SystemProperties;
import android.util.SparseArray;

import androidx.annotation.NonNull;

/**
 * Compatibility bridge for {@code lineageos.os.Build} providing LineageOS SDK version
 * constants and build metadata without requiring a LineageOS platform framework APK.
 */
public class Build {

    /** Value used for when a build property is unknown. */
    public static final String UNKNOWN = "unknown";

    /** The LineageOS version string reported for compatibility. */
    public static final String LINEAGE_VERSION =
            SystemProperties.get("ro.lineage.version", "24.0");

    /** The LineageOS display version string. */
    public static final String LINEAGE_DISPLAY_VERSION =
            SystemProperties.get("ro.lineage.display.version", android.os.Build.DISPLAY);

    private static final SparseArray<String> sSdkMap = new SparseArray<>();

    static {
        sSdkMap.put(VERSION_CODES.APRICOT, "Apricot");
        sSdkMap.put(VERSION_CODES.BOYSENBERRY, "Boysenberry");
        sSdkMap.put(VERSION_CODES.CANTALOUPE, "Cantaloupe");
        sSdkMap.put(VERSION_CODES.DRAGON_FRUIT, "Dragon Fruit");
        sSdkMap.put(VERSION_CODES.ELDERBERRY, "Elderberry");
        sSdkMap.put(VERSION_CODES.FIG, "Fig");
        sSdkMap.put(VERSION_CODES.GUAVA, "Guava");
        sSdkMap.put(VERSION_CODES.HACKBERRY, "Hackberry");
        sSdkMap.put(VERSION_CODES.ILAMA, "Ilama");
    }

    /** Various version fields for the LineageOS SDK compatibility bridge. */
    public static class VERSION {
        /** The user-visible SDK version of the LineageOS compatibility bridge. */
        public static final int SDK_INT = VERSION_CODES.ILAMA;
    }

    /** Enumeration of LineageOS SDK version codes. */
    public static class VERSION_CODES {
        public static final int APRICOT = 1;
        public static final int BOYSENBERRY = 2;
        public static final int CANTALOUPE = 3;
        public static final int DRAGON_FRUIT = 4;
        public static final int ELDERBERRY = 5;
        public static final int FIG = 6;
        public static final int GUAVA = 7;
        public static final int HACKBERRY = 8;
        public static final int ILAMA = 9;
    }

    /** Alias matching {@code lineageos.os.Build.LINEAGE_VERSION_CODES}. */
    public static class LINEAGE_VERSION_CODES extends VERSION_CODES {
    }

    /**
     * Retrieves the human-readable name for the given LineageOS SDK version integer.
     */
    @NonNull
    public static String getNameForSDKInt(int sdkInt) {
        final String name = sSdkMap.get(sdkInt);
        return name != null ? name : UNKNOWN;
    }
}
