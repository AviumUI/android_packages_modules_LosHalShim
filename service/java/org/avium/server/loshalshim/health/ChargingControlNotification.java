/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.server.loshalshim.health;

import static org.avium.server.loshalshim.health.Util.msToString;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;

import android.graphics.drawable.Icon;
import android.os.UserHandle;
import org.avium.loshalshim.internal.hal.LosHalShimResources;

public class ChargingControlNotification {
    private final NotificationManager mNotificationManager;
    private final Context mContext;

    private static Intent createSettingsIntent() {
        Intent intent = new Intent();
        intent.setClassName("org.avium.loshalshim.settings",
                "org.avium.loshalshim.settings.ChargingControlActivity");
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return intent;
    }

    private static final int CHARGING_CONTROL_NOTIFICATION_ID = 1000;
    private static final String ACTION_CHARGING_CONTROL_CANCEL_ONCE =
            "org.avium.loshalshim.intent.action.CHARGING_CONTROL_CANCEL_ONCE";
    private static final String CHARGING_CONTROL_CHANNEL_ID = "LineageHealthChargingControl";

    private final ChargingControlController mChargingControlController;

    private boolean mIsDoneNotification = false;
    private boolean mIsNotificationPosted = false;

    ChargingControlNotification(Context context, ChargingControlController controller) {
        mContext = context;
        mChargingControlController = controller;

        // Get notification manager
        mNotificationManager = mContext.getSystemService(NotificationManager.class);

        // Register notification monitor
        IntentFilter notificationFilter = new IntentFilter(ACTION_CHARGING_CONTROL_CANCEL_ONCE);
        mContext.registerReceiver(new LineageHealthNotificationBroadcastReceiver(),
                notificationFilter, Context.RECEIVER_NOT_EXPORTED);
    }

    public void post(int limit, boolean done) {
        if (mIsNotificationPosted && mIsDoneNotification == done) {
            return;
        }

        if (mIsNotificationPosted) {
            cancel();
        }

        if (done) {
            postChargingDoneNotification(null, limit);
        } else {
            postChargingControlNotification(null, limit);
        }

        mIsNotificationPosted = true;
        mIsDoneNotification = done;
    }

    public void post(Long targetTime, boolean done) {
        if (mIsNotificationPosted && mIsDoneNotification == done) {
            return;
        }

        if (mIsNotificationPosted) {
            cancel();
        }

        if (done) {
            postChargingDoneNotification(targetTime, 0);
        } else {
            postChargingControlNotification(targetTime, 0);
        }

        mIsNotificationPosted = true;
        mIsDoneNotification = done;
    }

    public void cancel() {
        cancelChargingControlNotification();
        mIsNotificationPosted = false;
    }

    public boolean isPosted() {
        return mIsNotificationPosted;
    }

    public boolean isDoneNotification() {
        return mIsDoneNotification;
    }

    private void handleNotificationIntent(Intent intent) {
        if (intent != null && ACTION_CHARGING_CONTROL_CANCEL_ONCE.equals(intent.getAction())) {
            mChargingControlController.setChargingCancelledOnce();
        }
    }

    private void postChargingControlNotification(Long targetTime, int limit) {
        String title = LosHalShimResources.getString(
                mContext, "charging_control_notification_title", "Charging control");
        String message;
        if (targetTime != null) {
            message = String.format(
                    LosHalShimResources.getString(mContext,
                            "charging_control_notification_content_target",
                            "Battery will be fully charged at %1$s"),
                    msToString(mContext, targetTime));
        } else {
            message = String.format(
                    LosHalShimResources.getString(mContext,
                            "charging_control_notification_content_limit",
                            "Battery will be charged to %1$d%%"),
                    limit);
        }

        if (mNotificationManager == null) return;
        Intent mainIntent = createSettingsIntent();
        PendingIntent mainPendingIntent = PendingIntent.getActivityAsUser(mContext, 0, mainIntent,
                PendingIntent.FLAG_IMMUTABLE, null, UserHandle.CURRENT);

        Intent cancelOnceIntent = new Intent(ACTION_CHARGING_CONTROL_CANCEL_ONCE).setPackage(mContext.getPackageName());
        PendingIntent cancelPendingIntent = PendingIntent.getBroadcast(mContext, 0,
                cancelOnceIntent, PendingIntent.FLAG_IMMUTABLE);

        Icon icon = LosHalShimResources.getIcon(mContext, "ic_charging_control");
        String cancelLabel = LosHalShimResources.getString(
                mContext, "charging_control_notification_cancel_once", "Cancel");
        Notification.Builder notification =
                new Notification.Builder(mContext, CHARGING_CONTROL_CHANNEL_ID)
                        .setContentTitle(title)
                        .setContentText(message)
                        .setContentIntent(mainPendingIntent)
                        .setSmallIcon(icon)
                        .setOngoing(true)
                        .addAction(new Notification.Action.Builder(
                                icon, cancelLabel, cancelPendingIntent).build());

        createNotificationChannelIfNeeded();
        mNotificationManager.notifyAsUser(null, CHARGING_CONTROL_NOTIFICATION_ID, notification.build(), UserHandle.ALL);
    }

