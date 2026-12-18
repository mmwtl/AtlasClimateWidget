package com.mmwtl.atlasclimatewidget;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Global preferences and the per-widget layouts. */
final class Prefs {
    static final String NAME = "climate_widget";
    static final String KEY_CAR_MODEL = "car_model";
    static final String KEY_TEMP_STEP_TENTHS = "temp_step_tenths";
    static final String KEY_LEVELS_FROM_MAX = "levels_from_max";
    static final String KEY_KEPT_WHEN_OFF = "kept_when_off";
    static final String KEY_THEME_MODE = "theme_mode";
    static final String KEY_THEME_SYNC_LAUNCHER = "theme_sync_launcher";
    static final String KEY_COLOR_THEME = "color_theme";
    static final String KEY_COLOR_THEME_SEPARATE = "color_theme_separate_day_night";
    static final String KEY_COLOR_THEME_DAY = "color_theme_day";
    static final String KEY_COLOR_THEME_NIGHT = "color_theme_night";
    static final String KEY_SYNC_OPACITY = "theme_sync_opacity";
    private static final String KEY_LAUNCHER_SYNC_PRESENT = "launcher_sync_present";
    private static final String KEY_LAUNCHER_SYNC_THEME = "launcher_sync_theme";
    private static final String KEY_LAUNCHER_SYNC_THEME_DAY = "launcher_sync_theme_day";
    private static final String KEY_LAUNCHER_SYNC_THEME_NIGHT = "launcher_sync_theme_night";
    private static final String KEY_LAUNCHER_SYNC_MODE = "launcher_sync_mode";
    private static final String KEY_LAUNCHER_SYNC_OPACITY = "launcher_sync_opacity";
    private static final String KEY_LAUNCHER_SYNC_OPACITY_DAY = "launcher_sync_opacity_day";
    private static final String KEY_LAUNCHER_SYNC_OPACITY_NIGHT = "launcher_sync_opacity_night";
    private static final String KEY_LAUNCHER_SYNC_PALETTE_DAY = "launcher_sync_palette_day";
    private static final String KEY_LAUNCHER_SYNC_PALETTE_NIGHT = "launcher_sync_palette_night";
    static final String KEY_DIRECT_CAR = "direct_car";
    static final String KEY_UI_SCALE_TENTHS = "ui_scale_tenths";
    static final String KEY_TEMPLATE = "widget_template";
    static final String KEY_FAN_PRESETS = "fan_presets";
    static final String KEY_FUEL_CUSTOM_FORMULA = "fuel_custom_formula";
    static final String KEY_FUEL_MULTIPLIER = "fuel_multiplier";
    static final String KEY_FUEL_OFFSET = "fuel_offset";
    static final String KEY_WIDGET_PREFIX = "widget_config_";
    static final String KEY_PANEL_WIDTH = "panel_width_percent";
    static final String KEY_PANEL_BOTTOM = "panel_bottom";
    static final String KEY_PANEL_ANDROID_INSET = "panel_custom_nav";
    static final String KEY_PANEL_DIM = "panel_dim";
    static final String KEY_PANEL_OPACITY = "panel_opacity";
    static final String KEY_PANEL_OFFSET = "panel_offset";
    static final String KEY_PANEL_CLOSE = "panel_close_seconds";
    static final String KEY_PANEL_STEERING = "panel_steering_enabled";
    // Keep the stored choice from the double-outline switch.
    static final String KEY_PANEL_SHOW_OUTLINE = "panel_double_outline";

    static final String KEY_DISPLAY_MODE = "overlay_mode";
    static final String KEY_OVERLAY_ENABLED = "overlay_enabled";
    static final String KEY_OVERLAY_AUTO_START = "overlay_auto_start";
    static final String KEY_OVERLAY_DRAG_HANDLE = "overlay_drag_handle";
    private static final String KEY_OVERLAY_WIDTH_PERCENT = "overlay_width_percent";
    private static final String KEY_OVERLAY_HEIGHT_PERCENT = "overlay_height_percent";
    static final String KEY_OVERLAY_WIDTH_PX = "overlay_width_px";
    static final String KEY_OVERLAY_HEIGHT_PX = "overlay_height_px";
    static final String KEY_OVERLAY_CORNER = "overlay_corner";
    static final String KEY_OVERLAY_X = "overlay_offset_x_dp";
    static final String KEY_OVERLAY_Y = "overlay_offset_y_dp";
    static final String KEY_OVERLAY_X_PX = "overlay_offset_x_px";
    static final String KEY_OVERLAY_Y_PX = "overlay_offset_y_px";
    static final String KEY_FREEFORM_HIDE_THRESHOLD = "overlay_hide_threshold";
    static final String KEY_SHOW_ONLY_IN_APP_LIST = "overlay_app_list_only";
    static final int OVERLAY_ID = -3;
    static final int OVERLAY_MIN_WIDTH_PX = 160;
    static final int OVERLAY_MIN_HEIGHT_PX = 100;
    static final int OVERLAY_OFFSET_MAX_DP = 1000;
    static final int OVERLAY_OFFSET_UNSET = -1;
    // The portrait OneOS climate dock occupies 124 dp and reports no window insets.
    static final int OVERLAY_BOTTOM_OFFSET_DP = 124;

    /**
     * Layout slot of the climate window ({@link ClimatePanelActivity}). Widget ids are never
     * negative and the template is {@code INVALID_APPWIDGET_ID} (0), so the window's layout is
     * kept beside the widgets' without clashing with either.
     */
    static final int PANEL_ID = -2;
    static final int PANEL_WIDTH_MIN = 50;
    static final int PANEL_WIDTH_MAX = 100;
    static final int PANEL_WIDTH_DEFAULT = 92;
    boolean panelAndroidInset() {
        return preferences.getBoolean(KEY_PANEL_ANDROID_INSET, false);
    }

