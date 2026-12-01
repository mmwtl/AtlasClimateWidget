package com.mmwtl.atlasclimatewidget;

/**
 * Shared colour themes synchronised with AtlasLauncher (or selected locally in widget settings).
 */
enum AtlasTheme {
    ATLAS("atlas", R.string.color_theme_atlas, R.string.color_theme_atlas_desc,
            new Palette(0xFFEDEEF0, 0xFFFFFFFF, 0xFFC8CBCF, 0xFFD4D7DC, 0,
                    0xFF202124, 0xFF5F6368, 0xFFFFFFFF, 0xFF5F7C89,
                    0xFFD7E1E6, 0xFF38515D, 0xFFFFFFFF, 100),
            new Palette(0xFF232528, 0xFF404347, 0xFF404347, 0xFF363B40, 0,
                    0xFFF1F2F4, 0xFFC4C7CA, 0xFF232528, 0xFF7893A0,
                    0xFF34414A, 0xFFB9CCD6, 0xFFFAFCFF, 100)),
    COBALT("cobalt", R.string.color_theme_cobalt, R.string.color_theme_cobalt_desc,
            new Palette(0xFFEEF2F7, 0xFFFFFFFF, 0xFFC8D2E0, 0xFFCBD6E6, 140,
                    0xFF141B26, 0xFF526075, 0xFFFFFFFF, 0xFF1D6FE2,
                    0xFFD6E6FC, 0xFF134691, 0xFFFFFFFF, 100),
            new Palette(0xFF12161F, 0xFF212938, 0xFF212938, 0xFF2D3A50, 110,
                    0xFFF2F5FA, 0xFF98A6BC, 0xFF12161F, 0xFF3B82F6,
                    0xFF1B3154, 0xFFA6C8FF, 0xFFFFFFFF, 100)),
    AMBER("amber", R.string.color_theme_amber, R.string.color_theme_amber_desc,
            new Palette(0xFFF2EEE9, 0xFFFFFFFF, 0xFFD2C9BE, 0xFFD4C9BD, 140,
                    0xFF211C18, 0xFF665B51, 0xFFFFFFFF, 0xFFB8691E,
                    0xFFF4DFC6, 0xFF733E0E, 0xFFFFFFFF, 100),
            new Palette(0xFF1A1715, 0xFF2E2925, 0xFF2E2925, 0xFF423932, 110,
                    0xFFF5F0EB, 0xFFB5A99E, 0xFF1A1715, 0xFFD98A3C,
                    0xFF45301C, 0xFFFFC994, 0xFF160F08, 100)),
    TITANIUM("titanium", R.string.color_theme_titanium, R.string.color_theme_titanium_desc,
            new Palette(0xFFEFEFF2, 0xFFFFFFFF, 0xFFCACAD1, 0xFFCFCFD6, 140,
                    0xFF18181B, 0xFF5C5C66, 0xFFFFFFFF, 0xFF222226,
                    0xFFD9D9E0, 0xFF18181B, 0xFFFFFFFF, 100),
            new Palette(0xFF151517, 0xFF2A2A2E, 0xFF2A2A2E, 0xFF3A3A40, 110,
                    0xFFF5F5F7, 0xFFA1A1A8, 0xFF151517, 0xFFEBEBF0,
                    0xFF38383E, 0xFFF5F5F7, 0xFF111113, 100)),
    TEAL("teal", R.string.color_theme_teal, R.string.color_theme_teal_desc,
            new Palette(0xFFEBF2F1, 0xFFFFFFFF, 0xFFC2D4D1, 0xFFC4D7D4, 140,
                    0xFF132120, 0xFF4E6664, 0xFFFFFFFF, 0xFF14857A,
                    0xFFCDEBE7, 0xFF0C524B, 0xFFFFFFFF, 100),
            new Palette(0xFF121A1A, 0xFF212F2F, 0xFF212F2F, 0xFF2D4242, 110,
                    0xFFEFF6F5, 0xFF9AB3B1, 0xFF121A1A, 0xFF26A69A,
                    0xFF183B38, 0xFF7CE3D8, 0xFF061816, 100)),
    CHAMPAGNE("champagne", R.string.color_theme_champagne, R.string.color_theme_champagne_desc,
            new Palette(0xFFF1EFEA, 0xFFFFFFFF, 0xFFCFCAC0, 0xFFD2CCC0, 140,
                    0xFF1F1D1A, 0xFF625D54, 0xFFFFFFFF, 0xFF96753B,
                    0xFFECE2CE, 0xFF5B451F, 0xFFFFFFFF, 100),
            new Palette(0xFF161617, 0xFF282724, 0xFF282724, 0xFF3D3A33, 110,
                    0xFFF4F2EE, 0xFFAEA99F, 0xFF161617, 0xFFC9A96E,
                    0xFF3B3325, 0xFFEAD5AA, 0xFF16120B, 100)),
    GLASS("glass", R.string.color_theme_glass, R.string.color_theme_glass_desc,
            new Palette(0xFFF4F7FB, 0xFFFFFFFF, 0xFFC7D3E3, 0xFFFFFFFF, 195,
                    0xFF161B22, 0xFF4B5563, 0xFFFFFFFF, 0xFF2563EB,
                    0xFFD6E4FF, 0xFF163C99, 0xFFFFFFFF, 65),
            new Palette(0xFF12161F, 0xFF283244, 0xFF283244, 0xFF667C99, 150,
                    0xFFF5F7FA, 0xFFB6C0CE, 0xFF12161F, 0xFF56A8FF,
                    0xFF1D3759, 0xFFB5D7FF, 0xFF09131F, 60)),
    CRIMSON("crimson", R.string.color_theme_crimson, R.string.color_theme_crimson_desc,
            new Palette(0xFFF2EEEE, 0xFFFFFFFF, 0xFFD4C6C6, 0xFFD9CACA, 140,
                    0xFF211719, 0xFF634F53, 0xFFFFFFFF, 0xFFB82942,
                    0xFFF7D9DF, 0xFF7D1629, 0xFFFFFFFF, 100),
            new Palette(0xFF100E11, 0xFF221C20, 0xFF221C20, 0xFF3A2C32, 115,
                    0xFFF3ECEE, 0xFFB3A2A7, 0xFF100E11, 0xFFD9415A,
                    0xFF3E1C25, 0xFFFFB8C4, 0xFFFFFFFF, 100)),
    EMERALD("emerald", R.string.color_theme_emerald, R.string.color_theme_emerald_desc,
            new Palette(0xFFEDF3F0, 0xFFFFFFFF, 0xFFC5D8CF, 0xFFC5D9CF, 140,
                    0xFF14211B, 0xFF4B6358, 0xFFFFFFFF, 0xFF147D52,
                    0xFFCFECE0, 0xFF0B4F33, 0xFFFFFFFF, 100),
            new Palette(0xFF101815, 0xFF1E2D27, 0xFF1E2D27, 0xFF2B4239, 110,
                    0xFFEEF5F2, 0xFF9AB3A8, 0xFF101815, 0xFF28B478,
                    0xFF183B2C, 0xFF8CE8BE, 0xFF071A11, 100)),
    INDIGO("indigo", R.string.color_theme_indigo, R.string.color_theme_indigo_desc,
            new Palette(0xFFF0EFF7, 0xFFFFFFFF, 0xFFCECCE3, 0xFFCECCE6, 140,
                    0xFF1A1826, 0xFF575370, 0xFFFFFFFF, 0xFF5A4BC4,
                    0xFFDDD9FA, 0xFF332682, 0xFFFFFFFF, 100),
            new Palette(0xFF14131F, 0xFF242236, 0xFF242236, 0xFF363352, 115,
                    0xFFF1F0FA, 0xFFA4A0BD, 0xFF14131F, 0xFF7666ED,
                    0xFF2A2454, 0xFFC8C0FF, 0xFFFFFFFF, 100)),
    SAND("sand", R.string.color_theme_sand, R.string.color_theme_sand_desc,
            new Palette(0xFFF4EFE6, 0xFFFFFDF9, 0xFFD6C9B8, 0xFFD8CCB9, 145,
                    0xFF241E18, 0xFF695D50, 0xFFFFFFFF, 0xFFB85437,
                    0xFFF6DDD3, 0xFF752D18, 0xFFFFFFFF, 100),
            new Palette(0xFF1B1614, 0xFF2F2723, 0xFF2F2723, 0xFF453933, 115,
                    0xFFF5EFE9, 0xFFB8ABA0, 0xFF1B1614, 0xFFDE7859,
                    0xFF452920, 0xFFFFC4B0, 0xFF1A0E0A, 100)),
    STEALTH("stealth", R.string.color_theme_stealth, R.string.color_theme_stealth_desc,
            new Palette(0xFFEBEDF0, 0xFFFAFBFC, 0xFFC5CBD3, 0xFFC8CED6, 140,
                    0xFF14171C, 0xFF535B66, 0xFFFFFFFF, 0xFF3A4452,
                    0xFFD8DEE6, 0xFF1D242E, 0xFFFFFFFF, 100),
            new Palette(0xFF060709, 0xFF14171C, 0xFF181C22, 0xFF272D36, 135,
                    0xFFD5DAE0, 0xFF8892A0, 0xFF060709, 0xFF8F9FB3,
                    0xFF1A2029, 0xFFC2CDD9, 0xFF07090C, 100));

