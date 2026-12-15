/*
 * Copyright (C) 2026 The AviumUI Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.loshalshim.settings.tiles;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;

import org.avium.loshalshim.settings.LiveDisplayActivity;
import org.avium.loshalshim.settings.PowerShareActivity;

/**
 * Handles {@link android.service.quicksettings.TileService#ACTION_QS_TILE_PREFERENCES}
 * so long-pressing any LosHalShim QS tile jumps directly to the matching APEX settings page.
 */
public class TilePreferencesRouterActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            ComponentName comp = getIntent().getParcelableExtra(
                    Intent.EXTRA_COMPONENT_NAME, ComponentName.class);
            Class<?> target = LiveDisplayActivity.class;
            if (comp != null
                    && PowerShareTileService.class.getName().equals(comp.getClassName())) {
                target = PowerShareActivity.class;
            }
            startActivity(new Intent(this, target).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Throwable ignored) {
        }
        finish();
    }
}