    void setPanelAndroidInset(boolean value) {
        preferences.edit().putBoolean(KEY_PANEL_ANDROID_INSET, value).apply();
    }

    int panelOffsetDp() {
        return clampPanelOffsetDp(preferences.getInt(KEY_PANEL_OFFSET, 0));
    }

    void setPanelOffsetDp(int value) {
        preferences.edit().putInt(KEY_PANEL_OFFSET, clampPanelOffsetDp(value)).apply();
    }

    static int clampPanelOffsetDp(int value) {
        return Math.max(0, Math.min(240, value));
    }

    int panelOpacityPercent() {
        return clampPanelOpacityPercent(preferences.getInt(KEY_PANEL_OPACITY, 100));
    }

    void setPanelOpacityPercent(int value) {
        preferences.edit().putInt(KEY_PANEL_OPACITY, clampPanelOpacityPercent(value)).apply();
    }

    static int clampPanelOpacityPercent(int value) {
        return Math.max(20, Math.min(100, value));
    }

    int panelDimPercent() {
        return clampPanelDimPercent(preferences.getInt(KEY_PANEL_DIM, 50));
    }

    void setPanelDimPercent(int value) {
        preferences.edit().putInt(KEY_PANEL_DIM, clampPanelDimPercent(value)).apply();
    }

    static int clampPanelDimPercent(int value) {
        return Math.max(0, Math.min(100, value));
    }

    /** Seconds without a touch before the window closes; 0 keeps it open. */
    static final int PANEL_CLOSE_MAX = 60;
    static final int PANEL_CLOSE_DEFAULT = 15;

    private final SharedPreferences preferences;

