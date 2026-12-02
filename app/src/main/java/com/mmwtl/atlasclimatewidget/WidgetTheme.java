package com.mmwtl.atlasclimatewidget;

import android.content.Context;
import android.content.res.Configuration;

/**
 * Day and night colours of the widget, resolved from the active {@link AtlasTheme}.
 * Palette accents follow the theme when {@link Palette#ATLAS} or {@link Palette#SEMANTIC} (for
 * neutral controls) is active, while warm/cool semantic tones and fixed palettes keep their hues.
 */
final class WidgetTheme {
    static final WidgetTheme DAY = new WidgetTheme(AtlasTheme.ATLAS, false, AtlasTheme.ATLAS.day);
    static final WidgetTheme NIGHT = new WidgetTheme(AtlasTheme.ATLAS, true, AtlasTheme.ATLAS.night);

    /** Darkening of the accent for a lit icon straight on a day card, for 3:1 contrast. */
    private static final float DAY_ICON_SHADE = 0.18f;

    final AtlasTheme theme;
    final boolean night;
    final int card;
    /** Tiles, buttons and pills on the card. */
    final int raised;
    /** Bar tracks and unlit fan levels; white on the day card would vanish. */
    final int track;
    final int stroke;
    final int strokeAlpha;
    final int text;
    final int textSecondary;
    /** Text on a text-coloured knob or bubble. */
    final int onText;
    final int accent;
    final int softTile;
    final int softContent;
    final int onAccent;
    final int defaultOpacity;

    private WidgetTheme(AtlasTheme theme, boolean night, AtlasTheme.Palette palette) {
        this.theme = theme;
        this.night = night;
        this.card = palette.card;
        this.raised = palette.raised;
        this.track = palette.track;
        this.stroke = palette.stroke;
        this.strokeAlpha = palette.strokeAlpha;
        this.text = palette.text;
        this.textSecondary = palette.textSecondary;
        this.onText = palette.onText;
        this.accent = palette.accent;
        this.softTile = palette.softTile;
        this.softContent = palette.softContent;
        this.onAccent = palette.onAccent;
        this.defaultOpacity = palette.defaultOpacity;
    }

    static WidgetTheme from(AtlasTheme theme, boolean night) {
        AtlasTheme resolved = theme == null ? AtlasTheme.ATLAS : theme;
        if (resolved == AtlasTheme.ATLAS) {
            return night ? NIGHT : DAY;
        }
        return new WidgetTheme(resolved, night, resolved.palette(night));
    }

    static WidgetTheme from(AtlasTheme theme, boolean night, AtlasTheme.Palette palette) {
        AtlasTheme resolved = theme == null ? AtlasTheme.ATLAS : theme;
        return new WidgetTheme(resolved, night, palette != null ? palette : resolved.palette(night));
    }

    /** Theme modes of the settings: the head unit's, or always day or night. */
    static final int AUTO = 0;
    static final int FIXED_DAY = 1;
    static final int FIXED_NIGHT = 2;

    static int validMode(int mode) {
        return mode == FIXED_DAY || mode == FIXED_NIGHT ? mode : AUTO;
    }

    /**
     * The context in the theme chosen in the settings (or synced from AtlasLauncher): its
     * resources and {@link #of(Context)} are the fixed theme's, or the head unit's in {@link #AUTO}.
     */
    static Context themed(Context context) {
        int mode = LauncherThemeSync.resolveMode(context, new Prefs(context));
        if (mode == AUTO) {
            return context;
        }
        // Only the night bits are set; the rest keeps following the system.
        Configuration override = new Configuration();
        override.uiMode = mode == FIXED_NIGHT
                ? Configuration.UI_MODE_NIGHT_YES : Configuration.UI_MODE_NIGHT_NO;
        return context.createConfigurationContext(override);
    }

