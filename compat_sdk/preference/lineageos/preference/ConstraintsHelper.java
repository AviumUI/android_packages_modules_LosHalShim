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
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Resources;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.telephony.TelephonyManager;
import android.util.AttributeSet;
import android.util.Log;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.preference.Preference;
import androidx.preference.PreferenceGroup;
import androidx.preference.PreferenceViewHolder;

import lineageos.hardware.LineageHardwareManager;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Evaluates XML availability constraints on LineageOS {@link Preference} subclasses
 * without requiring a custom platform resource APK or {@code R.styleable} dependency.
 */
public class ConstraintsHelper {

    private static final String TAG = "ConstraintsHelper";

    private static final String ATTR_REQUIRES_PACKAGE = "requiresPackage";
    private static final String ATTR_REQUIRES_ACTION = "requiresAction";
    private static final String ATTR_REQUIRES_FEATURE = "requiresFeature";
    private static final String ATTR_REQUIRES_CONFIG = "requiresConfig";
    private static final String ATTR_REQUIRES_CONFIG_MASK = "requiresConfigMask";
    private static final String ATTR_REQUIRES_PROPERTY = "requiresProperty";
    private static final String ATTR_REQUIRES_OWNER = "requiresOwner";
    private static final String ATTR_REPLACES_KEY = "replacesKey";
    private static final String ATTR_MIN_SUMMARY_LINES = "minSummaryLines";

    private static final String LINEAGE_HARDWARE_PREFIX = "lineagehardware:";
    private static final String LOSHALSHIM_RES_PKG = "org.avium.loshalshim.res";

    private final Context mContext;
    private final AttributeSet mAttrs;
    private final Preference mPref;

    private boolean mAvailable = true;
    private boolean mVerifyIntent = true;
    private int mSummaryMinLines = -1;
    @Nullable
    private String[] mReplacesKey;

    public ConstraintsHelper(
            @NonNull Context context, @Nullable AttributeSet attrs, @NonNull Preference pref) {
        mContext = context;
        mAttrs = attrs;
        mPref = pref;

        if (attrs != null) {
            parseAndEvaluateAttributes(attrs);
        }
    }

    public void setVerifyIntent(boolean verifyIntent) {
        mVerifyIntent = verifyIntent;
    }

    public void setAvailable(boolean available) {
        mAvailable = available;
        if (!available) {
            removeSelf();
        }
    }

    public boolean isAvailable() {
        return mAvailable;
    }

    public void onAttached() {
        checkIntent();
        if (mAvailable && mReplacesKey != null) {
            final PreferenceGroup parent = mPref.getParent();
            if (parent != null) {
                for (String key : mReplacesKey) {
                    final Preference target = parent.findPreference(key);
                    if (target != null && target != mPref) {
                        parent.removePreference(target);
                    }
                }
            }
        }
        if (!mAvailable) {
            removeSelf();
        }
    }

    public void onBindViewHolder(@NonNull PreferenceViewHolder holder) {
        if (!mAvailable) {
            return;
        }
        if (mSummaryMinLines > 0) {
            final TextView summary = (TextView) holder.findViewById(android.R.id.summary);
            if (summary != null) {
                summary.setMinLines(mSummaryMinLines);
            }
        }
    }

    private void checkIntent() {
        if (!mVerifyIntent || !mAvailable) {
            return;
        }
        final Intent intent = mPref.getIntent();
        if (intent != null && !resolveIntent(mContext, intent)) {
            mAvailable = false;
        }
    }

    private void removeSelf() {
        final PreferenceGroup parent = mPref.getParent();
        if (parent != null) {
            parent.removePreference(mPref);
        }
    }

