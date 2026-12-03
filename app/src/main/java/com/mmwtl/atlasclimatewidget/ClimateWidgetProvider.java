package com.mmwtl.atlasclimatewidget;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.os.Bundle;
import android.os.SystemClock;

/** Launcher entry point; the drawing and bridge work live in {@link ClimateService}. */
public final class ClimateWidgetProvider extends AppWidgetProvider {
    static final String OPTION_RESTORED_FROM_ID = "atlas_restored_from_id";

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] widgetIds) {
        AppLog.startup("APPWIDGET_UPDATE");
        if (widgetIds != null) {
            Prefs prefs = new Prefs(context);
            for (int widgetId : widgetIds) {
                restoreReboundWidget(prefs, manager.getAppWidgetOptions(widgetId), widgetId);
            }
        }
        draw(context, manager, widgetIds);
        ClimateService.start(context, ClimateService.ACTION_REFRESH);
    }

    /** Draws the widgets with the values known so far, before the service starts. */
    static void draw(Context context, AppWidgetManager manager, int[] widgetIds) {
        Prefs prefs = new Prefs(context);
        ClimateState state = ClimateService.STORE.snapshot(SystemClock.elapsedRealtime());
        for (int widgetId : widgetIds) {
            ClimateService.update(context, manager, prefs, state, widgetId);
        }
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager,
            int widgetId, Bundle options) {
        Prefs prefs = new Prefs(context);
        restoreReboundWidget(prefs, options, widgetId);
        ClimateService.update(context, manager, prefs,
                ClimateService.STORE.snapshot(SystemClock.elapsedRealtime()), widgetId);
    }

    @Override
    public void onDeleted(Context context, int[] widgetIds) {
        Prefs prefs = new Prefs(context);
        for (int widgetId : widgetIds) {
            prefs.archiveWidget(widgetId);
            ClimateService.forget(widgetId);
        }
    }

    @Override
    public void onRestored(Context context, int[] oldWidgetIds, int[] newWidgetIds) {
        Prefs prefs = new Prefs(context);
        for (int index = 0; index < oldWidgetIds.length && index < newWidgetIds.length; index++) {
            prefs.restoreWidget(oldWidgetIds[index], newWidgetIds[index]);
        }
    }

    private static void restoreReboundWidget(Prefs prefs, Bundle options, int widgetId) {
        if (options == null || widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            return;
        }
        int oldId = options.getInt(OPTION_RESTORED_FROM_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
        if (oldId != AppWidgetManager.INVALID_APPWIDGET_ID && oldId != widgetId) {
            prefs.restoreWidget(oldId, widgetId);
        }
    }
}
