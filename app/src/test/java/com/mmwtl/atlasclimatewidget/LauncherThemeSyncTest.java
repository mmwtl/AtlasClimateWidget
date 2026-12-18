package com.mmwtl.atlasclimatewidget;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowContentResolver;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30)
public final class LauncherThemeSyncTest {
    private static final String[] COLUMNS = {
            "version", "theme_id", "theme_id_day", "theme_id_night", "theme_mode",
            "widget_opacity", "widget_opacity_day", "widget_opacity_night",
            "effective_opacity", "color_surface", "color_surface_raised", "color_tile_off",
            "color_stroke", "color_text_primary", "color_text_secondary", "color_accent",
            "color_soft_tile", "color_soft_content", "color_on_accent"
    };

    @Test public void separateDayAndNightThemesAndOpacitiesSyncFromProviderAndIgnoreSpoofedExtras() {
        Context context = RuntimeEnvironment.getApplication();
        Prefs prefs = new Prefs(context);
        prefs.setThemeSyncLauncher(true);
        prefs.setSyncOpacity(true);

        FakeThemeProvider provider = new FakeThemeProvider();
        provider.setRow("current", new Object[]{
                3, "glass", "titanium", "glass", WidgetTheme.AUTO, 60, 95, 60,
                60, AtlasTheme.GLASS.night.card, AtlasTheme.GLASS.night.raised,
                AtlasTheme.GLASS.night.track, 0x96667C99, AtlasTheme.GLASS.night.text,
                AtlasTheme.GLASS.night.textSecondary, AtlasTheme.GLASS.night.accent,
                AtlasTheme.GLASS.night.softTile, AtlasTheme.GLASS.night.softContent,
                AtlasTheme.GLASS.night.onAccent
        });
        provider.setRow("day", new Object[]{
                3, "titanium", "titanium", "glass", WidgetTheme.AUTO, 95, 95, 60,
                95, AtlasTheme.TITANIUM.day.card, AtlasTheme.TITANIUM.day.raised,
                AtlasTheme.TITANIUM.day.track, 0x8CCFCFD6, AtlasTheme.TITANIUM.day.text,
                AtlasTheme.TITANIUM.day.textSecondary, AtlasTheme.TITANIUM.day.accent,
                AtlasTheme.TITANIUM.day.softTile, AtlasTheme.TITANIUM.day.softContent,
                AtlasTheme.TITANIUM.day.onAccent
        });
        provider.setRow("night", new Object[]{
                3, "glass", "titanium", "glass", WidgetTheme.AUTO, 60, 95, 60,
                60, AtlasTheme.GLASS.night.card, AtlasTheme.GLASS.night.raised,
                AtlasTheme.GLASS.night.track, 0x96667C99, AtlasTheme.GLASS.night.text,
                AtlasTheme.GLASS.night.textSecondary, AtlasTheme.GLASS.night.accent,
                AtlasTheme.GLASS.night.softTile, AtlasTheme.GLASS.night.softContent,
                AtlasTheme.GLASS.night.onAccent
        });
        ShadowContentResolver.registerProviderInternal(LauncherThemeSync.AUTHORITY, provider);

        Intent spoofed = new Intent(LauncherThemeSync.ACTION_THEME_CHANGED)
                .putExtra("version", 3)
                .putExtra("theme_id", "crimson")
                .putExtra("color_surface", 0xFFFF0000)
                .putExtra("widget_opacity", 10);
        assertTrue(LauncherThemeSync.onBroadcast(context, spoofed));
        assertEquals(AtlasTheme.TITANIUM, LauncherThemeSync.resolveTheme(context, prefs, false));
        assertEquals(AtlasTheme.GLASS, LauncherThemeSync.resolveTheme(context, prefs, true));
        WidgetConfig config = new WidgetConfig();
        assertEquals(95, LauncherThemeSync.resolveOpacity(context, prefs, config, false));
        assertEquals(60, LauncherThemeSync.resolveOpacity(context, prefs, config, true));
        WidgetConfig panel = prefs.widget(Prefs.PANEL_ID);
        panel.cardOpacityPercent = 85;
        assertEquals(85, LauncherThemeSync.resolveOpacity(context, prefs, panel.copy(), true));

        prefs.setThemeSyncLauncher(false);
        prefs.setColorThemeSeparateDayNight(true, true);
        prefs.setColorTheme(AtlasTheme.AMBER, false);
        prefs.setColorTheme(AtlasTheme.COBALT, true);
        assertEquals(AtlasTheme.AMBER, LauncherThemeSync.resolveTheme(context, prefs, false));
        assertEquals(AtlasTheme.COBALT, LauncherThemeSync.resolveTheme(context, prefs, true));
    }

    @Test public void v3ProviderAppliesCustomPaletteTokensEvenForUnknownThemeId() {
        Context context = RuntimeEnvironment.getApplication();
        Prefs prefs = new Prefs(context);
        prefs.setThemeSyncLauncher(true);
        prefs.setSyncOpacity(true);

        FakeThemeProvider provider = new FakeThemeProvider();
        Object[] customNight = new Object[]{
                3, "future_custom", "future_custom", "future_custom", WidgetTheme.AUTO,
                -1, -1, -1, 77, 0xFF102030, 0xFF203040, 0xFF182838, 0x80AABBCC,
                0xFFF0F4F8, 0xFFA0B0C0, 0xFF3399FF, 0xFF1A334D, 0xFF99CCFF, 0xFFFFFFFF
        };
        provider.setRow("current", customNight);
        provider.setRow("day", customNight);
        provider.setRow("night", customNight);
        ShadowContentResolver.registerProviderInternal(LauncherThemeSync.AUTHORITY, provider);

        assertTrue(LauncherThemeSync.onBroadcast(context,
                new Intent(LauncherThemeSync.ACTION_THEME_CHANGED)));

        AtlasTheme.Palette resolved = LauncherThemeSync.resolvePalette(context, prefs, true);
        assertEquals(0xFF102030, resolved.card);
        assertEquals(0xFF203040, resolved.raised);
        assertEquals(0xFFAABBCC, resolved.stroke);
        assertEquals(0x80, resolved.strokeAlpha);
        assertEquals(0xFF3399FF, resolved.accent);
        assertEquals(77, LauncherThemeSync.resolveOpacity(context, prefs, new WidgetConfig(), true));
    }

    private static final class FakeThemeProvider extends ContentProvider {
        private final java.util.Map<String, Object[]> rows = new java.util.HashMap<>();

        void setRow(String path, Object[] row) {
            rows.put(path, row);
        }

        @Override public boolean onCreate() {
            return true;
        }

        @Override public Cursor query(Uri uri, String[] projection, String selection,
                String[] selectionArgs, String sortOrder) {
            Object[] row = rows.get(uri.getLastPathSegment());
            if (row == null) return null;
            MatrixCursor cursor = new MatrixCursor(COLUMNS, 1);
            cursor.addRow(row);
            return cursor;
        }

        @Override public String getType(Uri uri) {
            return null;
        }

        @Override public Uri insert(Uri uri, ContentValues values) {
            return null;
        }

        @Override public int delete(Uri uri, String selection, String[] selectionArgs) {
            return 0;
        }

        @Override public int update(Uri uri, ContentValues values, String selection,
                String[] selectionArgs) {
            return 0;
        }
    }
}
