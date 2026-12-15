/*
 * Copyright (C) 2026 The AviumUI Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.loshalshim.app;

import android.annotation.SdkConstant;

public final class LineageContextConstants {

    private LineageContextConstants() {
    }

    public static final String LINEAGE_HARDWARE_SERVICE = "loshalshim_hardware";
    public static final String LINEAGE_LIVEDISPLAY_SERVICE = "loshalshim_livedisplay";
    public static final String LINEAGE_HEALTH_INTERFACE = "loshalshim_health";
    public static final String LINEAGE_ACCESSORIES_INTERFACE = "loshalshim_accessories";
    public static final String LINEAGE_POWERSHARE_SERVICE = "loshalshim_powershare";

    public static class Features {
        @SdkConstant(SdkConstant.SdkConstantType.FEATURE)
        public static final String HARDWARE_ABSTRACTION = "org.avium.loshalshim.hardware";

        @SdkConstant(SdkConstant.SdkConstantType.FEATURE)
        public static final String LIVEDISPLAY = "org.avium.loshalshim.livedisplay";

        @SdkConstant(SdkConstant.SdkConstantType.FEATURE)
        public static final String HEALTH = "org.avium.loshalshim.health";

        @SdkConstant(SdkConstant.SdkConstantType.FEATURE)
        public static final String ACCESSORIES = "org.avium.loshalshim.accessories";

        @SdkConstant(SdkConstant.SdkConstantType.FEATURE)
        public static final String POWERSHARE = "org.avium.loshalshim.powershare";
    }
}
