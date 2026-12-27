/*
 * Copyright (C) 2026 The AviumUI Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.loshalshim.settings;

import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.RemoteException;
import android.text.TextUtils;

import androidx.fragment.app.Fragment;
import androidx.lifecycle.Lifecycle;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceScreen;
import androidx.preference.SwitchPreferenceCompat;

import com.android.settingslib.widget.FooterPreference;
import com.android.settingslib.widget.SettingsBasePreferenceFragment;

import org.avium.loshalshim.accessories.AccessoriesInterface;
import org.avium.loshalshim.accessories.AccessoryInfo;
import org.avium.loshalshim.accessories.AccessoryStatus;
import org.avium.loshalshim.accessories.AccessoryType;
import org.avium.loshalshim.accessories.BatteryInfo;
import org.avium.loshalshim.accessories.BatteryStatus;
import org.avium.loshalshim.accessories.DataLinkType;
import org.avium.loshalshim.accessories.IAccessoriesCallback;
import org.avium.loshalshim.accessories.IAccessory;
import org.avium.loshalshim.accessories.IAccessoryCallback;
import org.avium.loshalshim.accessories.IAccessoryPairingCallback;
import org.avium.loshalshim.accessories.PairingStatus;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class AccessoriesActivity extends BaseLosSettingsActivity {
    @Override
    protected int getTitleResId() {
        return R.string.los_accessories_title;
    }

    @Override
    protected Fragment createFragment() {
        return new AccessoriesFragment();
    }

    public static class AccessoriesFragment extends SettingsBasePreferenceFragment {
        private final Handler mMainHandler = new Handler(Looper.getMainLooper());
        private final Map<IBinder, AccessoryEntry> mEntries = new LinkedHashMap<>();
        private AccessoriesInterface mAccessories;
        private boolean mCallbackRegistered = false;

        private static final class AccessoryEntry {
            final IAccessory proxy;
            AccessoryInfo info;
            byte pairingStatus = PairingStatus.IDLE;
            IAccessoryCallback infoCallback;
            IAccessoryPairingCallback pairingCallback;

            AccessoryEntry(IAccessory proxy, AccessoryInfo info) {
                this.proxy = proxy;
                this.info = info;
            }
        }

        private boolean isCallbackActive() {
            return mCallbackRegistered
                    && isAdded()
                    && getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.STARTED);
        }

        private final IAccessoriesCallback mAccessoriesCallback = new IAccessoriesCallback.Stub() {
            @Override
            public void onAccessoryAdded(IAccessory accessory) {
                if (accessory == null) return;
                mMainHandler.post(() -> {
                    if (!isCallbackActive()) return;
                    addOrUpdateAccessory(accessory);
                    rebuildScreen();
                });
            }

            @Override
            public void onAccessoryRemoved(IAccessory accessory) {
                if (accessory == null) return;
                mMainHandler.post(() -> {
                    if (!isCallbackActive()) return;
                    removeAccessory(accessory);
                    rebuildScreen();
                });
            }
        };

        @Override
        public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
            final Context ctx = requireContext();
            mAccessories = AccessoriesInterface.getInstance(ctx);
            PreferenceScreen screen = getPreferenceManager().createPreferenceScreen(ctx);
            setPreferenceScreen(screen);
            rebuildScreen();
        }

        @Override
        public void onStart() {
            super.onStart();
            if (mAccessories != null && !mCallbackRegistered) {
                mCallbackRegistered = true;
                mAccessories.registerCallback(mAccessoriesCallback);
                IAccessory[] existing = mAccessories.getAccessories();
                if (existing != null) {
                    for (IAccessory acc : existing) {
                        if (acc != null) {
                            addOrUpdateAccessory(acc);
                        }
                    }
                }
                rebuildScreen();
            }
        }

        @Override
        public void onStop() {
            super.onStop();
            if (mAccessories != null && mCallbackRegistered) {
                mAccessories.unregisterCallback(mAccessoriesCallback);
                mCallbackRegistered = false;
            }
            for (AccessoryEntry entry : new ArrayList<>(mEntries.values())) {
                unregisterEntryCallbacks(entry);
            }
            mEntries.clear();
            mMainHandler.removeCallbacksAndMessages(null);
        }

        private void addOrUpdateAccessory(IAccessory accessory) {
            IBinder binder = accessory.asBinder();
            if (mEntries.containsKey(binder)) {
                return;
            }
            AccessoryInfo info = null;
            try {
                info = accessory.getAccessoryInfo();
            } catch (RemoteException | RuntimeException ignored) {
            }
            if (info == null) {
                return;
            }

            final AccessoryEntry entry = new AccessoryEntry(accessory, info);
            entry.infoCallback = new IAccessoryCallback.Stub() {
                @Override
                public void onAccessoryInfoUpdated(AccessoryInfo updated) {
                    if (updated == null) return;
                    mMainHandler.post(() -> {
                        if (!isCallbackActive() || !mEntries.containsKey(binder)) return;
                        entry.info = updated;
                        rebuildScreen();
                    });
                }
            };
            entry.pairingCallback = new IAccessoryPairingCallback.Stub() {
                @Override
                public void onPairingStatusUpdated(byte status) {
                    mMainHandler.post(() -> {
                        if (!isCallbackActive() || !mEntries.containsKey(binder)) return;
                        entry.pairingStatus = status;
                        rebuildScreen();
                    });
                }
            };

            mEntries.put(binder, entry);
            try {
                accessory.registerCallback(entry.infoCallback);
                accessory.registerPairingCallback(entry.pairingCallback);
            } catch (RemoteException | RuntimeException ignored) {
            }
        }

        private void removeAccessory(IAccessory accessory) {
            AccessoryEntry removed = mEntries.remove(accessory.asBinder());
            if (removed != null) {
                unregisterEntryCallbacks(removed);
            }
        }

        private static void unregisterEntryCallbacks(AccessoryEntry entry) {
            try {
                if (entry.infoCallback != null) {
                    entry.proxy.unregisterCallback(entry.infoCallback);
                }
            } catch (RemoteException | RuntimeException ignored) {
            }
            try {
                if (entry.pairingCallback != null) {
                    entry.proxy.unregisterPairingCallback(entry.pairingCallback);
                }
            } catch (RemoteException | RuntimeException ignored) {
            }
        }

        private void rebuildScreen() {
            if (!isAdded()) return;
            final Context ctx = requireContext();
            PreferenceScreen screen = getPreferenceScreen();
            if (screen == null) return;
            screen.removeAll();

            if (mEntries.isEmpty()) {
                Preference empty = new Preference(ctx);
                empty.setKey("los_acc_empty");
                empty.setTitle(R.string.los_accessories_empty);
                empty.setSummary(R.string.los_accessories_empty_summary);
                empty.setSelectable(false);
                screen.addPreference(empty);
            } else {
                PreferenceCategory cat = new PreferenceCategory(ctx);
                cat.setTitle(R.string.los_accessories_connected_category);
                screen.addPreference(cat);

                for (final AccessoryEntry entry : mEntries.values()) {
                    final AccessoryInfo info = entry.info;
                    if (info == null) continue;

                    final String title = !TextUtils.isEmpty(info.displayName)
                            ? info.displayName
                            : (!TextUtils.isEmpty(info.id) ? info.id : getTypeLabel(info.type));
                    final String summary = buildAccessorySummary(info);

                    if (info.supportsToggling && info.status != AccessoryStatus.DISCONNECTED) {
                        SwitchPreferenceCompat sw = new SwitchPreferenceCompat(ctx);
                        sw.setPersistent(false);
                        sw.setKey("los_acc_" + info.id);
                        sw.setTitle(title);
                        sw.setSummary(summary);
                        sw.setChecked(info.status == AccessoryStatus.ENABLED);
                        sw.setOnPreferenceChangeListener((p, val) -> {
                            try {
                                entry.proxy.setEnabled((Boolean) val);
                                return true;
                            } catch (RemoteException | RuntimeException e) {
                                return false;
                            }
                        });
                        cat.addPreference(sw);
                    } else {
                        Preference p = new Preference(ctx);
                        p.setPersistent(false);
                        p.setKey("los_acc_" + info.id);
                        p.setTitle(title);
                        p.setSummary(summary);
                        p.setSelectable(false);
                        cat.addPreference(p);
                    }

                    if (entry.pairingStatus == PairingStatus.FAILED) {
                        Preference retry = new Preference(ctx);
                        retry.setPersistent(false);
                        retry.setKey("los_acc_pair_" + info.id);
                        retry.setTitle(R.string.los_accessory_pairing_failed_title);
                        retry.setSummary(R.string.los_accessory_pairing_failed_summary);
                        retry.setOnPreferenceClickListener(p -> {
                            try {
                                entry.proxy.retryPairing();
                            } catch (RemoteException | RuntimeException ignored) {
                            }
                            return true;
                        });
                        cat.addPreference(retry);
                    } else if (entry.pairingStatus == PairingStatus.PAIRING) {
                        Preference pairing = new Preference(ctx);
                        pairing.setPersistent(false);
                        pairing.setKey("los_acc_pair_" + info.id);
                        pairing.setTitle(R.string.los_accessory_pairing_in_progress);
                        pairing.setSelectable(false);
                        cat.addPreference(pairing);
                    } else if (entry.pairingStatus == PairingStatus.BLUETOOTH_DISABLED) {
                        Preference btOff = new Preference(ctx);
                        btOff.setPersistent(false);
                        btOff.setKey("los_acc_pair_" + info.id);
                        btOff.setTitle(R.string.los_accessory_pairing_bt_disabled);
                        btOff.setSelectable(false);
                        cat.addPreference(btOff);
                    }
                }
            }

            FooterPreference footer = new FooterPreference.Builder(ctx)
                    .setKey("los_acc_footer")
                    .setTitle(R.string.los_accessories_footer)
                    .build();
            screen.addPreference(footer);
        }

        private String getTypeLabel(byte type) {
            if (type == AccessoryType.KEYBOARD) {
                return getString(R.string.los_accessory_type_keyboard);
            }
            if (type == AccessoryType.ACTIVE_PEN) {
                return getString(R.string.los_accessory_type_active_pen);
            }
            return getString(R.string.los_accessories_title);
        }

        private String buildAccessorySummary(AccessoryInfo info) {
            List<String> parts = new ArrayList<>();
            parts.add(getTypeLabel(info.type));

            if (info.status == AccessoryStatus.DISCONNECTED) {
                parts.add(getString(R.string.los_accessory_status_disconnected));
            } else if (info.status == AccessoryStatus.DISABLED) {
                parts.add(getString(R.string.los_accessory_status_disabled));
            } else if (info.status == AccessoryStatus.ENABLED) {
                parts.add(getString(R.string.los_accessory_status_enabled));
            }

            if (info.batteryInfo != null
                    && info.batteryInfo.levelPercentage != BatteryInfo.BATTERY_LEVEL_UNKNOWN) {
                if (info.batteryInfo.status == BatteryStatus.CHARGING) {
                    parts.add(getString(R.string.los_accessory_battery_charging,
                            info.batteryInfo.levelPercentage));
                } else {
                    parts.add(getString(R.string.los_accessory_battery_level,
                            info.batteryInfo.levelPercentage));
                }
            }

            if (info.dataLinkInfo != null) {
                if (info.dataLinkInfo.type == DataLinkType.BLUETOOTH_LE) {
                    parts.add(getString(R.string.los_accessory_link_ble));
                } else if (info.dataLinkInfo.type == DataLinkType.USB) {
                    parts.add(getString(R.string.los_accessory_link_usb));
                }
            }

            if (!TextUtils.isEmpty(info.firmwareVersion)) {
                parts.add(getString(R.string.los_accessory_firmware, info.firmwareVersion));
            }

            return TextUtils.join(" • ", parts);
        }
    }
}
