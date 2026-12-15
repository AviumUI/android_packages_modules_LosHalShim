/*
 * Copyright (C) 2026 The AviumUI Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.loshalshim.powershare;

/** @hide */
interface IPowerShareService {
    boolean isSupported();
    boolean isEnabled();
    boolean setEnabled(boolean enable);
    int getMinBattery();
    int setMinBattery(int minBattery);
}
