package com.mmwtl.atlasclimatewidget;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;

/** Receives theme change notifications from AtlasLauncher and refreshes widgets/overlay. */
public final class ThemeSyncReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !LauncherThemeSync.ACTION_THEME_CHANGED.equals(intent.getAction())) {
            return;
        }
        LauncherThemeSync.onBroadcast(context, intent);
        Prefs prefs = new Prefs(context);
        if (!prefs.themeSyncLauncher()) {
            return;
        }
        if (ClimateService.isRunning() || (!prefs.isWidgetMode() && prefs.overlayEnabled())) {
            ClimateService.start(context, ClimateService.ACTION_RENDER);
        } else {
            int[] ids = ClimateService.widgetIds(context);
            if (ids.length > 0) {
                ClimateWidgetProvider.draw(context,
                        android.appwidget.AppWidgetManager.getInstance(context), ids);
            }
        }
    }
}
