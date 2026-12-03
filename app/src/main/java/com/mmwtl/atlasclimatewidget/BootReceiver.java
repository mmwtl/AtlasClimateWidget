package com.mmwtl.atlasclimatewidget;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.UserManager;

/**
 * Restores the bridge subscription after boot or an app update when widgets are placed.
 *
 * <p>The launcher shows the loading layout until the provider pushes views, and the system
 * wakes the provider well after the launcher is up. {@code LOCKED_BOOT_COMPLETED} comes first,
 * so the widgets are drawn right away and fill in once GInputBridge answers.
 */
public final class BootReceiver extends BroadcastReceiver {
    private static final String RECOVERY_CHANNEL_ID = "atlas_climate_widget_recovery";
    private static final int RECOVERY_NOTIFICATION_ID = 2309;
    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent == null ? null : intent.getAction();
        boolean boot = Intent.ACTION_LOCKED_BOOT_COMPLETED.equals(action)
                || Intent.ACTION_BOOT_COMPLETED.equals(action)
                || "android.intent.action.QUICKBOOT_POWERON".equals(action)
                || Intent.ACTION_USER_UNLOCKED.equals(action);
        boolean replaced = Intent.ACTION_MY_PACKAGE_REPLACED.equals(action);
        if (!boot && !replaced) {
            return;
        }
        // Settings live in credential storage; a locked user gets BOOT_COMPLETED later.
        UserManager users = context.getSystemService(UserManager.class);
        if (users != null && !users.isUserUnlocked()) {
            return;
        }
        int[] widgetIds = ClimateService.widgetIds(context);
        Prefs prefs = new Prefs(context);
        if (prefs.isWidgetMode()) {
            if (widgetIds.length == 0) {
                return;
            }
            AppLog.startup(action);
            ClimateWidgetProvider.draw(context, AppWidgetManager.getInstance(context), widgetIds);
            ClimateService.start(context, ClimateService.ACTION_REFRESH);
            return;
        }
        boolean autoStart = prefs.overlayAutoStart();
        boolean shouldStart = replaced ? (prefs.overlayEnabled() || autoStart) : autoStart;
        if (!shouldStart) {
            if (boot) {
                prefs.setOverlayEnabled(false);
            }
            return;
        }
        if (!ClimateOverlay.hasPermissions(context)) {
            if (!AccessibilityWindowState.isEnabled(context)) {
                notifyAccessibilityDisabled(context);
            }
            return;
        }
        clearRecoveryNotification(context);
        prefs.setOverlayEnabled(true);
        AppLog.startup(action);
        ClimateWidgetProvider.draw(context, AppWidgetManager.getInstance(context), widgetIds);
        ClimateService.start(context, ClimateService.ACTION_REFRESH);
    }

    static void notifyAccessibilityDisabled(Context context) {
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager == null) {
            return;
        }
        try {
            NotificationChannel channel = new NotificationChannel(
                    RECOVERY_CHANNEL_ID,
                    context.getString(R.string.app_name),
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            manager.createNotificationChannel(channel);
            PendingIntent open = PendingIntent.getActivity(
                    context,
                    RECOVERY_NOTIFICATION_ID,
                    new Intent(context, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );
            String message = "Оверлей не запущен: включите или перевключите службу спецвозможностей";
            Notification notification = new Notification.Builder(context, RECOVERY_CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_notification)
                    .setContentTitle(context.getString(R.string.app_name))
                    .setContentText(message)
                    .setStyle(new Notification.BigTextStyle().bigText(message))
                    .setContentIntent(open)
                    .setAutoCancel(true)
                    .build();
            manager.notify(RECOVERY_NOTIFICATION_ID, notification);
        } catch (RuntimeException error) {
            AppLog.warn("Cannot post accessibility recovery notification", error);
        }
    }

    static void clearRecoveryNotification(Context context) {
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager != null) {
            manager.cancel(RECOVERY_NOTIFICATION_ID);
        }
    }
}
