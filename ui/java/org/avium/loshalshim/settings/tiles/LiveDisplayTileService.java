/*
 * Copyright (C) 2026 The AviumUI Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.loshalshim.settings.tiles;

import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

import org.avium.loshalshim.hardware.LiveDisplayConfig;
import org.avium.loshalshim.hardware.LiveDisplayManager;
import org.avium.loshalshim.settings.R;

import java.util.ArrayList;
import java.util.List;

public class LiveDisplayTileService extends TileService {
    @Override
    public void onStartListening() {
        super.onStartListening();
        updateState();
    }

    private List<Integer> getSupportedModes(LiveDisplayConfig cfg) {
        List<Integer> modes = new ArrayList<>();
        modes.add(LiveDisplayManager.MODE_OFF);
        if (cfg != null) {
            if (cfg.hasFeature(LiveDisplayManager.MODE_AUTO)) modes.add(LiveDisplayManager.MODE_AUTO);
            if (cfg.hasFeature(LiveDisplayManager.MODE_DAY)) modes.add(LiveDisplayManager.MODE_DAY);
            if (cfg.hasFeature(LiveDisplayManager.MODE_NIGHT)) modes.add(LiveDisplayManager.MODE_NIGHT);
            if (cfg.hasFeature(LiveDisplayManager.MODE_OUTDOOR)) modes.add(LiveDisplayManager.MODE_OUTDOOR);
        }
        return modes;
    }

    @Override
    public void onClick() {
        super.onClick();
        try {
            LiveDisplayManager ld = LiveDisplayManager.getInstance(this);
            List<Integer> modes = getSupportedModes(ld.getConfig());
            if (!modes.isEmpty()) {
                int idx = modes.indexOf(ld.getMode());
                ld.setMode(modes.get((idx + 1) % modes.size()));
            }
        } catch (Throwable ignored) {
        }
        updateState();
    }

    private String getModeSubtitle(int mode) {
        switch (mode) {
            case LiveDisplayManager.MODE_AUTO:
                return getString(R.string.los_livedisplay_mode_auto);
            case LiveDisplayManager.MODE_DAY:
                return getString(R.string.los_livedisplay_mode_day);
            case LiveDisplayManager.MODE_NIGHT:
                return getString(R.string.los_livedisplay_mode_night);
            case LiveDisplayManager.MODE_OUTDOOR:
                return getString(R.string.los_livedisplay_mode_outdoor);
            default:
                return getString(R.string.los_livedisplay_mode_off);
        }
    }

    private void updateState() {
        Tile tile = getQsTile();
        if (tile == null) return;
        try {
            LiveDisplayManager ld = LiveDisplayManager.getInstance(this);
            LiveDisplayConfig cfg = ld.getConfig();
            if (cfg == null || !cfg.isAvailable() || !cfg.hasFeature(LiveDisplayManager.MODE_AUTO)) {
                tile.setState(Tile.STATE_UNAVAILABLE);
            } else {
                int mode = ld.getMode();
                tile.setSubtitle(getModeSubtitle(mode));
                tile.setState(mode == LiveDisplayManager.MODE_OFF
                        ? Tile.STATE_INACTIVE : Tile.STATE_ACTIVE);
            }
        } catch (Throwable ignored) {
            tile.setState(Tile.STATE_UNAVAILABLE);
        }
        tile.updateTile();
    }
}
