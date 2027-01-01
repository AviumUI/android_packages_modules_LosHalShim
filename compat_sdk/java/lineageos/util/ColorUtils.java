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

package lineageos.util;

import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Compatibility bridge for {@code lineageos.util.ColorUtils} delegating to
 * {@link org.avium.loshalshim.util.ColorUtils}.
 */
public class ColorUtils {

    private ColorUtils() {
    }

    public static int dropAlpha(int rgba) {
        return org.avium.loshalshim.util.ColorUtils.dropAlpha(rgba);
    }

    @NonNull
    public static float[] convertRGBtoLAB(int rgb) {
        return org.avium.loshalshim.util.ColorUtils.convertRGBtoLAB(rgb);
    }

    public static double calculateDeltaE(double L1, double a1, double b1,
            double L2, double a2, double b2) {
        return org.avium.loshalshim.util.ColorUtils.calculateDeltaE(L1, a1, b1, L2, a2, b2);
    }

    public static int findPerceptuallyNearestColor(int rgb, @NonNull int[] colors) {
        return org.avium.loshalshim.util.ColorUtils.findPerceptuallyNearestColor(rgb, colors);
    }

    public static int findPerceptuallyNearestSolidColor(int rgb) {
        return org.avium.loshalshim.util.ColorUtils.findPerceptuallyNearestSolidColor(rgb);
    }

    public static int generateAlertColorFromDrawable(@Nullable Drawable drawable) {
        return org.avium.loshalshim.util.ColorUtils.generateAlertColorFromDrawable(drawable);
    }

    @NonNull
    public static float[] temperatureToRGB(int degreesK) {
        return org.avium.loshalshim.util.ColorUtils.temperatureToRGB(degreesK);
    }
}
