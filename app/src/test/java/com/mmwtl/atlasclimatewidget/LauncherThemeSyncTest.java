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

    @Test public void v3BroadcastAppliesCustomPaletteTokensEvenForUnknownThemeId() {
        Context context = RuntimeEnvironment.getApplication();
        Prefs prefs = new Prefs(context);
        prefs.setThemeSyncLauncher(true);
        prefs.setSyncOpacity(true);
        Intent intent = new Intent(LauncherThemeSync.ACTION_THEME_CHANGED)
                .putExtra("version", 3)
                .putExtra("theme_id", "future_custom")
                .putExtra("theme_id_day", "future_custom")
                .putExtra("theme_id_night", "future_custom")
                .putExtra("theme_mode", WidgetTheme.AUTO)
                .putExtra("widget_opacity", -1)
                .putExtra("widget_opacity_day", -1)
                .putExtra("widget_opacity_night", -1)
                .putExtra("is_night", true)
                .putExtra("effective_opacity", 77)
                .putExtra("color_surface", 0xFF102030)
                .putExtra("color_surface_raised", 0xFF203040)
                .putExtra("color_tile_off", 0xFF182838)
                .putExtra("color_stroke", 0x80AABBCC)
                .putExtra("color_text_primary", 0xFFF0F4F8)
                .putExtra("color_text_secondary", 0xFFA0B0C0)
                .putExtra("color_accent", 0xFF3399FF)
                .putExtra("color_soft_tile", 0xFF1A334D)
                .putExtra("color_soft_content", 0xFF99CCFF)
                .putExtra("color_on_accent", 0xFFFFFFFF);
        assertTrue(LauncherThemeSync.onBroadcast(context, intent));

        AtlasTheme.Palette resolved = LauncherThemeSync.resolvePalette(context, prefs, true);
        assertEquals(0xFF102030, resolved.card);
        assertEquals(0xFF203040, resolved.raised);
        assertEquals(0xFFAABBCC, resolved.stroke);
        assertEquals(0x80, resolved.strokeAlpha);
        assertEquals(0xFF3399FF, resolved.accent);
        assertEquals(77, LauncherThemeSync.resolveOpacity(context, prefs, new WidgetConfig(), true));
    }
}