    Prefs(Context context) {
        preferences = context.getApplicationContext()
                .getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    SharedPreferences raw() {
        return preferences;
    }

    CarModel carModel() {
        return CarModel.fromName(preferences.getString(KEY_CAR_MODEL, CarModel.ATLAS.name()));
    }

    void setCarModel(CarModel model) {
        preferences.edit().putString(KEY_CAR_MODEL, model.name()).apply();
    }

    float temperatureStep() {
        return preferences.getInt(KEY_TEMP_STEP_TENTHS, 5) >= 10 ? 1f : Hvac.TEMP_STEP;
    }

    void setTemperatureStep(float step) {
        preferences.edit().putInt(KEY_TEMP_STEP_TENTHS, step >= 1f ? 10 : 5).apply();
    }

    boolean levelsFromMax() {
        return preferences.getBoolean(KEY_LEVELS_FROM_MAX, false);
    }

    void setLevelsFromMax(boolean value) {
        preferences.edit().putBoolean(KEY_LEVELS_FROM_MAX, value).apply();
    }

    boolean keptWhenOff() {
        return preferences.getBoolean(KEY_KEPT_WHEN_OFF, false);
    }

    void setKeptWhenOff(boolean value) {
        preferences.edit().putBoolean(KEY_KEPT_WHEN_OFF, value).apply();
    }

    /** {@link WidgetTheme#AUTO}, {@link WidgetTheme#FIXED_DAY} or {@link WidgetTheme#FIXED_NIGHT}. */
    int themeMode() {
        return WidgetTheme.validMode(preferences.getInt(KEY_THEME_MODE, WidgetTheme.AUTO));
    }

    void setThemeMode(int value) {
        preferences.edit().putInt(KEY_THEME_MODE, WidgetTheme.validMode(value)).apply();
    }

    boolean themeSyncLauncher() {
        return preferences.getBoolean(KEY_THEME_SYNC_LAUNCHER, true);
    }

    void setThemeSyncLauncher(boolean value) {
        preferences.edit().putBoolean(KEY_THEME_SYNC_LAUNCHER, value).apply();
    }

    AtlasTheme colorTheme() {
        return AtlasTheme.fromId(preferences.getString(KEY_COLOR_THEME, AtlasTheme.ATLAS.id));
    }

    AtlasTheme colorTheme(boolean night) {
        String fallback = preferences.getString(KEY_COLOR_THEME, AtlasTheme.ATLAS.id);
        if (colorThemeSeparateDayNight()) {
            return AtlasTheme.fromId(preferences.getString(
                    night ? KEY_COLOR_THEME_NIGHT : KEY_COLOR_THEME_DAY, fallback));
        }
        return AtlasTheme.fromId(fallback);
    }

    void setColorTheme(AtlasTheme theme) {
        preferences.edit().putString(KEY_COLOR_THEME,
                (theme == null ? AtlasTheme.ATLAS : theme).id).apply();
    }

    void setColorTheme(AtlasTheme theme, boolean night) {
        String id = (theme == null ? AtlasTheme.ATLAS : theme).id;
        if (colorThemeSeparateDayNight()) {
            preferences.edit().putString(night ? KEY_COLOR_THEME_NIGHT : KEY_COLOR_THEME_DAY, id)
                    .apply();
        } else {
            preferences.edit().putString(KEY_COLOR_THEME, id).apply();
        }
    }

    boolean colorThemeSeparateDayNight() {
        return preferences.getBoolean(KEY_COLOR_THEME_SEPARATE, false);
    }

    void setColorThemeSeparateDayNight(boolean separate, boolean activeNight) {
        SharedPreferences.Editor editor = preferences.edit()
                .putBoolean(KEY_COLOR_THEME_SEPARATE, separate);
        if (separate) {
            String current = colorTheme().id;
            if (!preferences.contains(KEY_COLOR_THEME_DAY)) {
                editor.putString(KEY_COLOR_THEME_DAY, current);
            }
            if (!preferences.contains(KEY_COLOR_THEME_NIGHT)) {
                editor.putString(KEY_COLOR_THEME_NIGHT, current);
            }
        } else {
            editor.putString(KEY_COLOR_THEME, colorTheme(activeNight).id);
        }
        editor.apply();
    }

    boolean syncOpacity() {
        return preferences.getBoolean(KEY_SYNC_OPACITY, true);
    }

    void setSyncOpacity(boolean value) {
        preferences.edit().putBoolean(KEY_SYNC_OPACITY, value).apply();
    }

    boolean hasLauncherSync() {
        return preferences.getBoolean(KEY_LAUNCHER_SYNC_PRESENT, false);
    }

    AtlasTheme syncedColorTheme() {
        return AtlasTheme.fromId(preferences.getString(KEY_LAUNCHER_SYNC_THEME, AtlasTheme.ATLAS.id));
    }

    AtlasTheme syncedColorTheme(boolean night) {
        String fallback = preferences.getString(KEY_LAUNCHER_SYNC_THEME, AtlasTheme.ATLAS.id);
        return AtlasTheme.fromId(preferences.getString(
                night ? KEY_LAUNCHER_SYNC_THEME_NIGHT : KEY_LAUNCHER_SYNC_THEME_DAY, fallback));
    }

    int syncedThemeMode() {
        return WidgetTheme.validMode(preferences.getInt(KEY_LAUNCHER_SYNC_MODE, WidgetTheme.AUTO));
    }

    int syncedWidgetOpacity() {
        return preferences.getInt(KEY_LAUNCHER_SYNC_OPACITY, -1);
    }

    int syncedWidgetOpacity(boolean night) {
        int fallback = preferences.getInt(KEY_LAUNCHER_SYNC_OPACITY, -1);
        String key = night ? KEY_LAUNCHER_SYNC_OPACITY_NIGHT : KEY_LAUNCHER_SYNC_OPACITY_DAY;
        return preferences.contains(key) ? preferences.getInt(key, -1) : fallback;
    }

    boolean saveLauncherSync(String themeId, int mode, int opacity) {
        return saveLauncherSync(themeId, themeId, themeId, mode, opacity, opacity, opacity);
    }

    boolean saveLauncherSync(String themeId, String dayThemeId, String nightThemeId,
            int mode, int opacity, int dayOpacity, int nightOpacity) {
        String validId = AtlasTheme.fromId(themeId).id;
        String validDayId = AtlasTheme.fromId(dayThemeId != null ? dayThemeId : validId).id;
        String validNightId = AtlasTheme.fromId(nightThemeId != null ? nightThemeId : validId).id;
        int validMode = WidgetTheme.validMode(mode);
        int validOpacity = opacity < 0 ? -1 : Math.min(100, opacity);
        int validDayOpacity = dayOpacity < 0 ? -1 : Math.min(100, dayOpacity);
        int validNightOpacity = nightOpacity < 0 ? -1 : Math.min(100, nightOpacity);
        boolean changed = !hasLauncherSync()
                || !validId.equals(preferences.getString(KEY_LAUNCHER_SYNC_THEME, null))
                || !validDayId.equals(preferences.getString(KEY_LAUNCHER_SYNC_THEME_DAY, null))
                || !validNightId.equals(preferences.getString(KEY_LAUNCHER_SYNC_THEME_NIGHT, null))
                || validMode != preferences.getInt(KEY_LAUNCHER_SYNC_MODE, -1)
                || validOpacity != preferences.getInt(KEY_LAUNCHER_SYNC_OPACITY, -2)
                || validDayOpacity != preferences.getInt(KEY_LAUNCHER_SYNC_OPACITY_DAY, -2)
                || validNightOpacity != preferences.getInt(KEY_LAUNCHER_SYNC_OPACITY_NIGHT, -2);
        if (changed) {
            preferences.edit()
                    .putBoolean(KEY_LAUNCHER_SYNC_PRESENT, true)
                    .putString(KEY_LAUNCHER_SYNC_THEME, validId)
                    .putString(KEY_LAUNCHER_SYNC_THEME_DAY, validDayId)
                    .putString(KEY_LAUNCHER_SYNC_THEME_NIGHT, validNightId)
                    .putInt(KEY_LAUNCHER_SYNC_MODE, validMode)
                    .putInt(KEY_LAUNCHER_SYNC_OPACITY, validOpacity)
                    .putInt(KEY_LAUNCHER_SYNC_OPACITY_DAY, validDayOpacity)
                    .putInt(KEY_LAUNCHER_SYNC_OPACITY_NIGHT, validNightOpacity)
                    .apply();
        }
        return changed;
    }

    AtlasTheme.Palette syncedPalette(boolean night) {
        String raw = preferences.getString(
                night ? KEY_LAUNCHER_SYNC_PALETTE_NIGHT : KEY_LAUNCHER_SYNC_PALETTE_DAY, null);
        return decodePalette(raw);
    }

    boolean saveLauncherPalette(boolean night, AtlasTheme.Palette palette) {
        String key = night ? KEY_LAUNCHER_SYNC_PALETTE_NIGHT : KEY_LAUNCHER_SYNC_PALETTE_DAY;
        String encoded = encodePalette(palette);
        String previous = preferences.getString(key, null);
        if (encoded == null ? previous == null : encoded.equals(previous)) {
            return false;
        }
        SharedPreferences.Editor editor = preferences.edit();
        if (encoded == null) {
            editor.remove(key);
        } else {
            editor.putString(key, encoded);
        }
        editor.apply();
        return true;
    }

    private static String encodePalette(AtlasTheme.Palette p) {
        if (p == null) {
            return null;
        }
        return p.card + "," + p.raised + "," + p.track + "," + p.stroke + "," + p.strokeAlpha
                + "," + p.text + "," + p.textSecondary + "," + p.onText + "," + p.accent
                + "," + p.softTile + "," + p.softContent + "," + p.onAccent + "," + p.defaultOpacity;
    }

    private static AtlasTheme.Palette decodePalette(String raw) {
        if (raw == null || raw.isEmpty()) {
            return null;
        }
        String[] parts = raw.split(",");
        if (parts.length != 13) {
            return null;
        }
        try {
            return new AtlasTheme.Palette(
                    Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2]),
                    Integer.parseInt(parts[3]), Integer.parseInt(parts[4]), Integer.parseInt(parts[5]),
                    Integer.parseInt(parts[6]), Integer.parseInt(parts[7]), Integer.parseInt(parts[8]),
                    Integer.parseInt(parts[9]), Integer.parseInt(parts[10]), Integer.parseInt(parts[11]),
                    Integer.parseInt(parts[12]));
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    /** Read the car through ECarX by default; an explicit false keeps GInputBridge mode. */
    boolean directCar() {
        return preferences.getBoolean(KEY_DIRECT_CAR, true);
    }

    void setDirectCar(boolean value) {
        preferences.edit().putBoolean(KEY_DIRECT_CAR, value).apply();
    }

    int uiScaleTenths(int fallback) {
        return preferences.getInt(KEY_UI_SCALE_TENTHS, fallback);
    }

    void setUiScaleTenths(int value) {
        preferences.edit().putInt(KEY_UI_SCALE_TENTHS, value).apply();
    }

    boolean isWidgetMode() {
        return !preferences.getBoolean(KEY_DISPLAY_MODE, false);
    }

    void setWidgetMode(boolean widget) {
        preferences.edit().putBoolean(KEY_DISPLAY_MODE, !widget).apply();
    }

    boolean overlayEnabled() {
        return preferences.getBoolean(KEY_OVERLAY_ENABLED, true);
    }

    void setOverlayEnabled(boolean enabled) {
        preferences.edit().putBoolean(KEY_OVERLAY_ENABLED, enabled).apply();
    }

    boolean overlayAutoStart() {
        return preferences.getBoolean(KEY_OVERLAY_AUTO_START, true);
    }

    void setOverlayAutoStart(boolean enabled) {
        preferences.edit().putBoolean(KEY_OVERLAY_AUTO_START, enabled).apply();
    }

    boolean overlayDragHandle() {
        return preferences.getBoolean(KEY_OVERLAY_DRAG_HANDLE, true);
    }

    void setOverlayDragHandle(boolean visible) {
        preferences.edit().putBoolean(KEY_OVERLAY_DRAG_HANDLE, visible).apply();
    }

    /** Resolve percentage settings once, using the same safe display area as the overlay. */
    void migrateOverlaySize(int width, int height) {
        int widthPx = preferences.getInt(KEY_OVERLAY_WIDTH_PX, 0);
        int heightPx = preferences.getInt(KEY_OVERLAY_HEIGHT_PX, -1);
        if (widthPx > 0 && heightPx >= 0) {
            return;
        }
        int widthPercent = preferences.getInt(KEY_OVERLAY_WIDTH_PERCENT, PANEL_WIDTH_DEFAULT);
        int heightPercent = preferences.getInt(KEY_OVERLAY_HEIGHT_PERCENT, 0);
        setOverlaySize(widthPx > 0 ? widthPx : Math.round(width * widthPercent / 100f),
                heightPx >= 0 ? heightPx : Math.round(height * heightPercent / 100f));
    }

    int overlayDefaultWidthPx(int availableWidth) {
        int min = Math.min(OVERLAY_MIN_WIDTH_PX, Math.max(1, availableWidth));
        return Math.min(availableWidth,
                Math.max(min, Math.round(availableWidth * PANEL_WIDTH_DEFAULT / 100f)));
    }

    int overlayWidthPx(int availableWidth) {
        int stored = preferences.getInt(KEY_OVERLAY_WIDTH_PX, 0);
        int min = Math.min(OVERLAY_MIN_WIDTH_PX, Math.max(1, availableWidth));
        int width = stored > 0 ? stored : overlayDefaultWidthPx(availableWidth);
        return Math.min(availableWidth, Math.max(min, width));
    }

    /** Zero sizes the overlay to its content. */
    int overlayHeightPx(int availableHeight) {
        int heightPx = preferences.getInt(KEY_OVERLAY_HEIGHT_PX, 0);
        if (heightPx <= 0) {
            return 0;
        }
        int min = Math.min(OVERLAY_MIN_HEIGHT_PX, Math.max(1, availableHeight));
        return Math.min(availableHeight, Math.max(min, heightPx));
    }

    void setOverlaySize(int widthPx, int heightPx) {
        preferences.edit()
                .putInt(KEY_OVERLAY_WIDTH_PX, widthPx)
                .putInt(KEY_OVERLAY_HEIGHT_PX, heightPx)
                .remove(KEY_OVERLAY_WIDTH_PERCENT)
                .remove(KEY_OVERLAY_HEIGHT_PERCENT)
                .apply();
    }

    void resetOverlaySize(int availableWidth) {
        setOverlaySize(overlayDefaultWidthPx(availableWidth), 0);
    }

    OverlayCorner overlayCorner() {
        OverlayCorner corner = OverlayCorner.fromPreference(
                preferences.getString(KEY_OVERLAY_CORNER, null));
        return corner == null ? OverlayCorner.BOTTOM_START : corner;
    }

    /** Convert legacy dp offsets once to physical pixels. */
    void migrateOverlayOffsets(float density) {
        int xPx = preferences.getInt(KEY_OVERLAY_X_PX, OVERLAY_OFFSET_UNSET);
        int yPx = preferences.getInt(KEY_OVERLAY_Y_PX, OVERLAY_OFFSET_UNSET);
        if (xPx >= 0 && yPx >= 0) {
            return;
        }
        int nextX = xPx >= 0 ? xPx : Math.round(overlayOffsetDp(KEY_OVERLAY_X) * density);
        int nextY = yPx >= 0 ? yPx : Math.round(overlayOffsetDp(KEY_OVERLAY_Y) * density);
        preferences.edit()
                .putInt(KEY_OVERLAY_X_PX, Math.max(0, nextX))
                .putInt(KEY_OVERLAY_Y_PX, Math.max(0, nextY))
                .remove(KEY_OVERLAY_X)
                .remove(KEY_OVERLAY_Y)
                .apply();
    }

    int overlayOffsetXPx(float density) {
        int stored = preferences.getInt(KEY_OVERLAY_X_PX, OVERLAY_OFFSET_UNSET);
        return stored >= 0 ? stored : Math.max(0, Math.round(overlayOffsetDp(KEY_OVERLAY_X) * density));
    }

    int overlayOffsetYPx(float density) {
        int stored = preferences.getInt(KEY_OVERLAY_Y_PX, OVERLAY_OFFSET_UNSET);
        return stored >= 0 ? stored : Math.max(0, Math.round(overlayOffsetDp(KEY_OVERLAY_Y) * density));
    }

    void setOverlayPosition(OverlayCorner corner, int xPx, int yPx) {
        preferences.edit()
                .putString(KEY_OVERLAY_CORNER,
                        (corner == null ? OverlayCorner.BOTTOM_START : corner).preferenceValue)
                .putInt(KEY_OVERLAY_X_PX, Math.max(0, xPx))
                .putInt(KEY_OVERLAY_Y_PX, Math.max(0, yPx))
                .remove(KEY_OVERLAY_X)
                .remove(KEY_OVERLAY_Y)
                .apply();
    }

    void resetOverlayPosition(float density) {
        setOverlayPosition(OverlayCorner.BOTTOM_START, 0,
                Math.round(OVERLAY_BOTTOM_OFFSET_DP * density));
    }

    int overlayOffsetDp(String key) {
        int fallback = KEY_OVERLAY_Y.equals(key) ? OVERLAY_BOTTOM_OFFSET_DP : 0;
        return clampOverlayOffset(preferences.getInt(key, fallback));
    }

    boolean overlayAppListOnly() {
        return preferences.getBoolean(KEY_SHOW_ONLY_IN_APP_LIST, false);
    }

    int freeformHideThresholdPercent() {
        return clampHideThreshold(preferences.getInt(KEY_FREEFORM_HIDE_THRESHOLD,
                WindowVisibilityPolicy.DEFAULT_HIDE_THRESHOLD_PERCENT));
    }

    static int clampHideThreshold(int value) {
        return Math.max(WindowVisibilityPolicy.MIN_HIDE_THRESHOLD_PERCENT,
                Math.min(WindowVisibilityPolicy.MAX_HIDE_THRESHOLD_PERCENT, value));
    }

    static int clampOverlayOffset(int value) {
        return Math.max(0, Math.min(OVERLAY_OFFSET_MAX_DP, value));
    }

    /** Layout used for newly placed widgets. */
    WidgetConfig template() {
        return resolved(WidgetConfig.fromJson(preferences.getString(KEY_TEMPLATE, null)));
    }

    /** Auto-fan preset set: {@link FanPresets#AUTO} follows the car model. */
    enum FanPresets {
        AUTO(R.string.fan_presets_auto),
        THREE(R.string.fan_presets_three),
        FIVE(R.string.fan_presets_five);

        final int titleRes;

        FanPresets(int titleRes) {
            this.titleRes = titleRes;
        }
    }

    FanPresets fanPresets() {
        String raw = preferences.getString(KEY_FAN_PRESETS, FanPresets.AUTO.name());
        for (FanPresets value : FanPresets.values()) {
            if (value.name().equals(raw)) {
                return value;
            }
        }
        return FanPresets.AUTO;
    }

    void setFanPresets(FanPresets value) {
        preferences.edit().putString(KEY_FAN_PRESETS, value.name()).apply();
    }

    int fanPresetCount() {
        switch (fanPresets()) {
            case THREE:
                return ClimateCommands.FAN_PRESETS_THREE.length;
            case FIVE:
                return ClimateCommands.FAN_PRESETS_FIVE.length;
            default:
                return carModel() == CarModel.CITYRAY
                        ? ClimateCommands.FAN_PRESETS_FIVE.length
                        : ClimateCommands.FAN_PRESETS_THREE.length;
        }
    }

    /** Whether the user's fuel formula replaces the AtlasAppWidget default. */
    boolean fuelCustomFormula() {
        return preferences.getBoolean(KEY_FUEL_CUSTOM_FORMULA, false);
    }

    void setFuelCustomFormula(boolean value) {
        preferences.edit().putBoolean(KEY_FUEL_CUSTOM_FORMULA, value).apply();
    }

    /** The stored custom multiplier, kept while the default formula is in use. */
    float savedFuelMultiplier() {
        return preferences.getFloat(KEY_FUEL_MULTIPLIER, Fuel.MULTIPLIER);
    }

    float savedFuelOffset() {
        return preferences.getFloat(KEY_FUEL_OFFSET, Fuel.OFFSET);
    }

    void setFuelFormula(float multiplier, float offset) {
        preferences.edit()
                .putFloat(KEY_FUEL_MULTIPLIER, multiplier)
                .putFloat(KEY_FUEL_OFFSET, offset)
                .apply();
    }

    /** The formula in effect; a broken custom one falls back to the default. */
    float fuelMultiplier() {
        return customFuelFormulaValid() ? savedFuelMultiplier() : Fuel.MULTIPLIER;
    }

    float fuelOffset() {
        return customFuelFormulaValid() ? savedFuelOffset() : Fuel.OFFSET;
    }

    private boolean customFuelFormulaValid() {
        return fuelCustomFormula() && Fuel.isValid(savedFuelMultiplier(), savedFuelOffset());
    }

    WidgetConfig resolved(WidgetConfig config) {
        config.fanPresetCount = fanPresetCount();
        config.keptWhenOff = keptWhenOff();
        config.fuelMultiplier = fuelMultiplier();
        config.fuelOffset = fuelOffset();
        config.headerCarAspect = carModel().headerAspect;
        return config;
    }

    void setTemplate(WidgetConfig config) {
        preferences.edit().putString(KEY_TEMPLATE, config.toJson()).apply();
    }

    WidgetConfig widget(int widgetId) {
        String raw = preferences.getString(KEY_WIDGET_PREFIX + widgetId, null);
        WidgetConfig config = raw == null && widgetId != PANEL_ID
                ? template() : resolved(WidgetConfig.fromJson(raw));
        config.panelLayout = widgetId == PANEL_ID;
        return config;
    }

    /** Whether the widget has its own saved layout rather than the template. */
    boolean hasWidget(int widgetId) {
        return preferences.contains(KEY_WIDGET_PREFIX + widgetId);
    }

    void setWidget(int widgetId, WidgetConfig config) {
        preferences.edit().putString(KEY_WIDGET_PREFIX + widgetId, config.toJson()).apply();
    }

    private static final String KEY_ARCHIVED_WIDGET_PREFIX = "widget_archived_";
    private static final String KEY_ARCHIVED_TS_PREFIX = "widget_archived_ts_";
    private static final int MAX_ARCHIVED_WIDGETS = 10;

    void removeWidget(int widgetId) {
        preferences.edit().remove(KEY_WIDGET_PREFIX + widgetId).apply();
    }

    /**
     * Archives the widget layout instead of erasing it immediately so an automatic rebind
     * after pm disable-user / pm enable can restore the widget's settings.
     */
    void archiveWidget(int widgetId) {
        String raw = preferences.getString(KEY_WIDGET_PREFIX + widgetId, null);
        SharedPreferences.Editor editor = preferences.edit().remove(KEY_WIDGET_PREFIX + widgetId);
        if (raw != null) {
            editor.putString(KEY_ARCHIVED_WIDGET_PREFIX + widgetId, raw);
            editor.putLong(KEY_ARCHIVED_TS_PREFIX + widgetId, System.currentTimeMillis());
            pruneArchive(editor, widgetId);
        }
        editor.apply();
    }

    /** Moves an active or archived widget layout to a newly rebound widgetId. */
    void restoreWidget(int oldId, int newId) {
        if (oldId <= 0 || newId <= 0 || oldId == newId || hasWidget(newId)) {
            return;
        }
        String raw = preferences.getString(KEY_WIDGET_PREFIX + oldId, null);
        if (raw == null) {
            raw = preferences.getString(KEY_ARCHIVED_WIDGET_PREFIX + oldId, null);
        }
        if (raw == null) {
            return;
        }
        preferences.edit()
                .putString(KEY_WIDGET_PREFIX + newId, raw)
                .remove(KEY_WIDGET_PREFIX + oldId)
                .remove(KEY_ARCHIVED_WIDGET_PREFIX + oldId)
                .remove(KEY_ARCHIVED_TS_PREFIX + oldId)
                .apply();
    }

    private void pruneArchive(SharedPreferences.Editor editor, int keepId) {
        Map<Integer, Long> timestamps = new LinkedHashMap<>();
        for (Map.Entry<String, ?> entry : preferences.getAll().entrySet()) {
            String key = entry.getKey();
            if (key.startsWith(KEY_ARCHIVED_TS_PREFIX) && entry.getValue() instanceof Long ts) {
                try {
                    int id = Integer.parseInt(key.substring(KEY_ARCHIVED_TS_PREFIX.length()));
                    if (id != keepId) {
                        timestamps.put(id, ts);
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }
        if (timestamps.size() < MAX_ARCHIVED_WIDGETS) {
            return;
        }
        List<Map.Entry<Integer, Long>> entries = new ArrayList<>(timestamps.entrySet());
        entries.sort(Map.Entry.comparingByValue());
        int toDrop = entries.size() - (MAX_ARCHIVED_WIDGETS - 1);
        for (int i = 0; i < toDrop; i++) {
            int dropId = entries.get(i).getKey();
            editor.remove(KEY_ARCHIVED_WIDGET_PREFIX + dropId);
            editor.remove(KEY_ARCHIVED_TS_PREFIX + dropId);
        }
    }

    /** Width of the climate window in percent of the screen width. */
    int panelWidthPercent() {
        return clampPanelWidth(preferences.getInt(KEY_PANEL_WIDTH, PANEL_WIDTH_DEFAULT));
    }

    void setPanelWidthPercent(int value) {
        preferences.edit().putInt(KEY_PANEL_WIDTH, clampPanelWidth(value)).apply();
    }

    /** Whether the climate window sits at the bottom of the screen rather than its centre. */
    boolean panelBottom() {
        return preferences.getBoolean(KEY_PANEL_BOTTOM, false);
    }

    void setPanelBottom(boolean value) {
        preferences.edit().putBoolean(KEY_PANEL_BOTTOM, value).apply();
    }

    /** Seconds without a touch before the climate window closes; 0 never. */
    int panelCloseSeconds() {
        return clampPanelClose(preferences.getInt(KEY_PANEL_CLOSE, PANEL_CLOSE_DEFAULT));
    }

    void setPanelCloseSeconds(int value) {
        preferences.edit().putInt(KEY_PANEL_CLOSE, clampPanelClose(value)).apply();
    }

    boolean panelSteeringEnabled() {
        return preferences.getBoolean(KEY_PANEL_STEERING, true);
    }

    void setPanelSteeringEnabled(boolean value) {
        preferences.edit().putBoolean(KEY_PANEL_STEERING, value).apply();
    }

    boolean panelShowOutline() {
        return preferences.getBoolean(KEY_PANEL_SHOW_OUTLINE, false);
    }

    void setPanelShowOutline(boolean value) {
        preferences.edit().putBoolean(KEY_PANEL_SHOW_OUTLINE, value).apply();
    }

    static int clampPanelWidth(int value) {
        return Math.max(PANEL_WIDTH_MIN, Math.min(PANEL_WIDTH_MAX, value));
    }

    static int clampPanelClose(int value) {
        return Math.max(0, Math.min(PANEL_CLOSE_MAX, value));
    }

    /** Everything the user set, with placed widgets in id order. */
    SettingsBackup exportBackup(int[] widgetIds) {
        SettingsBackup backup = new SettingsBackup();
        backup.carModel = carModel().name();
        backup.tempStepTenths = temperatureStep() >= 1f ? 10 : 5;
        backup.levelsFromMax = levelsFromMax();
        backup.keptWhenOff = keptWhenOff();
        backup.themeMode = themeMode();
        backup.themeSyncLauncher = themeSyncLauncher();
        backup.colorTheme = colorTheme().id;
        backup.colorThemeSeparate = colorThemeSeparateDayNight();
        backup.colorThemeDay = colorTheme(false).id;
        backup.colorThemeNight = colorTheme(true).id;
        backup.syncOpacity = syncOpacity();
        backup.directCar = directCar();
        backup.fanPresets = fanPresets().name();
        backup.uiScaleTenths = preferences.getInt(KEY_UI_SCALE_TENTHS, 0);
        backup.fuelCustomFormula = fuelCustomFormula();
        backup.fuelMultiplier = savedFuelMultiplier();
        backup.fuelOffset = savedFuelOffset();
        backup.template = template();
        for (int id : sorted(widgetIds)) {
            backup.widgets.add(widget(id));
        }
        backup.overlayMode = !isWidgetMode();
        backup.overlay = hasWidget(OVERLAY_ID) ? widget(OVERLAY_ID) : null;
        backup.overlayWidthPx = preferences.getInt(KEY_OVERLAY_WIDTH_PX, 0);
        backup.overlayHeightPx = preferences.getInt(KEY_OVERLAY_HEIGHT_PX, -1);
        backup.overlayWidthPercent = preferences.getInt(KEY_OVERLAY_WIDTH_PERCENT, PANEL_WIDTH_DEFAULT);
        backup.overlayHeightPercent = preferences.getInt(KEY_OVERLAY_HEIGHT_PERCENT, 0);
        backup.overlayCorner = overlayCorner().preferenceValue;
        backup.overlayOffsetX = overlayOffsetDp(KEY_OVERLAY_X);
        backup.overlayOffsetY = overlayOffsetDp(KEY_OVERLAY_Y);
        backup.overlayOffsetXPx = preferences.getInt(KEY_OVERLAY_X_PX, OVERLAY_OFFSET_UNSET);
        backup.overlayOffsetYPx = preferences.getInt(KEY_OVERLAY_Y_PX, OVERLAY_OFFSET_UNSET);
        backup.overlayDragHandle = overlayDragHandle();
        backup.overlayAutoStart = overlayAutoStart();
        backup.overlayHideThreshold = freeformHideThresholdPercent();
        backup.overlayAppListOnly = overlayAppListOnly();
        backup.panel = widget(PANEL_ID);
        backup.panelWidthPercent = panelWidthPercent();
        backup.panelBottom = panelBottom();
        backup.panelAndroidInset = panelAndroidInset();
        backup.panelDimPercent = panelDimPercent();
        backup.panelOpacityPercent = panelOpacityPercent();
        backup.panelOffsetDp = panelOffsetDp();
        backup.panelCloseSeconds = panelCloseSeconds();
        backup.panelSteeringEnabled = panelSteeringEnabled();
        backup.panelShowOutline = panelShowOutline();
        return backup;
    }

    /** Replaces all settings; widgets on screen take the backup's layouts by position. */
    void importBackup(SettingsBackup backup, int[] widgetIds) {
        SharedPreferences.Editor editor = preferences.edit()
                .putString(KEY_CAR_MODEL, CarModel.fromName(backup.carModel).name())
                .putInt(KEY_TEMP_STEP_TENTHS, backup.tempStepTenths >= 10 ? 10 : 5)
                .putBoolean(KEY_LEVELS_FROM_MAX, backup.levelsFromMax)
                .putBoolean(KEY_KEPT_WHEN_OFF, backup.keptWhenOff)
                .putInt(KEY_THEME_MODE, WidgetTheme.validMode(backup.themeMode))
                .putBoolean(KEY_THEME_SYNC_LAUNCHER, backup.themeSyncLauncher)
                .putString(KEY_COLOR_THEME, AtlasTheme.fromId(backup.colorTheme).id)
                .putBoolean(KEY_COLOR_THEME_SEPARATE, backup.colorThemeSeparate)
                .putString(KEY_COLOR_THEME_DAY, AtlasTheme.fromId(backup.colorThemeDay).id)
                .putString(KEY_COLOR_THEME_NIGHT, AtlasTheme.fromId(backup.colorThemeNight).id)
                .putBoolean(KEY_SYNC_OPACITY, backup.syncOpacity)
                .putBoolean(KEY_DIRECT_CAR, backup.directCar)
                .putString(KEY_FAN_PRESETS, backup.fanPresets)
                .putBoolean(KEY_FUEL_CUSTOM_FORMULA, backup.fuelCustomFormula)
                .putFloat(KEY_FUEL_MULTIPLIER, backup.fuelMultiplier)
                .putFloat(KEY_FUEL_OFFSET, backup.fuelOffset)
                .putString(KEY_TEMPLATE, backup.template.toJson())
                .putBoolean(KEY_DISPLAY_MODE, backup.overlayMode)
                .putInt(KEY_OVERLAY_WIDTH_PX, backup.overlayWidthPx)
                .putInt(KEY_OVERLAY_HEIGHT_PX, backup.overlayHeightPx)
                .putInt(KEY_OVERLAY_WIDTH_PERCENT, backup.overlayWidthPercent)
                .putInt(KEY_OVERLAY_HEIGHT_PERCENT, backup.overlayHeightPercent)
                .putString(KEY_OVERLAY_CORNER, backup.overlayCorner)
                .putBoolean(KEY_OVERLAY_DRAG_HANDLE, backup.overlayDragHandle)
                .putBoolean(KEY_OVERLAY_AUTO_START, backup.overlayAutoStart)
                .putInt(KEY_FREEFORM_HIDE_THRESHOLD, clampHideThreshold(backup.overlayHideThreshold))
                .putBoolean(KEY_SHOW_ONLY_IN_APP_LIST, backup.overlayAppListOnly)
                .putInt(KEY_PANEL_WIDTH, clampPanelWidth(backup.panelWidthPercent))
                .putBoolean(KEY_PANEL_BOTTOM, backup.panelBottom)
                .putBoolean(KEY_PANEL_ANDROID_INSET, backup.panelAndroidInset)
                .putInt(KEY_PANEL_DIM, clampPanelDimPercent(backup.panelDimPercent))
                .putInt(KEY_PANEL_OPACITY, clampPanelOpacityPercent(backup.panelOpacityPercent))
                .putInt(KEY_PANEL_OFFSET, clampPanelOffsetDp(backup.panelOffsetDp))
                .putInt(KEY_PANEL_CLOSE, clampPanelClose(backup.panelCloseSeconds))
                .putBoolean(KEY_PANEL_STEERING, backup.panelSteeringEnabled)
                .putBoolean(KEY_PANEL_SHOW_OUTLINE, backup.panelShowOutline);
        if (backup.overlayOffsetXPx >= 0) {
            editor.putInt(KEY_OVERLAY_X_PX, backup.overlayOffsetXPx).remove(KEY_OVERLAY_X);
        } else {
            editor.remove(KEY_OVERLAY_X_PX)
                    .putInt(KEY_OVERLAY_X, clampOverlayOffset(backup.overlayOffsetX));
        }
        if (backup.overlayOffsetYPx >= 0) {
            editor.putInt(KEY_OVERLAY_Y_PX, backup.overlayOffsetYPx).remove(KEY_OVERLAY_Y);
        } else {
            editor.remove(KEY_OVERLAY_Y_PX)
                    .putInt(KEY_OVERLAY_Y, clampOverlayOffset(backup.overlayOffsetY));
        }
        if (backup.overlay != null) {
            editor.putString(KEY_WIDGET_PREFIX + OVERLAY_ID, backup.overlay.toJson());
        } else {
            editor.remove(KEY_WIDGET_PREFIX + OVERLAY_ID);
        }
        if (backup.panel != null) {
            editor.putString(KEY_WIDGET_PREFIX + PANEL_ID, backup.panel.toJson());
        } else {
            editor.remove(KEY_WIDGET_PREFIX + PANEL_ID);
        }
        if (backup.uiScaleTenths > 0) {
            editor.putInt(KEY_UI_SCALE_TENTHS, backup.uiScaleTenths);
        }
        int[] ids = sorted(widgetIds);
        for (int position = 0; position < ids.length; position++) {
            editor.putString(KEY_WIDGET_PREFIX + ids[position],
                    backup.layoutFor(position).toJson());
        }
        editor.apply();
    }

    private static int[] sorted(int[] ids) {
        int[] copy = ids.clone();
        Arrays.sort(copy);
        return copy;
    }

    static boolean isWidgetKey(String key) {
        return key != null && (key.startsWith(KEY_WIDGET_PREFIX) || KEY_TEMPLATE.equals(key)
                || KEY_CAR_MODEL.equals(key));
    }
}