    private void postChargingDoneNotification(Long targetTime, int limit) {
        cancelChargingControlNotification();

        String title = LosHalShimResources.getString(
                mContext, "charging_control_notification_title", "Charging control");
        String message;
        if (targetTime != null) {
            message = LosHalShimResources.getString(mContext,
                    "charging_control_notification_content_target_reached",
                    "Battery is charged");
        } else {
            message = String.format(
                    LosHalShimResources.getString(mContext,
                            "charging_control_notification_content_limit_reached",
                            "Battery is charged to %1$d%%"),
                    limit);
        }

        if (mNotificationManager == null) return;
        Intent mainIntent = createSettingsIntent();
        PendingIntent mainPendingIntent = PendingIntent.getActivityAsUser(mContext, 0, mainIntent,
                PendingIntent.FLAG_IMMUTABLE, null, UserHandle.CURRENT);

        Icon icon = LosHalShimResources.getIcon(mContext, "ic_charging_control");
        Notification.Builder notification = new Notification.Builder(mContext,
                CHARGING_CONTROL_CHANNEL_ID)
                .setContentTitle(title)
                .setContentText(message)
                .setContentIntent(mainPendingIntent)
                .setSmallIcon(icon)
                .setOngoing(false);

        if (targetTime == null) {
            Intent cancelOnceIntent = new Intent(ACTION_CHARGING_CONTROL_CANCEL_ONCE).setPackage(mContext.getPackageName());
            PendingIntent cancelPendingIntent = PendingIntent.getBroadcast(mContext, 0,
                    cancelOnceIntent, PendingIntent.FLAG_IMMUTABLE);
            String cancelLabel = LosHalShimResources.getString(
                    mContext, "charging_control_notification_cancel_once", "Cancel");
            notification.addAction(new Notification.Action.Builder(
                    icon, cancelLabel, cancelPendingIntent).build());
        }

        createNotificationChannelIfNeeded();
        mNotificationManager.notifyAsUser(null, CHARGING_CONTROL_NOTIFICATION_ID, notification.build(), UserHandle.ALL);
    }

    private void createNotificationChannelIfNeeded() {
        String id = CHARGING_CONTROL_CHANNEL_ID;
        NotificationChannel channel = mNotificationManager.getNotificationChannel(id);
        if (channel != null) {
            return;
        }

        String name = LosHalShimResources.getString(mContext, "charging_control_notification_channel", "Charging control");
        int importance = NotificationManager.IMPORTANCE_LOW;
        NotificationChannel batteryHealthChannel = new NotificationChannel(id, name,
                importance);
        batteryHealthChannel.setBlockable(true);
        mNotificationManager.createNotificationChannel(batteryHealthChannel);
    }

    private void cancelChargingControlNotification() {
        if (mNotificationManager != null) {
            mNotificationManager.cancelAsUser(null, CHARGING_CONTROL_NOTIFICATION_ID, UserHandle.ALL);
        }
    }

    /* Notification Broadcast Receiver */
    private class LineageHealthNotificationBroadcastReceiver extends BroadcastReceiver {
        @Override
        public void onReceive(Context context, Intent intent) {
            handleNotificationIntent(intent);
        }
    }
}