    /** The mode and active colour theme of the context's configuration; see {@link #themed}. */
    static WidgetTheme of(Context context) {
        Prefs prefs = new Prefs(context);
        boolean night = isNight(context.getResources().getConfiguration());
        AtlasTheme active = LauncherThemeSync.resolveTheme(context, prefs, night);
        AtlasTheme.Palette palette = LauncherThemeSync.resolvePalette(context, prefs, night);
        return from(active, night, palette);
    }

    static WidgetTheme of(Configuration configuration) {
        return isNight(configuration) ? NIGHT : DAY;
    }

    private static boolean isNight(Configuration configuration) {
        return (configuration.uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
    }

    /**
     * The theme of the widget's card: the head unit's one for a themed card, otherwise the one
     * that keeps content readable on the chosen colour.
     */
    static WidgetTheme forCard(WidgetConfig config, Context context) {
        return forCard(config, of(context));
    }

    /** @param mode the head unit's theme */
    static WidgetTheme forCard(WidgetConfig config, WidgetTheme mode) {
        return config.themedCard(mode.night)
                ? mode
                : forColor(config.cardColor(mode.night), mode.theme);
    }

    static WidgetTheme forColor(int color) {
        return forColor(color, AtlasTheme.ATLAS);
    }

    static WidgetTheme forColor(int color, AtlasTheme theme) {
        // Black and white text have equal WCAG contrast at this luminance.
        return from(theme, luminance(color) < 0.179);
    }

    /** Opaque card colour the widget draws in the head unit's theme, before its opacity. */
    static int cardColor(WidgetConfig config, WidgetTheme mode) {
        return config.themedCard(mode.night) ? mode.card : config.cardColor(mode.night);
    }

    static int cardColor(WidgetConfig config, Context context) {
        return cardColor(config, of(context));
    }

    int softTile(Palette palette, ClimateFunction.Tone tone) {
        return softTile(palette, tone, palette == Palette.SEMANTIC);
    }

    int softTile(Palette palette, ClimateFunction.Tone tone, boolean semantic) {
        if (palette.followsTheme(tone, semantic)) {
            return softTile;
        }
        return night ? palette.softTile(tone, semantic)
                : mix(0xFFFFFFFF, palette.tile(tone, this, semantic), 0.26f);
    }

    int softContent(Palette palette, ClimateFunction.Tone tone) {
        return softContent(palette, tone, palette == Palette.SEMANTIC);
    }

    int softContent(Palette palette, ClimateFunction.Tone tone, boolean semantic) {
        if (palette.followsTheme(tone, semantic)) {
            return softContent;
        }
        return night ? palette.softContent(tone, semantic)
                : mix(palette.tile(tone, this, semantic), 0xFF000000, 0.45f);
    }

    /** A lit icon without a tile under it, as in the icon tile style. */
    int litIcon(Palette palette, ClimateFunction.Tone tone) {
        return litIcon(palette, tone, palette == Palette.SEMANTIC);
    }

    int litIcon(Palette palette, ClimateFunction.Tone tone, boolean semantic) {
        int base = palette.tile(tone, this, semantic);
        return night ? base : mix(base, 0xFF000000, DAY_ICON_SHADE);
    }

    static int mix(int from, int to, float amount) {
        int color = 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            int a = (from >> shift) & 0xFF;
            int b = (to >> shift) & 0xFF;
            color |= Math.round(a + (b - a) * amount) << shift;
        }
        return color;
    }

    /** WCAG relative luminance of an RGB colour, 0 to 1. */
    static double luminance(int color) {
        return 0.2126 * linear((color >> 16) & 0xFF) + 0.7152 * linear((color >> 8) & 0xFF)
                + 0.0722 * linear(color & 0xFF);
    }

    static double contrast(int first, int second) {
        double a = luminance(first) + 0.05;
        double b = luminance(second) + 0.05;
        return Math.max(a, b) / Math.min(a, b);
    }

    private static double linear(int channel) {
        double value = channel / 255.0;
        return value <= 0.04045 ? value / 12.92 : Math.pow((value + 0.055) / 1.055, 2.4);
    }
}