    private void parseAndEvaluateAttributes(@NonNull AttributeSet attrs) {
        final Resources res = mContext.getResources();
        int configMask = 0;
        String configAttrRaw = null;
        int configResId = 0;

        for (int i = 0, n = attrs.getAttributeCount(); i < n; i++) {
            final String name = attrs.getAttributeName(i);
            if (name == null) {
                continue;
            }
            switch (name) {
                case ATTR_MIN_SUMMARY_LINES:
                    mSummaryMinLines = attrs.getAttributeIntValue(i, -1);
                    break;
                case ATTR_REPLACES_KEY: {
                    final String val = readStringAttribute(res, attrs, i);
                    if (val != null && !val.isEmpty()) {
                        mReplacesKey = val.split("\\|");
                    }
                    break;
                }
                case ATTR_REQUIRES_CONFIG_MASK:
                    configMask = attrs.getAttributeIntValue(i, 0);
                    break;
                case ATTR_REQUIRES_CONFIG:
                    configResId = attrs.getAttributeResourceValue(i, 0);
                    configAttrRaw = attrs.getAttributeValue(i);
                    break;
                case ATTR_REQUIRES_PACKAGE: {
                    final String pkg = readStringAttribute(res, attrs, i);
                    if (pkg != null && !pkg.isEmpty() && !isPackageInstalled(mContext, pkg, false)) {
                        mAvailable = false;
                    }
                    break;
                }
                case ATTR_REQUIRES_ACTION: {
                    final String action = readStringAttribute(res, attrs, i);
                    if (action != null && !action.isEmpty()
                            && !resolveIntent(mContext, action)) {
                        mAvailable = false;
                    }
                    break;
                }
                case ATTR_REQUIRES_FEATURE: {
                    final String feature = readStringAttribute(res, attrs, i);
                    if (feature != null && !feature.isEmpty()
                            && !hasRequiredFeature(mContext, feature)) {
                        mAvailable = false;
                    }
                    break;
                }
                case ATTR_REQUIRES_PROPERTY: {
                    final String prop = readStringAttribute(res, attrs, i);
                    if (prop != null && !prop.isEmpty() && !hasRequiredProperty(prop)) {
                        mAvailable = false;
                    }
                    break;
                }
                case ATTR_REQUIRES_OWNER:
                    if (attrs.getAttributeBooleanValue(i, false)
                            && UserHandle.myUserId() != UserHandle.USER_SYSTEM) {
                        mAvailable = false;
                    }
                    break;
                default:
                    break;
            }
        }

        if (mAvailable && (configResId != 0 || configAttrRaw != null)) {
            if (!evaluateConfigConstraint(res, configResId, configAttrRaw, configMask)) {
                mAvailable = false;
            }
        }
    }

    @Nullable
    private static String readStringAttribute(
            @NonNull Resources res, @NonNull AttributeSet attrs, int index) {
        final int resId = attrs.getAttributeResourceValue(index, 0);
        if (resId != 0) {
            try {
                return res.getString(resId);
            } catch (Resources.NotFoundException e) {
                Log.w(TAG, "Unable to resolve string attribute resource 0x"
                        + Integer.toHexString(resId), e);
            }
        }
        return attrs.getAttributeValue(index);
    }

    private static boolean evaluateConfigConstraint(
            @NonNull Resources res, int resId, @Nullable String rawValue, int mask) {
        boolean negate = false;
        int resolvedId = resId;
        if (resolvedId == 0 && rawValue != null) {
            String spec = rawValue.trim();
            if (spec.startsWith("!")) {
                negate = true;
                spec = spec.substring(1).trim();
            }
            if ("true".equalsIgnoreCase(spec)) {
                return !negate;
            }
            if ("false".equalsIgnoreCase(spec)) {
                return negate;
            }
            resolvedId = resolveNamedConfigId(res, spec);
        }
        if (resolvedId == 0) {
            return true;
        }
        try {
            final String type = res.getResourceTypeName(resolvedId);
            boolean matched;
            if ("bool".equals(type)) {
                matched = res.getBoolean(resolvedId);
            } else if ("integer".equals(type)) {
                final int value = res.getInteger(resolvedId);
                matched = mask != 0 ? (value & mask) != 0 : value != 0;
            } else if ("string".equals(type)) {
                final String s = res.getString(resolvedId);
                matched = s != null && !s.isEmpty();
            } else {
                matched = true;
            }
            return negate ? !matched : matched;
        } catch (Resources.NotFoundException e) {
            Log.w(TAG, "Unable to evaluate config constraint 0x"
                    + Integer.toHexString(resolvedId), e);
            return false;
        }
    }

