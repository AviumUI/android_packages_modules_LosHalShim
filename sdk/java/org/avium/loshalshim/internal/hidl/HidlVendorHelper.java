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

package org.avium.loshalshim.internal.hidl;

import android.os.DeadObjectException;
import android.os.HidlSupport;
import android.os.HwBinder;
import android.os.HwBlob;
import android.os.HwParcel;
import android.os.IHwBinder;
import android.os.RemoteException;
import android.os.ServiceSpecificException;
import android.os.SystemClock;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.nio.charset.StandardCharsets;
import java.util.NoSuchElementException;
import java.util.Objects;

/**
 * Thread-safe, zero-leak helper for communicating with legacy vendor HIDL HALs
 * using raw {@link IHwBinder} transactions and {@link HwBlob} marshalling without
 * requiring generated HIDL Java stubs.
 *
 * <p>Uses strictly non-blocking {@link HwBinder#getService(String, String, boolean)}
 * probes, always releases request and reply {@link HwParcel} instances in {@code finally}
 * blocks, registers a generation-tagged {@link IHwBinder.DeathRecipient} that is always
 * unlinked on death/invalidation/close, and rate-limits reconnect probes without spawning
 * background threads.
 *
 * @hide
 */
public final class HidlVendorHelper {
    private static final String TAG = "HidlVendorHelper";

    /** Default HIDL service instance name. */
    public static final String DEFAULT_INSTANCE = "default";

    /** Transaction code for {@code isEnabled() generates (bool rc)}. */
    public static final int CODE_IS_ENABLED = 1;
    /** Transaction code for {@code setEnabled(bool enabled) generates (bool rc)}. */
    public static final int CODE_SET_ENABLED = 2;

    // Exact 64-bit HIDL ABI struct sizes & field offsets verified via hidl-gen.
    private static final int HIDL_VEC_SIZE = 16;
    private static final long HIDL_VEC_BUFFER_OFFSET = 0L;
    private static final long HIDL_VEC_SIZE_OFFSET = 8L;

    private static final int RANGE_SIZE = 12;
    private static final int FLOAT_RANGE_SIZE = 12;
    private static final int HSIC_SIZE = 20;
    private static final int DISPLAY_MODE_SIZE = 24;
    private static final int GESTURE_SIZE = 32;

    private static final int MAX_VECTOR_SIZE = 4096;

    // Bounded reconnect cooldowns so callers never spin on missing or crashing HALs.
    private static final long RECONNECT_COOLDOWN_MS = 2_000L;
    private static final long MISS_COOLDOWN_MS = 30_000L;

    /** Callback that populates request parameters into a {@link HwParcel}. */
    @FunctionalInterface
    public interface ParcelWriter {
        /**
         * Writes method arguments to {@code request} after the interface token.
         *
         * @param request the request parcel
         */
        void write(@NonNull HwParcel request);
    }

    /** Callback that unmarshals a return value from a {@link HwParcel}. */
    @FunctionalInterface
    public interface ParcelReader<T> {
        /**
         * Reads the method result from {@code reply} after {@link HwParcel#verifySuccess()}.
         *
         * @param reply the reply parcel
         * @return the decoded return value
         */
        T read(@NonNull HwParcel reply);
    }

    private final String mFqName;
    private final String mInstanceName;
    @Nullable
    private final Runnable mOnDeath;

    private final Object mLock = new Object();
    @Nullable
    private IHwBinder mBinder;
    private long mGeneration;
    private boolean mEverConnected;
    private boolean mClosed;
    private long mLastProbeElapsedMs = -MISS_COOLDOWN_MS;

    private final IHwBinder.DeathRecipient mDeathRecipient = new IHwBinder.DeathRecipient() {
        @Override
        public void serviceDied(long cookie) {
            final IHwBinder deadBinder;
            synchronized (mLock) {
                if (mBinder != null && mGeneration == cookie) {
                    deadBinder = mBinder;
                    mBinder = null;
                    // Allow prompt lazy reconnection on the next call after cooldown.
                    mLastProbeElapsedMs = SystemClock.elapsedRealtime() - RECONNECT_COOLDOWN_MS;
                } else {
                    deadBinder = null;
                }
            }
            if (deadBinder != null) {
                Log.w(TAG, mFqName + "/" + mInstanceName + ": HIDL service died");
                safeUnlinkToDeath(deadBinder, this);
                if (mOnDeath != null) {
                    try {
                        mOnDeath.run();
                    } catch (Throwable t) {
                        Log.w(TAG, mFqName + ": onDeath callback threw", t);
                    }
                }
            }
        }
    };

