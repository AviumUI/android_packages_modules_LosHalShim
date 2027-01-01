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
import androidx.preference.DropDownPreference;
import androidx.preference.PreferenceDataStore;
import androidx.preference.PreferenceViewHolder;

/**
 * {@link DropDownPreference} subclass with {@link ConstraintsHelper} support and
 * abstract string persistence hooks matching LineageOS 24.0.
 */
public abstract class SelfRemovingDropDownPreference extends DropDownPreference {

    private final ConstraintsHelper mConstraints;

    public SelfRemovingDropDownPreference(
            @NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr,
            int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        mConstraints = new ConstraintsHelper(context, attrs, this);
        setPreferenceDataStore(new DataStore());
    }

    public SelfRemovingDropDownPreference(
            @NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        mConstraints = new ConstraintsHelper(context, attrs, this);
        setPreferenceDataStore(new DataStore());
    }

    public SelfRemovingDropDownPreference(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        mConstraints = new ConstraintsHelper(context, attrs, this);
        setPreferenceDataStore(new DataStore());
    }

    public SelfRemovingDropDownPreference(@NonNull Context context) {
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

    protected abstract boolean isPersisted();

    protected abstract void putString(String key, @Nullable String value);

    @Nullable
    protected abstract String getString(String key, @Nullable String defaultValue);

    @Override
    protected void onSetInitialValue(@Nullable Object defaultValue) {
        final String def = defaultValue instanceof String ? (String) defaultValue : null;
        if (!isPersisted()) {
            setValue(def);
        } else {
            setValue(getString(getKey(), def));
        }
    }

    private final class DataStore extends PreferenceDataStore {
        @Override
        public void putString(String key, @Nullable String value) {
            SelfRemovingDropDownPreference.this.putString(key, value);
        }

        @Override
        @Nullable
        public String getString(String key, @Nullable String defaultValue) {
            return SelfRemovingDropDownPreference.this.getString(key, defaultValue);
        }
    }
}