    static final class Palette {
        final int card;
        final int raised;
        final int track;
        final int stroke;
        final int strokeAlpha;
        final int text;
        final int textSecondary;
        final int onText;
        final int accent;
        final int softTile;
        final int softContent;
        final int onAccent;
        final int defaultOpacity;

        Palette(int card, int raised, int track, int stroke, int strokeAlpha,
                int text, int textSecondary, int onText, int accent,
                int softTile, int softContent, int onAccent, int defaultOpacity) {
            this.card = card;
            this.raised = raised;
            this.track = track;
            this.stroke = stroke;
            this.strokeAlpha = strokeAlpha;
            this.text = text;
            this.textSecondary = textSecondary;
            this.onText = onText;
            this.accent = accent;
            this.softTile = softTile;
            this.softContent = softContent;
            this.onAccent = onAccent;
            this.defaultOpacity = defaultOpacity;
        }
    }

    final String id;
    final int titleRes;
    final int subtitleRes;
    final Palette day;
    final Palette night;

    AtlasTheme(String id, int titleRes, int subtitleRes, Palette day, Palette night) {
        this.id = id;
        this.titleRes = titleRes;
        this.subtitleRes = subtitleRes;
        this.day = day;
        this.night = night;
    }

    Palette palette(boolean night) {
        return night ? this.night : day;
    }

    static AtlasTheme fromId(String id) {
        if (id != null) {
            for (AtlasTheme theme : values()) {
                if (theme.id.equals(id)) {
                    return theme;
                }
            }
        }
        return ATLAS;
    }
}
