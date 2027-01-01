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

package org.lineageos.internal.util;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

/**
 * Compatibility utility class providing leak-free sysfs/file read and write helpers
 * for LineageOS device-specific parts applications.
 */
public final class FileUtils {
    private static final String TAG = "FileUtils";

    private FileUtils() {
    }

    /**
     * Reads the first line of text from the specified file.
     *
     * @param fileName absolute path to read
     * @return the first line read, or {@code null} on error
     */
    @Nullable
    public static String readOneLine(@Nullable String fileName) {
        if (fileName == null) {
            return null;
        }
        try (BufferedReader reader = new BufferedReader(new FileReader(fileName), 512)) {
            return reader.readLine();
        } catch (FileNotFoundException e) {
            Log.w(TAG, "No such file " + fileName + " for reading", e);
        } catch (IOException e) {
            Log.e(TAG, "Could not read from file " + fileName, e);
        }
        return null;
    }

    /**
     * Reads the first line of text from {@code fileName} and parses it as an integer.
     *
     * @param fileName     absolute path to read
     * @param defaultValue value returned if reading or parsing fails
     * @return parsed integer value or {@code defaultValue}
     */
    public static int readOneLineAsInt(@Nullable String fileName, int defaultValue) {
        final String line = readOneLine(fileName);
        if (line == null) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(line.trim());
        } catch (NumberFormatException e) {
            Log.w(TAG, "Could not parse int from " + fileName + ": " + line, e);
            return defaultValue;
        }
    }

    /**
     * Writes a single string value to {@code fileName}.
     *
     * @param fileName absolute path to write
     * @param value    string value to write
     * @return {@code true} if the write succeeded
     */
    public static boolean writeLine(@Nullable String fileName, @Nullable String value) {
        if (fileName == null || value == null) {
            return false;
        }
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(fileName))) {
            writer.write(value);
            writer.flush();
            return true;
        } catch (FileNotFoundException e) {
            Log.w(TAG, "No such file " + fileName + " for writing", e);
        } catch (IOException e) {
            Log.e(TAG, "Could not write to file " + fileName, e);
        }
        return false;
    }

    /**
     * Returns {@code true} if {@code fileName} exists.
     */
    public static boolean fileExists(@Nullable String fileName) {
        return fileName != null && new File(fileName).exists();
    }

    /**
     * Returns {@code true} if {@code fileName} exists and can be read.
     */
    public static boolean isFileReadable(@Nullable String fileName) {
        if (fileName == null) {
            return false;
        }
        final File file = new File(fileName);
        return file.exists() && file.canRead();
    }

    /**
     * Returns {@code true} if {@code fileName} exists and can be written.
     */
    public static boolean isFileWritable(@Nullable String fileName) {
        if (fileName == null) {
            return false;
        }
        final File file = new File(fileName);
        return file.exists() && file.canWrite();
    }

    /**
     * Deletes the specified file.
     *
     * @return {@code true} if deleted successfully
     */
    public static boolean delete(@Nullable String fileName) {
        if (fileName == null) {
            return false;
        }
        final File file = new File(fileName);
        try {
            return file.delete();
        } catch (SecurityException e) {
            Log.w(TAG, "SecurityException trying to delete " + fileName, e);
            return false;
        }
    }

    /**
     * Renames {@code srcPath} to {@code dstPath}.
     *
     * @return {@code true} if renamed successfully
     */
    public static boolean rename(@NonNull String srcPath, @NonNull String dstPath) {
        final File srcFile = new File(srcPath);
        final File dstFile = new File(dstPath);
        try {
            return srcFile.renameTo(dstFile);
        } catch (SecurityException e) {
            Log.w(TAG, "SecurityException trying to rename " + srcPath + " to " + dstPath, e);
            return false;
        }
    }
}