    private static int resolveNamedConfigId(@NonNull Resources res, @NonNull String spec) {
        String normalized = spec;
        if (normalized.startsWith("lineageos.platform:")) {
            normalized = LOSHALSHIM_RES_PKG + normalized.substring("lineageos.platform".length());
        }
        int id = res.getIdentifier(normalized, null, null);
        if (id != 0) {
            return id;
        }
        id = res.getIdentifier(normalized, "bool", LOSHALSHIM_RES_PKG);
        if (id != 0) {
            return id;
        }
        id = res.getIdentifier(normalized, "integer", LOSHALSHIM_RES_PKG);
        if (id != 0) {
            return id;
        }
        return res.getIdentifier(normalized, "bool", "android");
    }

    private static boolean hasRequiredFeature(@NonNull Context context, @NonNull String feature) {
        boolean negate = feature.startsWith("!");
        String name = negate ? feature.substring(1) : feature;
        boolean supported;
        if (name.startsWith(LINEAGE_HARDWARE_PREFIX)) {
            final String hwFeature = name.substring(LINEAGE_HARDWARE_PREFIX.length());
            supported = LineageHardwareManager.getInstance(context).isSupported(hwFeature);
        } else {
            supported = hasSystemFeature(context, name);
        }
        return negate ? !supported : supported;
    }

    private static boolean hasRequiredProperty(@NonNull String spec) {
        boolean negate = spec.startsWith("!");
        String prop = negate ? spec.substring(1) : spec;
        final String value = SystemProperties.get(prop, "");
        final boolean present = !value.isEmpty() && !"0".equals(value)
                && !"false".equalsIgnoreCase(value);
        return negate ? !present : present;
    }

    public static boolean isPackageInstalled(
            @NonNull Context context, @Nullable String pkg, boolean ignoreState) {
        if (pkg == null || pkg.isEmpty()) {
            return false;
        }
        try {
            final PackageInfo pi = context.getPackageManager().getPackageInfo(pkg, 0);
            if (!pi.applicationInfo.enabled && !ignoreState) {
                return false;
            }
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    public static boolean hasSystemFeature(@NonNull Context context, @NonNull String feature) {
        return context.getPackageManager().hasSystemFeature(feature);
    }

    public static boolean isVoiceCapable(@NonNull Context context) {
        final TelephonyManager tm = context.getSystemService(TelephonyManager.class);
        return tm != null && tm.isVoiceCapable();
    }

    public static boolean resolveIntent(@NonNull Context context, @NonNull Intent intent) {
        final PackageManager pm = context.getPackageManager();
        final List<ResolveInfo> results = pm.queryIntentActivitiesAsUser(
                intent, PackageManager.MATCH_SYSTEM_ONLY, UserHandle.myUserId());
        for (ResolveInfo resolveInfo : results) {
            if (resolveInfo.activityInfo != null
                    && resolveInfo.activityInfo.applicationInfo != null
                    && (resolveInfo.activityInfo.applicationInfo.flags
                            & ApplicationInfo.FLAG_SYSTEM) != 0) {
                return true;
            }
        }
        return false;
    }

    public static boolean resolveIntent(@NonNull Context context, @NonNull String action) {
        return resolveIntent(context, new Intent(action));
    }

    public static int getAttr(@NonNull Context context, int attr, int fallbackAttr) {
        android.util.TypedValue value = new android.util.TypedValue();
        context.getTheme().resolveAttribute(attr, value, true);
        if (value.resourceId != 0) {
            return attr;
        }
        return fallbackAttr;
    }
}