    /**
     * Creates a helper bound lazily to the {@code "default"} instance of {@code fqName}.
     *
     * @param fqName fully-qualified HIDL interface descriptor (e.g.
     *               {@code "vendor.lineage.touch@1.0::IGloveMode"})
     */
    public HidlVendorHelper(@NonNull String fqName) {
        this(fqName, DEFAULT_INSTANCE, null);
    }

    /**
     * Creates a helper bound lazily to {@code fqName}/{@code instanceName}.
     *
     * @param fqName       fully-qualified HIDL interface descriptor
     * @param instanceName HIDL instance name
     * @param onDeath      optional callback invoked when the remote HIDL service dies
     */
    public HidlVendorHelper(@NonNull String fqName, @NonNull String instanceName,
            @Nullable Runnable onDeath) {
        mFqName = Objects.requireNonNull(fqName, "fqName");
        mInstanceName = Objects.requireNonNull(instanceName, "instanceName");
        mOnDeath = onDeath;
    }

    /**
     * Returns the fully-qualified HIDL interface name managed by this helper.
     */
    @NonNull
    public String getFqName() {
        return mFqName;
    }

    /**
     * Returns whether HIDL transport is supported on this device.
     */
    public static boolean isHidlSupported() {
        try {
            return HidlSupport.isHidlSupported();
        } catch (LinkageError | RuntimeException e) {
            return true;
        }
    }

    /**
     * Returns {@code true} if the target HIDL service is currently reachable.
     */
    public boolean isAvailable() {
        return getBinder() != null;
    }

    /**
     * Returns the cached {@link IHwBinder} or attempts a non-blocking, rate-limited probe
     * via {@link HwBinder#getService(String, String, boolean)}.
     */
    @Nullable
    public IHwBinder getBinder() {
        if (!isHidlSupported()) {
            return null;
        }

        final long now = SystemClock.elapsedRealtime();
        synchronized (mLock) {
            if (mClosed) {
                return null;
            }
            if (mBinder != null) {
                return mBinder;
            }
            final long cooldown = mEverConnected ? RECONNECT_COOLDOWN_MS : MISS_COOLDOWN_MS;
            if (now - mLastProbeElapsedMs < cooldown) {
                return null;
            }
            mLastProbeElapsedMs = now;
        }

        final IHwBinder probed = probeServiceNonBlocking(mFqName, mInstanceName);
        if (probed == null) {
            return null;
        }

        synchronized (mLock) {
            if (mClosed) {
                return null;
            }
            if (mBinder != null) {
                return mBinder;
            }
            final long generation = ++mGeneration;
            if (!safeLinkToDeath(probed, mDeathRecipient, generation)) {
                return null;
            }
            mBinder = probed;
            mEverConnected = true;
            return probed;
        }
    }

    /**
     * Invalidates a stale binder reference and unlinks its {@link IHwBinder.DeathRecipient}.
     *
     * @param stale the binder that failed with a dead-object error
     */
    public void invalidate(@Nullable IHwBinder stale) {
        if (stale == null) {
            return;
        }
        final IHwBinder toUnlink;
        synchronized (mLock) {
            if (mBinder == stale) {
                toUnlink = mBinder;
                mBinder = null;
            } else {
                toUnlink = null;
            }
        }
        if (toUnlink != null) {
            safeUnlinkToDeath(toUnlink, mDeathRecipient);
        }
    }

    /**
     * Permanently closes this helper and unlinks any active {@link IHwBinder.DeathRecipient}.
     */
    public void close() {
        final IHwBinder toUnlink;
        synchronized (mLock) {
            mClosed = true;
            toUnlink = mBinder;
            mBinder = null;
        }
        if (toUnlink != null) {
            safeUnlinkToDeath(toUnlink, mDeathRecipient);
        }
    }

