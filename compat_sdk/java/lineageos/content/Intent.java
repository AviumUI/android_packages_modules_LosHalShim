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
 * Compatibility bridge for {@code lineageos.content.Intent} delegating actions
 * to {@link org.avium.loshalshim.content.Intent}.
 */
public class Intent {
    /** Broadcast action sent when hardware abstraction initializes. */
    public static final String ACTION_INITIALIZE_LINEAGE_HARDWARE =
            org.avium.loshalshim.content.Intent.ACTION_INITIALIZE_LINEAGE_HARDWARE;

    /** Broadcast action sent when LiveDisplay initializes. */
    public static final String ACTION_INITIALIZE_LIVEDISPLAY =
            org.avium.loshalshim.content.Intent.ACTION_INITIALIZE_LIVEDISPLAY;
}
