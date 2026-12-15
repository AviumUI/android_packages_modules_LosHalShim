/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.loshalshim.accessories;

import org.avium.loshalshim.accessories.IAccessory;
import org.avium.loshalshim.accessories.IAccessoriesCallback;

/**
 * An interface for managing accessories.
 */
interface IAccessoriesInterface {
    /**
     * Get the current list of accessories.
     *
     * @return The current list of accessories
     */
    IAccessory[] getAccessories();

    // Framework-only methods

    /**
     * Register a callback that will receive accessory events.
     *
     * The callback will also receive all accessories through the
     * IAccessoriesCallback.onAccessoryAdded method as soon as the callback is registered.
     *
     * @param callback The callback to register
     */
    oneway void registerCallback(IAccessoriesCallback callback);

    /**
     * Unregister a callback.
     *
     * @param callback The callback to unregister
     */
    oneway void unregisterCallback(IAccessoriesCallback callback);
}
