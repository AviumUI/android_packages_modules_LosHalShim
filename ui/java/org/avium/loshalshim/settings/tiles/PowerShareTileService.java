/*
 * Copyright (C) 2026 The AviumUI Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.loshalshim.settings.tiles;

import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

import org.avium.loshalshim.powershare.PowerShareManager;

public class PowerShareTileService extends TileService {
    @Override
    public void onStartListening() {
        super.onStartListening();
        updateState();
    }

    @Override
    public void onClick() {
        super.onClick();
        try {
            PowerShareManager ps = PowerShareManager.getInstance(this);
            ps.setEnabled(!ps.isEnabled());
        } catch (Throwable ignored) {
        }
        updateState();
    }

    private void updateState() {
        Tile tile = getQsTile();
        if (tile == null) return;
        try {
            PowerShareManager ps = PowerShareManager.getInstance(this);
            if (!ps.isSupported()) {
                tile.setState(Tile.STATE_UNAVAILABLE);
            } else {
                tile.setState(ps.isEnabled() ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
            }
        } catch (Throwable ignored) {
            tile.setState(Tile.STATE_UNAVAILABLE);
        }
        tile.updateTile();
    }
}
