/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.server.loshalshim.accessories;

import android.content.Context;
import android.os.Handler;

import org.avium.server.loshalshim.LineageBaseFeature;

public abstract class LineageAccessoriesFeature extends LineageBaseFeature {
    public LineageAccessoriesFeature(Context context, Handler handler) {
        super(context, handler);
    }

    public abstract boolean isSupported();
}