    /**
     * Executes a synchronous HIDL transaction with guaranteed {@link HwParcel} cleanup.
     *
     * @param code   1-based HIDL transaction code
     * @param writer optional request argument serializer
     * @param reader reply deserializer
     * @param <T>    return type
     * @return decoded return value
     * @throws RemoteException if the service is unavailable or the transaction fails
     */
    public <T> T transact(int code, @Nullable ParcelWriter writer,
            @NonNull ParcelReader<T> reader) throws RemoteException {
        Objects.requireNonNull(reader, "reader");
        final IHwBinder binder = getBinder();
        if (binder == null) {
            throw new RemoteException(mFqName + "/" + mInstanceName + " is unavailable");
        }

        final HwParcel request = new HwParcel();
        final HwParcel reply = new HwParcel();
        try {
            request.writeInterfaceToken(mFqName);
            if (writer != null) {
                writer.write(request);
            }
            binder.transact(code, request, reply, 0 /* flags */);
            reply.verifySuccess();
            request.releaseTemporaryStorage();
            return reader.read(reply);
        } catch (DeadObjectException e) {
            invalidate(binder);
            throw e;
        } finally {
            request.release();
            reply.release();
        }
    }

    /**
     * Invokes {@code isEnabled() generates (bool rc)} (transaction code 1).
     *
     * @return current enabled state from the HIDL HAL
     * @throws RemoteException if the transaction fails
     */
    public boolean callIsEnabled() throws RemoteException {
        return Boolean.TRUE.equals(transact(CODE_IS_ENABLED, null, HwParcel::readBool));
    }

    /**
     * Invokes {@code setEnabled(bool enabled) generates (bool rc)} (transaction code 2)
     * and returns the raw HIDL boolean return value.
     *
     * @param enabled desired state
     * @return raw boolean returned by the HIDL HAL
     * @throws RemoteException if the transaction fails
     */
    public boolean callSetEnabledRaw(boolean enabled) throws RemoteException {
        return Boolean.TRUE.equals(transact(
                CODE_SET_ENABLED,
                req -> req.writeBool(enabled),
                HwParcel::readBool));
    }

    /**
     * Invokes {@code setEnabled(bool enabled) generates (bool rc)} (transaction code 2)
     * and throws {@link ServiceSpecificException} if the HAL returns {@code false}.
     *
     * @param enabled desired state
     * @throws RemoteException          if IPC fails
     * @throws ServiceSpecificException if the HAL reports failure ({@code rc == false})
     */
    public void callSetEnabledStrict(boolean enabled) throws RemoteException {
        if (!callSetEnabledRaw(enabled)) {
            throw new ServiceSpecificException(-1, mFqName + ".setEnabled returned false");
        }
    }

    // =========================================================================
    // HwBlob struct marshalling / unmarshalling (64-bit HIDL ABI)
    // =========================================================================

    /**
     * Reads {@code vendor.lineage.livedisplay@2.0::Range} ({@code int32 max; int32 min;
     * uint32 step;}, 12 bytes) from {@code parcel} into the equivalent AIDL parcelable.
     */
    @NonNull
    public static vendor.lineage.livedisplay.Range readRange(@NonNull HwParcel parcel) {
        final HwBlob blob = parcel.readBuffer(RANGE_SIZE);
        final vendor.lineage.livedisplay.Range out = new vendor.lineage.livedisplay.Range();
        out.max = blob.getInt32(0L);
        out.min = blob.getInt32(4L);
        out.step = blob.getInt32(8L);
        return out;
    }

    /**
     * Reads {@code vendor.lineage.livedisplay@2.0::FloatRange} ({@code float max; float min;
     * float step;}, 12 bytes) from {@code parcel} into the equivalent AIDL parcelable.
     */
    @NonNull
    public static vendor.lineage.livedisplay.FloatRange readFloatRange(@NonNull HwParcel parcel) {
        final HwBlob blob = parcel.readBuffer(FLOAT_RANGE_SIZE);
        final vendor.lineage.livedisplay.FloatRange out =
                new vendor.lineage.livedisplay.FloatRange();
        out.max = blob.getFloat(0L);
        out.min = blob.getFloat(4L);
        out.step = blob.getFloat(8L);
        return out;
    }

