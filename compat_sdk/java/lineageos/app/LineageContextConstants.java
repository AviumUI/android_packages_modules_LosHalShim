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
 * Compatibility bridge for {@code lineageos.app.LineageContextConstants} delegating
 * service and feature identifiers to {@link org.avium.loshalshim.app.LineageContextConstants}.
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

    /** Feature declaration constants mapped onto LosHalShim features. */
    public static class Features {
        @SdkConstant(SdkConstant.SdkConstantType.FEATURE)
        public static final String HARDWARE_ABSTRACTION =
                org.avium.loshalshim.app.LineageContextConstants.Features.HARDWARE_ABSTRACTION;

        @SdkConstant(SdkConstant.SdkConstantType.FEATURE)
        public static final String LIVEDISPLAY =
                org.avium.loshalshim.app.LineageContextConstants.Features.LIVEDISPLAY;

        @SdkConstant(SdkConstant.SdkConstantType.FEATURE)
        public static final String HEALTH =
                org.avium.loshalshim.app.LineageContextConstants.Features.HEALTH;

        @SdkConstant(SdkConstant.SdkConstantType.FEATURE)
        public static final String ACCESSORIES =
                org.avium.loshalshim.app.LineageContextConstants.Features.ACCESSORIES;

        @SdkConstant(SdkConstant.SdkConstantType.FEATURE)
        public static final String POWERSHARE =
                org.avium.loshalshim.app.LineageContextConstants.Features.POWERSHARE;
    }
}
