/*
 * Copyright (C) 2026 The AviumUI Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.loshalshim.settings.tiles;

import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

import org.avium.loshalshim.hardware.LineageHardwareManager;

public class HighTouchPollingRateTileService extends TileService {
    @Override
    public void onStartListening() {
        super.onStartListening();
        updateState();
    }

    @Override
    public void onClick() {
        super.onClick();
        try {
            LineageHardwareManager hw = LineageHardwareManager.getInstance(this);
            boolean next = !hw.get(LineageHardwareManager.FEATURE_HIGH_TOUCH_POLLING_RATE);
            hw.set(LineageHardwareManager.FEATURE_HIGH_TOUCH_POLLING_RATE, next);
        } catch (Throwable ignored) {
        }
        updateState();
    }

    private void updateState() {
        Tile tile = getQsTile();
        if (tile == null) return;
        try {
            LineageHardwareManager hw = LineageHardwareManager.getInstance(this);
            if (!hw.isSupported(LineageHardwareManager.FEATURE_HIGH_TOUCH_POLLING_RATE)) {
                tile.setState(Tile.STATE_UNAVAILABLE);
            } else {
                boolean enabled = hw.get(LineageHardwareManager.FEATURE_HIGH_TOUCH_POLLING_RATE);
                tile.setState(enabled ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
            }
        } catch (Throwable ignored) {
            tile.setState(Tile.STATE_UNAVAILABLE);
        }
        tile.updateTile();
    }
}