    /**
     * Reads {@code vendor.lineage.livedisplay@2.0::HSIC} (5 floats, 20 bytes) from
     * {@code parcel} into the equivalent AIDL parcelable.
     */
    @NonNull
    public static vendor.lineage.livedisplay.HSIC readHsic(@NonNull HwParcel parcel) {
        final HwBlob blob = parcel.readBuffer(HSIC_SIZE);
        final vendor.lineage.livedisplay.HSIC out = new vendor.lineage.livedisplay.HSIC();
        out.hue = blob.getFloat(0L);
        out.saturation = blob.getFloat(4L);
        out.intensity = blob.getFloat(8L);
        out.contrast = blob.getFloat(12L);
        out.saturationThreshold = blob.getFloat(16L);
        return out;
    }

    /**
     * Writes {@code vendor.lineage.livedisplay@2.0::HSIC} (5 floats, 20 bytes) into
     * {@code parcel}.
     */
    public static void writeHsic(@NonNull HwParcel parcel,
            @NonNull vendor.lineage.livedisplay.HSIC hsic) {
        Objects.requireNonNull(hsic, "hsic");
        final HwBlob blob = new HwBlob(HSIC_SIZE);
        blob.putFloat(0L, hsic.hue);
        blob.putFloat(4L, hsic.saturation);
        blob.putFloat(8L, hsic.intensity);
        blob.putFloat(12L, hsic.contrast);
        blob.putFloat(16L, hsic.saturationThreshold);
        parcel.writeBuffer(blob);
    }

    /**
     * Reads {@code vendor.lineage.livedisplay@2.0::DisplayMode} ({@code int32 id @0;
     * hidl_string name @8}, 24 bytes) from {@code parcel}.
     */
    @NonNull
    public static vendor.lineage.livedisplay.DisplayMode readDisplayMode(@NonNull HwParcel parcel) {
        final HwBlob blob = parcel.readBuffer(DISPLAY_MODE_SIZE);
        return readEmbeddedDisplayMode(parcel, blob, 0L);
    }

    /**
     * Reads {@code vec<vendor.lineage.livedisplay@2.0::DisplayMode>} from {@code parcel}.
     */
    @NonNull
    public static vendor.lineage.livedisplay.DisplayMode[] readDisplayModeVector(
            @NonNull HwParcel parcel) {
        final HwBlob vecBlob = parcel.readBuffer(HIDL_VEC_SIZE);
        final int size = vecBlob.getInt32(HIDL_VEC_SIZE_OFFSET);
        if (size <= 0) {
            return new vendor.lineage.livedisplay.DisplayMode[0];
        }
        if (size > MAX_VECTOR_SIZE) {
            throw new IllegalArgumentException("DisplayMode vector too large: " + size);
        }
        final HwBlob childBlob = parcel.readEmbeddedBuffer(
                (long) size * DISPLAY_MODE_SIZE,
                vecBlob.handle(),
                HIDL_VEC_BUFFER_OFFSET,
                true /* nullable */);
        if (childBlob == null) {
            return new vendor.lineage.livedisplay.DisplayMode[0];
        }
        final vendor.lineage.livedisplay.DisplayMode[] modes =
                new vendor.lineage.livedisplay.DisplayMode[size];
        for (int i = 0; i < size; i++) {
            modes[i] = readEmbeddedDisplayMode(parcel, childBlob, (long) i * DISPLAY_MODE_SIZE);
        }
        return modes;
    }

    @NonNull
    private static vendor.lineage.livedisplay.DisplayMode readEmbeddedDisplayMode(
            @NonNull HwParcel parcel, @NonNull HwBlob blob, long offset) {
        final vendor.lineage.livedisplay.DisplayMode mode =
                new vendor.lineage.livedisplay.DisplayMode();
        mode.id = blob.getInt32(offset + 0L);
        final String name = blob.getString(offset + 8L);
        final String safeName = name != null ? name : "";
        parcel.readEmbeddedBuffer(
                safeName.getBytes(StandardCharsets.UTF_8).length + 1,
                blob.handle(),
                offset + 8L /* offsetof(hidl_string, mBuffer) */,
                false /* nullable */);
        mode.name = safeName;
        return mode;
    }

