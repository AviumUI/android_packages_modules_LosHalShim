/*
 * Copyright (C) 2026 The AviumUI Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package lineageos.content;

/**
 * Compatibility bridge for {@code lineageos.content.Intent} delegating core actions
 * to {@link org.avium.loshalshim.content.Intent} and exposing standard LineageOS 24.0 constants.
 */
public class Intent {
    /** Broadcast action sent when hardware abstraction initializes. */
    public static final String ACTION_INITIALIZE_LINEAGE_HARDWARE =
            org.avium.loshalshim.content.Intent.ACTION_INITIALIZE_LINEAGE_HARDWARE;

    /** Broadcast action sent when LiveDisplay initializes. */
    public static final String ACTION_INITIALIZE_LIVEDISPLAY =
            org.avium.loshalshim.content.Intent.ACTION_INITIALIZE_LIVEDISPLAY;

    public static final String ACTION_PROTECTED = "lineageos.intent.action.PACKAGE_PROTECTED";
    public static final String ACTION_PROTECTED_CHANGED =
            "lineageos.intent.action.PROTECTED_COMPONENT_UPDATE";
    public static final String ACTION_SCREEN_CAMERA_GESTURE =
            "lineageos.intent.action.SCREEN_CAMERA_GESTURE";
    public static final String ACTION_RECENTS_LONG_PRESS =
            "lineageos.intent.action.RECENTS_LONG_PRESS";
    public static final String ACTION_APP_FAILURE = "lineageos.intent.action.APP_FAILURE";
    public static final String ACTION_OPEN_LIVE_LOCKSCREEN_SETTINGS =
            "lineageos.intent.action.OPEN_LIVE_LOCKSCREEN_SETTINGS";

    public static final String EXTRA_PROTECTED_STATE =
            "lineageos.intent.extra.PACKAGE_PROTECTED_STATE";
    public static final String EXTRA_PROTECTED_COMPONENTS =
            "lineageos.intent.extra.PACKAGE_PROTECTED_COMPONENTS";
}
