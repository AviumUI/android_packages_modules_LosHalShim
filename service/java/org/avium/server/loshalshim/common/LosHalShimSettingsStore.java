/*
 * Copyright (C) 2026 The AviumUI Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.server.loshalshim.common;

import android.app.ActivityManager;
import android.net.Uri;
import android.os.Binder;
import android.os.Environment;
import android.os.FileUtils;
import android.os.Handler;
import android.os.UserHandle;
import android.util.AtomicFile;
import android.util.Log;
import android.util.SparseArray;
import android.util.Xml;

import org.avium.internal.loshalshim.LosHalShimSettingsInternal;
import org.avium.loshalshim.providers.LineageSettings;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlSerializer;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Private per-user settings store living strictly inside {@code system_server}'s
 * {@code /data/system/users/<userId>/loshalshim_settings.xml} (mode 0600) so zero
 * custom keys are ever exposed in {@link android.provider.Settings.Secure} to user apps.
 */
public final class LosHalShimSettingsStore {
    private static final String TAG = "LosHalShimSettingsStore";
    private static final String FILE_NAME = "loshalshim_settings.xml";
    private static final String TAG_ROOT = "settings";
    private static final String TAG_ITEM = "setting";
    private static final String ATTR_KEY = "name";
    private static final String ATTR_VALUE = "value";

    public interface OnSettingChangedListener {
        void onSettingChanged(Uri uri);
    }

    private static final class ListenerEntry {
        final Set<String> keys;
        final Handler handler;
        final OnSettingChangedListener listener;

        ListenerEntry(Set<String> keys, Handler handler, OnSettingChangedListener listener) {
            this.keys = keys;
            this.handler = handler;
            this.listener = listener;
        }
    }

    private static final Object sLock = new Object();
    private static final SparseArray<Map<String, String>> sCache = new SparseArray<>();
    private static final CopyOnWriteArrayList<ListenerEntry> sListeners =
            new CopyOnWriteArrayList<>();
    private static final CopyOnWriteArrayList<LosHalShimSettingsInternal.Listener>
            sInternalListeners = new CopyOnWriteArrayList<>();

    private LosHalShimSettingsStore() {
    }

    private static int resolveUserId(int userId) {
        if (userId == UserHandle.USER_CURRENT || userId == UserHandle.USER_CURRENT_OR_SELF) {
            final long token = Binder.clearCallingIdentity();
            try {
                return ActivityManager.getCurrentUser();
            } catch (Throwable t) {
                return UserHandle.USER_SYSTEM;
            } finally {
                Binder.restoreCallingIdentity(token);
            }
        }
        return userId < 0 ? UserHandle.USER_SYSTEM : userId;
    }

    private static File getSettingsFile(int userId) {
        File userDir = Environment.getDataSystemDeDirectory(userId);
        if (!userDir.exists()) {
            userDir = new File("/data/system/users/" + userId);
        }
        return new File(userDir, FILE_NAME);
    }

    private static Map<String, String> loadLocked(int userId) {
        Map<String, String> map = sCache.get(userId);
        if (map != null) {
            return map;
        }
        map = new HashMap<>();
        File file = getSettingsFile(userId);
        if (file.isFile()) {
            AtomicFile atomic = new AtomicFile(file);
            try (FileInputStream fis = atomic.openRead()) {
                XmlPullParser parser = Xml.newPullParser();
                parser.setInput(fis, StandardCharsets.UTF_8.name());
                int event;
                while ((event = parser.next()) != XmlPullParser.END_DOCUMENT) {
                    if (event == XmlPullParser.START_TAG && TAG_ITEM.equals(parser.getName())) {
                        String k = parser.getAttributeValue(null, ATTR_KEY);
                        String v = parser.getAttributeValue(null, ATTR_VALUE);
                        if (k != null && v != null) {
                            map.put(k, v);
                        }
                    }
                }
            } catch (Exception e) {
                Log.w(TAG, "Failed reading " + file, e);
            }
        }
        sCache.put(userId, map);
        return map;
    }