    /**
     * Reads {@code vec<vendor.lineage.touch@1.0::Gesture>} ({@code int32 id @0;
     * hidl_string name @8; int32 keycode @24}, 32 bytes per element) from {@code parcel}.
     */
    @NonNull
    public static vendor.lineage.touch.Gesture[] readGestureVector(@NonNull HwParcel parcel) {
        final HwBlob vecBlob = parcel.readBuffer(HIDL_VEC_SIZE);
        final int size = vecBlob.getInt32(HIDL_VEC_SIZE_OFFSET);
        if (size <= 0) {
            return new vendor.lineage.touch.Gesture[0];
        }
        if (size > MAX_VECTOR_SIZE) {
            throw new IllegalArgumentException("Gesture vector too large: " + size);
        }
        final HwBlob childBlob = parcel.readEmbeddedBuffer(
                (long) size * GESTURE_SIZE,
                vecBlob.handle(),
                HIDL_VEC_BUFFER_OFFSET,
                true /* nullable */);
        if (childBlob == null) {
            return new vendor.lineage.touch.Gesture[0];
        }
        final vendor.lineage.touch.Gesture[] gestures = new vendor.lineage.touch.Gesture[size];
        for (int i = 0; i < size; i++) {
            final long elemOffset = (long) i * GESTURE_SIZE;
            final vendor.lineage.touch.Gesture g = new vendor.lineage.touch.Gesture();
            g.id = childBlob.getInt32(elemOffset + 0L);
            final String name = childBlob.getString(elemOffset + 8L);
            final String safeName = name != null ? name : "";
            parcel.readEmbeddedBuffer(
                    safeName.getBytes(StandardCharsets.UTF_8).length + 1,
                    childBlob.handle(),
                    elemOffset + 8L /* offsetof(hidl_string, mBuffer) */,
                    false /* nullable */);
            g.name = safeName;
            g.keycode = childBlob.getInt32(elemOffset + 24L);
            gestures[i] = g;
        }
        return gestures;
    }

    /**
     * Writes {@code vendor.lineage.touch@1.0::Gesture} (32 bytes) into {@code parcel}.
     */
    public static void writeGesture(@NonNull HwParcel parcel,
            @NonNull vendor.lineage.touch.Gesture gesture) {
        Objects.requireNonNull(gesture, "gesture");
        final HwBlob blob = new HwBlob(GESTURE_SIZE);
        blob.putInt32(0L, gesture.id);
        blob.putString(8L, gesture.name != null ? gesture.name : "");
        blob.putInt32(24L, gesture.keycode);
        parcel.writeBuffer(blob);
    }

    @Nullable
    private static IHwBinder probeServiceNonBlocking(@NonNull String fqName,
            @NonNull String instanceName) {
        try {
            return HwBinder.getService(fqName, instanceName, false /* retry */);
        } catch (NoSuchElementException e) {
            return null;
        } catch (SecurityException e) {
            Log.w(TAG, "Permission denied probing HIDL service " + fqName + "/" + instanceName, e);
            return null;
        } catch (RemoteException | RuntimeException e) {
            Log.w(TAG, "Failed probing HIDL service " + fqName + "/" + instanceName, e);
            return null;
        }
    }

    private static boolean safeLinkToDeath(@NonNull IHwBinder binder,
            @NonNull IHwBinder.DeathRecipient recipient, long cookie) {
        try {
            return binder.linkToDeath(recipient, cookie);
        } catch (RuntimeException e) {
            Log.w(TAG, "Failed linking HIDL DeathRecipient", e);
            return false;
        }
    }

    private static void safeUnlinkToDeath(@NonNull IHwBinder binder,
            @NonNull IHwBinder.DeathRecipient recipient) {
        try {
            binder.unlinkToDeath(recipient);
        } catch (RuntimeException ignored) {
            // Binder may already be dead or unlinked.
        }
    }
}
