/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.loshalshim.hardware;

import android.util.Range;

class AIDLHelper {
    static DisplayMode[] fromAIDLModes(vendor.lineage.livedisplay.DisplayMode[] modes) {
        if (modes == null) {
            return new DisplayMode[0];
        }
        int size = modes.length;
        DisplayMode[] r = new DisplayMode[size];
        for (int i = 0; i < size; i++) {
            vendor.lineage.livedisplay.DisplayMode m = modes[i];
            r[i] = m != null ? new DisplayMode(m.id, m.name) : null;
        }
        return r;
    }

    static DisplayMode fromAIDLMode(vendor.lineage.livedisplay.DisplayMode mode) {
        if (mode == null) {
            return null;
        }
        return new DisplayMode(mode.id, mode.name);
    }

    static HSIC fromAIDLHSIC(vendor.lineage.livedisplay.HSIC hsic) {
        if (hsic == null) {
            return null;
        }
        return new HSIC(hsic.hue, hsic.saturation, hsic.intensity,
                hsic.contrast, hsic.saturationThreshold);
    }

    static vendor.lineage.livedisplay.HSIC toAIDLHSIC(HSIC hsic) {
        if (hsic == null) {
            return null;
        }
        vendor.lineage.livedisplay.HSIC h = new vendor.lineage.livedisplay.HSIC();
        h.hue = hsic.getHue();
        h.saturation = hsic.getSaturation();
        h.intensity = hsic.getIntensity();
        h.contrast = hsic.getContrast();
        h.saturationThreshold = hsic.getSaturationThreshold();
        return h;
    }

    static Range<Integer> fromAIDLRange(vendor.lineage.livedisplay.Range range) {
        if (range == null) {
            return new Range<>(0, 0);
        }
        return new Range<>(range.min, range.max);
    }

    static Range<Float> fromAIDLRange(vendor.lineage.livedisplay.FloatRange range) {
        if (range == null) {
            return new Range<>(0.0f, 0.0f);
        }
        return new Range<>(range.min, range.max);
    }

    static TouchscreenGesture[] fromAIDLGestures(
            vendor.lineage.touch.Gesture[] gestures) {
        if (gestures == null) {
            return new TouchscreenGesture[0];
        }
        int size = gestures.length;
        TouchscreenGesture[] r = new TouchscreenGesture[size];
        for (int i = 0; i < size; i++) {
            vendor.lineage.touch.Gesture g = gestures[i];
            r[i] = g != null ? new TouchscreenGesture(g.id, g.name, g.keycode) : null;
        }
        return r;
    }

    static vendor.lineage.touch.Gesture toAIDLGesture(TouchscreenGesture gesture) {
        if (gesture == null) {
            return null;
        }
        vendor.lineage.touch.Gesture g = new vendor.lineage.touch.Gesture();
        g.id = gesture.id;
        g.name = gesture.name;
        g.keycode = gesture.keycode;
        return g;
    }
}
