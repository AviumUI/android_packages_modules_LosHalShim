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
import android.util.AttributeSet;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.preference.PreferenceDataStore;
import androidx.preference.PreferenceViewHolder;

import com.android.settingslib.widget.MainSwitchPreference;

import lineageos.providers.LineageSettings;

/**
 * {@link MainSwitchPreference} backed by {@code lineageos.providers.LineageSettings.Secure} with {@link ConstraintsHelper}.
 */
public class LineageSecureSettingMainSwitchPreference extends MainSwitchPreference {

    private final ConstraintsHelper mConstraints;

    public LineageSecureSettingMainSwitchPreference(
            @NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr,
            int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        mConstraints = new ConstraintsHelper(context, attrs, this);
        setPreferenceDataStore(new DataStore());
    }

    public LineageSecureSettingMainSwitchPreference(@NonNull Context context, @Nullable AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
        mConstraints = new ConstraintsHelper(context, attrs, this);
        setPreferenceDataStore(new DataStore());
    }

    public LineageSecureSettingMainSwitchPreference(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        mConstraints = new ConstraintsHelper(context, attrs, this);
        setPreferenceDataStore(new DataStore());
    }

    public LineageSecureSettingMainSwitchPreference(@NonNull Context context) {
        this(context, null);
    }

    @Override
    public void onAttached() {
        super.onAttached();
        mConstraints.onAttached();
    }

    @Override
    public void onBindViewHolder(@NonNull PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        mConstraints.onBindViewHolder(holder);
    }

    public void setAvailable(boolean available) {
        mConstraints.setAvailable(available);
    }

    public boolean isAvailable() {
        return mConstraints.isAvailable();
    }

    @Override
    protected void onSetInitialValue(@Nullable Object defaultValue) {
        boolean checked;
        if (!(LineageSettings.Secure.getString(getContext().getContentResolver(), getKey()) != null)) {
            checked = defaultValue instanceof Boolean && (Boolean) defaultValue;
            if (shouldPersist() && defaultValue instanceof Boolean) {
                persistBoolean(checked);
            }
        } else {
            checked = getPreferenceDataStore().getBoolean(getKey(), false);
        }
        setChecked(checked);
    }

    private final class DataStore extends PreferenceDataStore {
        @Override
        public void putBoolean(String key, boolean value) {
            LineageSettings.Secure.putInt(getContext().getContentResolver(), key, value ? 1 : 0);
        }

        @Override
        public boolean getBoolean(String key, boolean defaultValue) {
            return LineageSettings.Secure.getInt(getContext().getContentResolver(), key, defaultValue ? 1 : 0) != 0;
        }
    }
}
