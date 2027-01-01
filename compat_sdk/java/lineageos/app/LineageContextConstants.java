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

package lineageos.app;

import android.annotation.SdkConstant;

/**
 * Compatibility bridge for {@code lineageos.app.LineageContextConstants}.
 *
 * <p>Binder service constants map directly onto Avium LosHalShim's system services
 * ({@code loshalshim_*}), while {@link Features} constants use canonical {@code org.lineageos.*}
 * feature identifiers declared in {@code /system_ext/etc/permissions/org.lineageos.platform.xml}
 * (and hidden from third-party apps via {@code AppListAccessHook}).
 */
public final class LineageContextConstants {

    private LineageContextConstants() {
    }

    /** Service name for the hardware abstraction service. */
    public static final String LINEAGE_HARDWARE_SERVICE =
            org.avium.loshalshim.app.LineageContextConstants.LINEAGE_HARDWARE_SERVICE;

    /** Service name for the LiveDisplay service. */
    public static final String LINEAGE_LIVEDISPLAY_SERVICE =
            org.avium.loshalshim.app.LineageContextConstants.LINEAGE_LIVEDISPLAY_SERVICE;

    /** Service name for the Lineage health interface service. */
    public static final String LINEAGE_HEALTH_INTERFACE =
            org.avium.loshalshim.app.LineageContextConstants.LINEAGE_HEALTH_INTERFACE;

    /** Service name for the Lineage accessories interface service. */
    public static final String LINEAGE_ACCESSORIES_INTERFACE =
            org.avium.loshalshim.app.LineageContextConstants.LINEAGE_ACCESSORIES_INTERFACE;

    /** Service name for the Lineage PowerShare service. */
    public static final String LINEAGE_POWERSHARE_SERVICE =
            org.avium.loshalshim.app.LineageContextConstants.LINEAGE_POWERSHARE_SERVICE;

    /** Compatibility service name constants for optional LineageOS subsystems. */
    public static final String LINEAGE_SETTINGS_SERVICE = "lineagesettings";
    public static final String LINEAGE_TRUST_INTERFACE = "lineagetrust";
    public static final String LINEAGE_GLOBAL_ACTIONS_SERVICE = "lineageglobalactions";
    public static final String LINEAGE_PROFILE_SERVICE = "profile";
    public static final String LINEAGE_AUDIO_SERVICE = "lineageaudio";

    /** Feature declaration constants matching {@code permissions/org.lineageos.platform.xml}. */
    public static class Features {
        @SdkConstant(SdkConstant.SdkConstantType.FEATURE)
        public static final String HARDWARE_ABSTRACTION = "org.lineageos.hardware";

        @SdkConstant(SdkConstant.SdkConstantType.FEATURE)
        public static final String LIVEDISPLAY = "org.lineageos.livedisplay";

        @SdkConstant(SdkConstant.SdkConstantType.FEATURE)
        public static final String HEALTH = "org.lineageos.health";

        @SdkConstant(SdkConstant.SdkConstantType.FEATURE)
        public static final String ACCESSORIES = "org.lineageos.accessories";

        @SdkConstant(SdkConstant.SdkConstantType.FEATURE)
        public static final String POWERSHARE = "org.lineageos.powershare";

        @SdkConstant(SdkConstant.SdkConstantType.FEATURE)
        public static final String SETTINGS = "org.lineageos.settings";

        @SdkConstant(SdkConstant.SdkConstantType.FEATURE)
        public static final String TRUST = "org.lineageos.trust";

        @SdkConstant(SdkConstant.SdkConstantType.FEATURE)
        public static final String PROFILES = "org.lineageos.profiles";

        @SdkConstant(SdkConstant.SdkConstantType.FEATURE)
        public static final String GLOBALACTIONS = "org.lineageos.globalactions";

        @SdkConstant(SdkConstant.SdkConstantType.FEATURE)
        public static final String AUDIO = "org.lineageos.audio";
    }
}
