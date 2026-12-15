/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.loshalshim.accessories;

/**
 * The status of an accessory.
 */
enum AccessoryStatus {
    /**
     * The accessory is not connected.
     */
    DISCONNECTED,

    /**
     * The device is connected but disabled.
     */
    DISABLED,

    /**
     * The device is connected and enabled.
     */
    ENABLED,
}
