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

package lineageos.preference;

import android.content.Context;
import android.text.TextUtils;
import android.util.AttributeSet;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import lineageos.providers.LineageSettings;

/**
 * {@link SelfRemovingListPreference} backed by {@code lineageos.providers.LineageSettings.System}.
 */
public class LineageSystemSettingListPreference extends SelfRemovingListPreference {

    private boolean mAutoSummary = false;

    public LineageSystemSettingListPreference(@NonNull Context context, @Nullable AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
    }

    public LineageSystemSettingListPreference(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    public LineageSystemSettingListPreference(@NonNull Context context) {
        super(context, null);
    }

    @Override
    public void setValue(@Nullable String value) {
        super.setValue(value);
        if (mAutoSummary || TextUtils.isEmpty(getSummary())) {
            setSummary(getEntry(), true);
        }
    }

    @Override
    public void setSummary(@Nullable CharSequence summary) {
        setSummary(summary, false);
    }

    private void setSummary(@Nullable CharSequence summary, boolean autoSummary) {
        mAutoSummary = autoSummary;
        super.setSummary(summary);
    }

    public int getIntValue(int defValue) {
        if (getValue() == null) {
            return defValue;
        }
        try {
            return Integer.parseInt(getValue());
        } catch (NumberFormatException e) {
            return defValue;
        }
    }

    @Override
    protected boolean isPersisted() {
        return LineageSettings.System.getString(getContext().getContentResolver(), getKey()) != null;
    }

    @Override
    protected void putString(String key, @Nullable String value) {
        LineageSettings.System.putString(getContext().getContentResolver(), key, value);
    }

    @Override
    @Nullable
    protected String getString(String key, @Nullable String defaultValue) {
        final String v = LineageSettings.System.getString(getContext().getContentResolver(), key);
        return v != null ? v : defaultValue;
    }
}
