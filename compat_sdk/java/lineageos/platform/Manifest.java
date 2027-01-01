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

package lineageos.platform;

/**
 * Compile-time permission constant bridge delegating to {@link org.avium.loshalshim.Manifest}
 * and AOSP privileged permissions.
 */
public final class Manifest {
    private Manifest() {
    }

    /** Permission string constants mapped onto AOSP privileged permissions. */
    public static final class permission {
        public static final String HARDWARE_ABSTRACTION_ACCESS =
                org.avium.loshalshim.Manifest.permission.HARDWARE_ABSTRACTION_ACCESS;
        public static final String MANAGE_LIVEDISPLAY =
                org.avium.loshalshim.Manifest.permission.MANAGE_LIVEDISPLAY;
        public static final String WRITE_SETTINGS = android.Manifest.permission.WRITE_SETTINGS;
        public static final String WRITE_SECURE_SETTINGS =
                android.Manifest.permission.WRITE_SECURE_SETTINGS;
        public static final String MANAGE_REMOTE_PREFERENCES =
                android.Manifest.permission.WRITE_SECURE_SETTINGS;
        public static final String MANAGE_PERSISTENT_STORAGE =
                android.Manifest.permission.WRITE_SECURE_SETTINGS;
        public static final String MODIFY_PROFILES =
                android.Manifest.permission.WRITE_SECURE_SETTINGS;
        public static final String OBSERVE_AUDIO_SESSIONS =
                android.Manifest.permission.MODIFY_AUDIO_SETTINGS;
        public static final String TRUST_INTERFACE =
                android.Manifest.permission.WRITE_SECURE_SETTINGS;
    }
}