    private static boolean persistLocked(int userId, Map<String, String> map) {
        File file = getSettingsFile(userId);
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        AtomicFile atomic = new AtomicFile(file);
        FileOutputStream fos = null;
        try {
            fos = atomic.startWrite();
            XmlSerializer serializer = Xml.newSerializer();
            serializer.setOutput(fos, StandardCharsets.UTF_8.name());
            serializer.startDocument(null, true);
            serializer.startTag(null, TAG_ROOT);
            for (Map.Entry<String, String> entry : map.entrySet()) {
                if (entry.getKey() == null || entry.getValue() == null) continue;
                serializer.startTag(null, TAG_ITEM);
                serializer.attribute(null, ATTR_KEY, entry.getKey());
                serializer.attribute(null, ATTR_VALUE, entry.getValue());
                serializer.endTag(null, TAG_ITEM);
            }
            serializer.endTag(null, TAG_ROOT);
            serializer.endDocument();
            atomic.finishWrite(fos);
            FileUtils.setPermissions(file.getPath(), 0600, -1, -1);
            return true;
        } catch (IOException e) {
            Log.e(TAG, "Failed writing " + file, e);
            if (fos != null) {
                atomic.failWrite(fos);
            }
            return false;
        }
    }

    public static String getString(String key, int userId) {
        if (key == null) return null;
        int resolved = resolveUserId(userId);
        synchronized (sLock) {
            return loadLocked(resolved).get(key);
        }
    }

    public static int getInt(String key, int def, int userId) {
        final String value = getString(key, userId);
        if (value == null) {
            return def;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return def;
        }
    }

    public static float getFloat(String key, float def, int userId) {
        final String value = getString(key, userId);
        if (value == null) {
            return def;
        }
        try {
            return Float.parseFloat(value);
        } catch (NumberFormatException e) {
            return def;
        }
    }

    public static boolean putString(String key, String value, int userId) {
        if (key == null) return false;
        int resolved = resolveUserId(userId);
        boolean ok;
        synchronized (sLock) {
            Map<String, String> map = loadLocked(resolved);
            if (value == null) {
                map.remove(key);
            } else {
                map.put(key, value);
            }
            ok = persistLocked(resolved, map);
        }
        if (ok) {
            notifyListeners(key, resolved);
        }
        return ok;
    }

    public static void registerListener(Handler handler, OnSettingChangedListener listener,
            Uri... uris) {
        if (listener == null || uris == null || uris.length == 0) return;
        Set<String> keys = new HashSet<>();
        for (Uri uri : uris) {
            if (uri != null && uri.getLastPathSegment() != null) {
                keys.add(uri.getLastPathSegment());
            }
        }
        if (!keys.isEmpty()) {
            sListeners.add(new ListenerEntry(keys, handler, listener));
        }
    }

    public static void unregisterListener(OnSettingChangedListener listener) {
        if (listener == null) return;
        for (ListenerEntry entry : sListeners) {
            if (entry.listener == listener) {
                sListeners.remove(entry);
            }
        }
    }

    public static void registerInternalListener(LosHalShimSettingsInternal.Listener listener) {
        if (listener != null) {
            sInternalListeners.addIfAbsent(listener);
        }
    }

    public static void unregisterInternalListener(LosHalShimSettingsInternal.Listener listener) {
        if (listener != null) {
            sInternalListeners.remove(listener);
        }
    }

    private static void notifyListeners(String key, int resolvedUserId) {
        final Uri uri = LineageSettings.System.getUriFor(key);
        for (ListenerEntry entry : sListeners) {
            if (entry.keys.contains(key)) {
                if (entry.handler != null) {
                    entry.handler.post(() -> entry.listener.onSettingChanged(uri));
                } else {
                    entry.listener.onSettingChanged(uri);
                }
            }
        }
        for (LosHalShimSettingsInternal.Listener listener : sInternalListeners) {
            try {
                listener.onSettingChanged(key, resolvedUserId);
            } catch (Throwable t) {
                Log.w(TAG, "Internal settings listener failed for key " + key, t);
            }
        }
    }
}
