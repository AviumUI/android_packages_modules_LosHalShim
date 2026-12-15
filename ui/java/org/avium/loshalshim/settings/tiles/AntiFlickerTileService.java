/*
 * Copyright (C) 2026 The AviumUI Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.loshalshim.settings.tiles;

import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

import org.avium.loshalshim.hardware.LiveDisplayConfig;
import org.avium.loshalshim.hardware.LiveDisplayManager;

public class AntiFlickerTileService extends TileService {
    @Override
    public void onStartListening() {
        super.onStartListening();
        updateState();
    }

    @Override
    public void onClick() {
        super.onClick();
        try {
            LiveDisplayManager ld = LiveDisplayManager.getInstance(this);
            ld.setAntiFlickerEnabled(!ld.isAntiFlickerEnabled());
        } catch (Throwable ignored) {
        }
        updateState();
    }

    private void updateState() {
        Tile tile = getQsTile();
        if (tile == null) return;
        try {
            LiveDisplayManager ld = LiveDisplayManager.getInstance(this);
            LiveDisplayConfig cfg = ld.getConfig();
            if (cfg == null || !cfg.hasFeature(LiveDisplayManager.FEATURE_ANTI_FLICKER)) {
                tile.setState(Tile.STATE_UNAVAILABLE);
            } else {
                tile.setState(ld.isAntiFlickerEnabled() ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
            }
        } catch (Throwable ignored) {
            tile.setState(Tile.STATE_UNAVAILABLE);
        }
        tile.updateTile();
    }
}
