package com.mmwtl.atlasclimatewidget;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.Intent;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30)
public final class LauncherThemeSyncTest {
    @Test public void separateDayAndNightThemesAndOpacitiesSyncCorrectly() {
        Context context = RuntimeEnvironment.getApplication();
        Prefs prefs = new Prefs(context);
        prefs.setThemeSyncLauncher(true);
        prefs.setSyncOpacity(true);
        Intent intent = new Intent(LauncherThemeSync.ACTION_THEME_CHANGED)
                .putExtra("theme_id", "glass")
                .putExtra("theme_id_day", "titanium")
                .putExtra("theme_id_night", "glass")
                .putExtra("theme_mode", WidgetTheme.AUTO)
                .putExtra("widget_opacity", 60)
                .putExtra("widget_opacity_day", 95)
                .putExtra("widget_opacity_night", 60);
        assertTrue(LauncherThemeSync.onBroadcast(context, intent));
        assertEquals(AtlasTheme.TITANIUM, LauncherThemeSync.resolveTheme(context, prefs, false));
        assertEquals(AtlasTheme.GLASS, LauncherThemeSync.resolveTheme(context, prefs, true));
        WidgetConfig config = new WidgetConfig();
        assertEquals(95, LauncherThemeSync.resolveOpacity(context, prefs, config, false));
        assertEquals(60, LauncherThemeSync.resolveOpacity(context, prefs, config, true));

        prefs.setThemeSyncLauncher(false);
        prefs.setColorThemeSeparateDayNight(true, true);
        prefs.setColorTheme(AtlasTheme.AMBER, false);
        prefs.setColorTheme(AtlasTheme.COBALT, true);
        assertEquals(AtlasTheme.AMBER, LauncherThemeSync.resolveTheme(context, prefs, false));
        assertEquals(AtlasTheme.COBALT, LauncherThemeSync.resolveTheme(context, prefs, true));
    }
}
