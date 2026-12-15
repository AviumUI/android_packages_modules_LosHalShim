/*
 * Copyright (C) 2026 The AviumUI Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.loshalshim;

/**
 * Maps shim access checks onto standard AOSP privileged permissions so no custom
 * permissions are registered in PackageManager for user apps to detect.
 */
public final class Manifest {
    public static final class permission {
        public static final String HARDWARE_ABSTRACTION_ACCESS =
                android.Manifest.permission.WRITE_SECURE_SETTINGS;
        public static final String MANAGE_LIVEDISPLAY =
                android.Manifest.permission.WRITE_SECURE_SETTINGS;
    }
}
