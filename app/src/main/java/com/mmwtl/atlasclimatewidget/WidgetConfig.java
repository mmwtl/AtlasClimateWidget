package com.mmwtl.atlasclimatewidget;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/** User-built layout of one widget instance. */
final class WidgetConfig {
    enum Block {
        INFO(R.string.block_info, R.string.block_info_short),
        TEMPERATURE(R.string.block_temperature, R.string.block_temperature_short),
        FAN(R.string.block_fan, R.string.block_fan_short),
        TILES(R.string.block_tiles, R.string.block_tiles_short);

        final int titleRes;
        final int titleShortRes;

        Block(int titleRes, int titleShortRes) {
            this.titleRes = titleRes;
            this.titleShortRes = titleShortRes;
        }
    }

    enum TileStyle {
        TILE(R.string.tile_style_tile),
        TILE_LABEL(R.string.tile_style_tile_label),
        ICON(R.string.tile_style_icon),
        ICON_LARGE(R.string.tile_style_icon_large);

        final int titleRes;

        TileStyle(int titleRes) {
            this.titleRes = titleRes;
        }
    }

    /** Position of the cabin/outside sensor line across the widget. */
    enum HeaderAlign {
        LEFT(R.string.align_left),
        CENTER(R.string.align_center),
        RIGHT(R.string.align_right);

        final int titleRes;

        HeaderAlign(int titleRes) {
            this.titleRes = titleRes;
        }
    }

    /** Whether each block gets its own card or all blocks share one. */
    enum CardLayout {
        SEPARATE(R.string.card_layout_separate),
        SINGLE(R.string.card_layout_single);

        final int titleRes;

        CardLayout(int titleRes) {
            this.titleRes = titleRes;
        }
    }

    /** Overall look: slider bars with the value on the knob, or a console with large values. */
    enum Style {
        CLASSIC(R.string.style_classic),
        CONSOLE(R.string.style_console);

        final int titleRes;

        Style(int titleRes) {
            this.titleRes = titleRes;
        }
    }

    enum TempZones {
        DRIVER(R.string.temp_zones_driver),
        BOTH(R.string.temp_zones_both),
        SYNC(R.string.temp_zones_sync);

        final int titleRes;

        TempZones(int titleRes) {
            this.titleRes = titleRes;
        }
    }

    /**
     * Temperature block layout: a bar per zone, or only − and + with the zones side by side:
     * around each value in one row, or stacked at the card's edges with the values towards
     * the middle.
     */
    enum TempLayout {
        BAR(R.string.temp_layout_bar),
        BUTTONS(R.string.temp_layout_buttons),
        EDGES(R.string.temp_layout_edges);

        final int titleRes;

        TempLayout(int titleRes) {
            this.titleRes = titleRes;
        }
    }

    /**
     * Fan block layout: one bar that shows speeds in manual mode and auto-fan presets in AUTO,
     * or FX11-style rows with the speed bar, directions and presets all shown at once.
     */
    enum FanLayout {
        BAR(R.string.fan_layout_bar),
        ROWS(R.string.fan_layout_rows);

        final int titleRes;

        FanLayout(int titleRes) {
            this.titleRes = titleRes;
        }
    }

    /** Drawn icons: the Atlas set, or the stock Geely HVAC icons traced from the head unit. */
    enum IconSet {
        ATLAS(R.string.icons_atlas),
        OEM(R.string.icons_oem);

        final int titleRes;

        IconSet(int titleRes) {
            this.titleRes = titleRes;
        }
    }

    /**
     * 2: console tiles follow the user's order instead of fixed groups. 3: the sensor line is
     * its own block instead of a part of the temperature block. 4: the card radius is in
     * screen dp instead of being multiplied by the widget scale.
     */
    static final int VERSION = 5;
    static final int COLUMNS_MIN = 1;
    static final int COLUMNS_MAX = 8;
    static final int CARD_RADIUS_MAX_DP = 40;
    static final int CONTENT_OPACITY_MIN_PERCENT = 20;
    /** Radius of the stock OneOS cards, shared by all Atlas widgets. */
    static final int CARD_RADIUS_DEFAULT_DP = 24;
    /**
     * Card colour that follows the head unit's day and night theme. It is the graphite default
     * every layout saved before the themes holds, so those cards follow the theme as well.
     */
    static final int THEME_CARD_COLOR = 0;
    /** What layouts before version 5 stored for a card following the theme. */
    private static final int LEGACY_THEME_CARD_COLOR = 0xFF262626;
    /** Default before version 4, scaled by the widget scale. */
    static final int CARD_RADIUS_LEGACY_DP = 18;
    static final int TILE_RADIUS_MAX_PERCENT = 50;
    static final int GAP_MIN_DP = 4;
    static final int GAP_MAX_DP = 24;
    static final int PADDING_MIN_DP = 6;
    static final int PADDING_MAX_DP = 28;
    static final int SCALE_MIN_PERCENT = 80;
    static final int SCALE_MAX_PERCENT = 250;
    /** Head units sit at arm's length, so new layouts start enlarged. */
    static final int SCALE_DEFAULT_PERCENT = 160;
    /** Layouts saved before the scale setting existed were drawn at this size. */
    static final int SCALE_LEGACY_PERCENT = 100;

    static final List<ClimateFunction> DEFAULT_FUNCTIONS = Arrays.asList(
            ClimateFunction.DRIVER_HEAT,
            ClimateFunction.WINDSHIELD_HEAT,
            ClimateFunction.WHEEL_HEAT,
            ClimateFunction.DEFROST_MAX,
            ClimateFunction.RECIRCULATION,
            ClimateFunction.PASSENGER_HEAT,
            ClimateFunction.DRIVER_VENT,
            ClimateFunction.REAR_DEFROST,
            ClimateFunction.AC,
            ClimateFunction.AC_MAX,
            ClimateFunction.AUTO,
            ClimateFunction.PASSENGER_VENT
    );

    /** What a new «switch off» tile switches off: every heating and ventilation. */
    static final List<ClimateFunction> DEFAULT_OFF_TARGETS = Arrays.asList(
            ClimateFunction.WINDSHIELD_HEAT,
            ClimateFunction.REAR_DEFROST,
            ClimateFunction.MIRROR_DEFROST,
            ClimateFunction.WHEEL_HEAT,
            ClimateFunction.DRIVER_HEAT,
            ClimateFunction.PASSENGER_HEAT,
            ClimateFunction.DRIVER_VENT,
            ClimateFunction.PASSENGER_VENT,
            ClimateFunction.REAR_LEFT_HEAT,
            ClimateFunction.REAR_RIGHT_HEAT
    );

    /** All blocks in display order. */
    final List<Block> blockOrder = new ArrayList<>(Arrays.asList(Block.values()));
    boolean infoEnabled = true;
    boolean temperatureEnabled = true;
    boolean fanEnabled = true;
    boolean tilesEnabled = true;

    TempZones temperatureZones = TempZones.DRIVER;

    boolean hasPassengerTemperature() {
        return temperatureZones != TempZones.DRIVER;
    }

    /** Resolves SYNC for one frame. Missing or stale values leave both controls available. */
    WidgetConfig forClimate(ClimateState state) {
        if (temperatureZones != TempZones.SYNC) {
            return this;
        }
        Double sync = state.property(Hvac.TEMP_DUAL, Gib.AREA_GLOBAL);
        return forTemperatureZones(sync == null || sync != ClimateFunction.TEMP_SYNC.onValue);
    }

    WidgetConfig forTemperatureZones(boolean showPassenger) {
        if (temperatureZones != TempZones.SYNC || showPassenger) {
            return this;
        }
        WidgetConfig layout = copy();
        layout.temperatureZones = TempZones.DRIVER;
        return layout;
    }
    /**
     * Sensor line parts: cabin and outside temperature, liters in the tank, the sensor's own
     * percent (beside the liters when both are on), free volume and range.
     */
    HeaderAlign headerAlign = HeaderAlign.CENTER;
    /**
     * OEM vehicle card on the right of the sensor line. The silhouette and title follow the
     * global {@link CarModel} from {@link Prefs}; colour and opacity are per layout.
     */
    boolean headerCar;
    String headerCarColor = "";
    /**
     * Width / height of the car drawable. Filled by {@link Prefs#resolved} from {@link CarModel};
     * not saved in JSON.
     */
    float headerCarAspect = CarModel.ATLAS.headerAspect;
    /** Draw opacity of the vehicle silhouette; 100 keeps the current solid look. */
    static final int HEADER_CAR_OPACITY_MIN = 20;
    static final int HEADER_CAR_OPACITY_MAX = 100;
    static final int HEADER_CAR_OPACITY_DEFAULT = 100;
    int headerCarOpacityPercent = HEADER_CAR_OPACITY_DEFAULT;
    /** Text scale of the sensor panel (both the single line and the vehicle side card). */
    static final int HEADER_TEXT_SCALE_MIN = 60;
    static final int HEADER_TEXT_SCALE_MAX = 200;
    static final int HEADER_TEXT_SCALE_DEFAULT = 100;
    int headerTextScalePercent = HEADER_TEXT_SCALE_DEFAULT;
    boolean headerCabin = true;
    boolean headerOutside = true;
    boolean headerValuesRight;
    boolean headerFuelBar;
    boolean headerFuelBarThemed = true;
    boolean headerFuel;
    boolean headerFuelPercent;
    boolean headerFuelFree;
    boolean headerRange;

    /** Whether the sensor line should reserve space and draw the car silhouette. */
    boolean headerShowsCar() {
        return headerCar;
    }

    /** How many stacked metric rows the side card shows under the model title. */
    int headerMetricCount() {
        int count = 0;
        if (headerCabin) {
            count++;
        }
        if (headerOutside) {
            count++;
        }
        if (headerShowsFuel()) {
            if (!headerFuelBar && (headerFuel || headerFuelPercent)) {
                count++;
            }
            if (headerFuelFree) {
                count++;
            }
        }
        if (headerRange) {
            count++;
        }
        return count;
    }
    TempLayout temperatureLayout = TempLayout.BAR;

    /** Whether the temperature block has only − and +, without bars. */
    boolean temperatureButtonsOnly() {
        return temperatureLayout != TempLayout.BAR;
    }

    /** The bar's − and +; the button layout always has them. */
    boolean temperatureButtons = true;
    boolean fanButtons = true;
    /** Fan block parts, as in FX11: speed bar, blowing directions and auto-fan presets. */
    boolean fanBar = true;
    boolean fanDirections = true;
    boolean fanPresets = true;
    /** Layouts saved before the bar existed keep their rows, see {@link #fromJson}. */
    FanLayout fanLayout = FanLayout.BAR;
    /** The bar layout's AUTO button, fixed at the bar's start in both modes. */
    boolean fanAuto = true;
    /** Whether fan direction and auto-fan preset buttons show text labels alongside/instead of icons. */
    boolean fanLabels = true;
    /** Resolved from the global car setting by {@link Prefs}; not part of the saved layout. */
    int fanPresetCount = 3;
    /** Whether the kept choice is outlined with the climate off; global, not saved either. */
    boolean keptWhenOff;
    /** Fuel formula, resolved from the global setting by {@link Prefs}; not saved either. */
    float fuelMultiplier = Fuel.MULTIPLIER;
    float fuelOffset = Fuel.OFFSET;
    CardLayout cardLayout = CardLayout.SEPARATE;
    Style style = Style.CLASSIC;

    /**
     * Whether the fan block drops its pills as well: {@link TileStyle#ICON} and
     * {@link TileStyle#ICON_LARGE} are one look for tiles and fan buttons alike.
     */
    boolean bareButtons() {
        return tileStyle == TileStyle.ICON || tileStyle == TileStyle.ICON_LARGE;
    }

    private static int savedCardColor(int saved, int version) {
        if (saved == THEME_CARD_COLOR) {
            return THEME_CARD_COLOR;
        }
        int color = saved | 0xFF000000;
        return version < 5 && color == LEGACY_THEME_CARD_COLOR ? THEME_CARD_COLOR : color;
    }

    /** Palette of the widget in the given theme. */
    Palette palette(boolean night) {
        return night ? palette : dayPalette;
    }

    /** Card colour of the widget in the given theme, {@link #THEME_CARD_COLOR} included. */
    int cardColor(boolean night) {
        return night ? cardColor : dayCardColor;
    }

    /** Whether the card takes the theme's colour in the given theme, see {@link WidgetTheme}. */
    boolean themedCard(boolean night) {
        return cardColor(night) == THEME_CARD_COLOR;
    }

    boolean headerShowsFuel() {
        return headerFuelBar || headerFuel || headerFuelPercent || headerFuelFree;
    }

    /** Enabled tiles in display order. */
    final List<ClimateFunction> functions = new ArrayList<>(DEFAULT_FUNCTIONS);
    /**
     * Functions the {@link ClimateFunction#ALL_OFF} tile switches off, in
     * {@link ClimateFunction} order; never empty.
     */
    final List<ClimateFunction> offTargets = new ArrayList<>(DEFAULT_OFF_TARGETS);
    /** Active level indices, or 1 for a toggle. Independent of each tile's tap cycle. */
    final Map<ClimateFunction, Integer> preset = new EnumMap<>(ClimateFunction.class);
    /**
     * Active levels {@code 1..levelCount} per multi-level function; an absent entry keeps all
     * levels enabled, and any stored array is sorted, non-empty and strictly smaller than the full
     * range.
     */
    final Map<ClimateFunction, int[]> tileLevels = new EnumMap<>(ClimateFunction.class);
    int columns = 6;
    TileStyle tileStyle = TileStyle.TILE;

    Palette palette = Palette.ATLAS;
    boolean semanticTileColors = true;
    boolean filledActive = true;
    IconSet iconSet = IconSet.ATLAS;
    /** {@link #THEME_CARD_COLOR} follows the day and night theme; any other stays as is. */
    int cardColor = THEME_CARD_COLOR;
    /** The day theme's own colours; {@link #palette} and {@link #cardColor} are the night's. */
    Palette dayPalette = Palette.ATLAS;
    int dayCardColor = THEME_CARD_COLOR;
    // Runtime only. The shortcut window owns its background even with launcher sync on.
    boolean panelLayout;
    int cardOpacityPercent = 100;
    /** Tiles, bars, text and icons, over the card; never fully hidden. */
    int contentOpacityPercent = 100;
    /** Screen dp, independent of {@link #scalePercent} and of the card size. */
    int cardRadiusDp = CARD_RADIUS_DEFAULT_DP;
    int cardPaddingDp = 14;
    int tileRadiusPercent = 22;
    int gapDp = 10;
    /** Size of bars, text and spacing; tile width still follows the column count. */
    int scalePercent = SCALE_DEFAULT_PERCENT;

    boolean isEnabled(Block block) {
        switch (block) {
            case INFO:
                return infoEnabled && hasInfoParts();
            case TEMPERATURE:
                return temperatureEnabled;
            case FAN:
                return fanEnabled && hasFanParts();
            default:
                return tilesEnabled && !functions.isEmpty();
        }
    }

    boolean hasInfoParts() {
        return headerCabin || headerOutside || headerShowsFuel() || headerRange;
    }

    boolean hasFanParts() {
        return fanLayout == FanLayout.BAR || fanBar || fanDirections || fanPresets;
    }

    /** Direction buttons of the fan block, in FX11's order. */
    static final ClimateFunction[] FAN_DIRECTIONS = {
            ClimateFunction.BLOW_WINDOW, ClimateFunction.BLOW_FACE, ClimateFunction.BLOW_LEGS
    };

    int fanControlCount() {
        return (fanDirections ? FAN_DIRECTIONS.length : 0)
                + (fanPresets ? ClimateCommands.fanPresets(fanPresetCount).length : 0);
    }

    /** Console fan rows: blowing directions, then auto-fan presets. */
    static final int FAN_ROW_DIRECTIONS = 0;
    static final int FAN_ROW_PRESETS = 1;

    /** Row indexes of the fan button rows, see {@link #FAN_ROW_DIRECTIONS}. */
    List<Integer> fanControlRows() {
        List<Integer> rows = new ArrayList<>();
        if (fanLayout == FanLayout.BAR) {
            return rows;
        }
        if (style != Style.CONSOLE) {
            if (fanControlCount() > 0) {
                rows.add(0);
            }
            return rows;
        }
        if (fanDirections) {
            rows.add(FAN_ROW_DIRECTIONS);
        }
        if (fanPresets && ClimateCommands.fanPresets(fanPresetCount).length > 0) {
            rows.add(FAN_ROW_PRESETS);
        }
        return rows;
    }

    /** Touch cells of a fan button row. */
    int fanControlCells(int row) {
        if (style != Style.CONSOLE) {
            return fanControlCount();
        }
        return row == FAN_ROW_DIRECTIONS ? FAN_DIRECTIONS.length
                : ClimateCommands.fanPresets(fanPresetCount).length;
    }

    /**
     * Console seat order of layouts saved before console tiles were free, mirrored like the
     * cabin: driver side, the wheel, then the passenger side.
     */
    private static final List<ClimateFunction> LEGACY_CONSOLE_SEATS = Arrays.asList(
            ClimateFunction.DRIVER_HEAT, ClimateFunction.DRIVER_VENT,
            ClimateFunction.REAR_LEFT_HEAT, ClimateFunction.WHEEL_HEAT,
            ClimateFunction.REAR_RIGHT_HEAT, ClimateFunction.PASSENGER_VENT,
            ClimateFunction.PASSENGER_HEAT);
    private static final List<ClimateFunction> LEGACY_CONSOLE_GLASS = Arrays.asList(
            ClimateFunction.WINDSHIELD_HEAT, ClimateFunction.DEFROST_MAX,
            ClimateFunction.REAR_DEFROST);

    /** Tile slots row by row in the user's order; {@code null} marks an empty cell. */
    List<ClimateFunction[]> tileRows() {
        List<ClimateFunction[]> rows = new ArrayList<>();
        appendWrapped(rows, functions, 0);
        return rows;
    }

    /**
     * Console layouts used to group tiles (climate modes, glass, mirrored seats) whatever the
     * saved order; puts the saved order into that sequence so they open looking the same.
     */
    private void adoptLegacyConsoleOrder() {
        List<ClimateFunction> climate = new ArrayList<>();
        List<ClimateFunction> glass = new ArrayList<>();
        for (ClimateFunction function : functions) {
            if (LEGACY_CONSOLE_GLASS.contains(function)) {
                glass.add(function);
            } else if (!LEGACY_CONSOLE_SEATS.contains(function)) {
                climate.add(function);
            }
        }
        List<ClimateFunction> ordered = new ArrayList<>(climate);
        ordered.addAll(glass);
        for (ClimateFunction function : LEGACY_CONSOLE_SEATS) {
            if (functions.contains(function)) {
                ordered.add(function);
            }
        }
        functions.clear();
        functions.addAll(ordered);
    }

    /** Wraps the functions into new rows; returns the cells used in the last row. */
    private int appendWrapped(List<ClimateFunction[]> rows, List<ClimateFunction> items,
            int used) {
        for (ClimateFunction function : items) {
            if (used == 0 || used == columns) {
                rows.add(new ClimateFunction[columns]);
                used = 0;
            }
            rows.get(rows.size() - 1)[used++] = function;
        }
        return used;
    }

    void setEnabled(Block block, boolean enabled) {
        switch (block) {
            case INFO:
                infoEnabled = enabled;
                break;
            case TEMPERATURE:
                temperatureEnabled = enabled;
                break;
            case FAN:
                fanEnabled = enabled;
                break;
            default:
                tilesEnabled = enabled;
                break;
        }
    }

    List<Block> visibleBlocks() {
        List<Block> visible = new ArrayList<>();
        for (Block block : blockOrder) {
            if (isEnabled(block)) {
                visible.add(block);
            }
        }
        return visible;
    }

    void moveBlock(Block block, int direction) {
        move(blockOrder, block, direction);
    }

    void moveFunction(ClimateFunction function, int direction) {
        move(functions, function, direction);
    }

    /**
     * Drops a dragged tile onto a slot of {@link #tileRows()}: it takes the place of the tile
     * there, or goes last on an empty slot.
     *
     * @return whether the order changed
     */
    boolean dropTile(ClimateFunction function, int row, int column) {
        List<ClimateFunction[]> rows = tileRows();
        if (!functions.contains(function) || row < 0
                || row >= rows.size() || column < 0 || column >= columns) {
            return false;
        }
        ClimateFunction target = rows.get(row)[column];
        if (target == function) {
            return false;
        }
        int index;
        if (target == null) {
            index = functions.size() - 1;
        } else {
            index = functions.indexOf(target);
        }
        if (functions.indexOf(function) == index) {
            return false;
        }
        functions.remove(function);
        functions.add(index, function);
        return true;
    }

    void setFunctionEnabled(ClimateFunction function, boolean enabled) {
        if (enabled && !functions.contains(function)) {
            functions.add(function);
        } else if (!enabled) {
            functions.remove(function);
        }
    }

    /** Adds or removes a «switch off» target; the last one stays. */
    void setOffTarget(ClimateFunction function, boolean enabled) {
        if (enabled && function.canSwitchOff() && !offTargets.contains(function)) {
            offTargets.add(function);
            Collections.sort(offTargets);
        } else if (!enabled && offTargets.size() > 1) {
            offTargets.remove(function);
        }
    }

    void setPresetLevel(ClimateFunction function, int level) {
        if (level == 0) {
            preset.remove(function);
        } else if (function.canSwitchOff() && level > 0
                && level <= Math.max(1, function.levelCount())) {
            // Heating and ventilation cannot run together on the same seat.
            if (function == ClimateFunction.DRIVER_HEAT) preset.remove(ClimateFunction.DRIVER_VENT);
            if (function == ClimateFunction.DRIVER_VENT) preset.remove(ClimateFunction.DRIVER_HEAT);
            if (function == ClimateFunction.PASSENGER_HEAT) preset.remove(ClimateFunction.PASSENGER_VENT);
            if (function == ClimateFunction.PASSENGER_VENT) preset.remove(ClimateFunction.PASSENGER_HEAT);
            preset.put(function, level);
        }
    }

    String presetSpec() {
        java.util.StringJoiner spec = new java.util.StringJoiner(",");
        preset.forEach((function, level) -> spec.add(function.name() + "=" + level));
        return spec.toString();
    }

    void readPreset(String spec) {
        preset.clear();
        for (String item : spec.split(",")) {
            int split = item.indexOf('=');
            if (split < 1) continue;
            ClimateFunction function = ClimateFunction.fromName(item.substring(0, split));
            if (function == null) continue;
            try {
                setPresetLevel(function, Integer.parseInt(item.substring(split + 1)));
            } catch (NumberFormatException ignored) {
                // Keep the remaining valid entries from an imported layout.
            }
        }
    }

    boolean hasCustomLevels(ClimateFunction function) {
        return function != null && tileLevels.containsKey(function);
    }

    /** Enabled active levels {@code 1..levelCount()} in ascending order. */
    int[] activeLevels(ClimateFunction function) {
        if (function == null || !function.hasLevels()) {
            return new int[0];
        }
        int[] custom = tileLevels.get(function);
        return custom != null ? custom.clone() : function.allLevels();
    }

    boolean isTileLevelEnabled(ClimateFunction function, int level) {
        if (function == null || !function.hasLevels()
                || level < 1 || level > function.levelCount()) {
            return false;
        }
        int[] custom = tileLevels.get(function);
        if (custom == null) {
            return true;
        }
        for (int candidate : custom) {
            if (candidate == level) {
                return true;
            }
        }
        return false;
    }

    void setTileLevels(ClimateFunction function, int... levels) {
        if (function == null || !function.hasLevels()) {
            return;
        }
        int[] normalized = function.normalizeLevels(levels);
        if (normalized == null) {
            return;
        }
        if (normalized.length == function.levelCount()) {
            tileLevels.remove(function);
        } else {
            tileLevels.put(function, normalized);
        }
    }

    /** Enables or disables {@code level} for {@code function}, keeping at least one active. */
    boolean setTileLevel(ClimateFunction function, int level, boolean enabled) {
        if (function == null || !function.hasLevels()
                || level < 1 || level > function.levelCount()) {
            return false;
        }
        if (isTileLevelEnabled(function, level) == enabled) {
            return false;
        }
        int[] current = activeLevels(function);
        if (!enabled && current.length <= 1) {
            return false;
        }
        int[] updated;
        if (enabled) {
            updated = Arrays.copyOf(current, current.length + 1);
            updated[current.length] = level;
        } else {
            updated = new int[current.length - 1];
            int out = 0;
            for (int value : current) {
                if (value != level) {
                    updated[out++] = value;
                }
            }
        }
        setTileLevels(function, updated);
        return true;
    }

    WidgetConfig copy() {
        WidgetConfig copy = fromJson(toJson());
        copy.fanPresetCount = fanPresetCount;
        copy.keptWhenOff = keptWhenOff;
        copy.panelLayout = panelLayout;
        copy.fuelMultiplier = fuelMultiplier;
        copy.fuelOffset = fuelOffset;
        copy.headerCarAspect = headerCarAspect;
        return copy;
    }

    String toJson() {
        try {
            JSONObject json = new JSONObject();
            json.put("version", VERSION);
            JSONArray order = new JSONArray();
            for (Block block : blockOrder) {
                order.put(block.name());
            }
            json.put("blockOrder", order);
            json.put("infoEnabled", infoEnabled);
            json.put("temperatureEnabled", temperatureEnabled);
            json.put("fanEnabled", fanEnabled);
            json.put("tilesEnabled", tilesEnabled);
            json.put("temperatureZones", temperatureZones.name());
            json.put("headerAlign", headerAlign.name());
            json.put("headerCar", headerCar);
            json.put("headerCarColor", headerCarColor);
            json.put("headerCarOpacityPercent", headerCarOpacityPercent);
            json.put("headerTextScalePercent", headerTextScalePercent);
            json.put("headerCabin", headerCabin);
            json.put("headerOutside", headerOutside);
            json.put("headerValuesRight", headerValuesRight);
            json.put("headerFuelBar", headerFuelBar);
            json.put("headerFuelBarThemed", headerFuelBarThemed);
            json.put("headerFuel", headerFuel);
            json.put("headerFuelPercent", headerFuelPercent);
            json.put("headerFuelFree", headerFuelFree);
            json.put("headerRange", headerRange);
            json.put("temperatureLayout", temperatureLayout.name());
            json.put("temperatureButtons", temperatureButtons);
            json.put("fanButtons", fanButtons);
            json.put("fanBar", fanBar);
            json.put("fanDirections", fanDirections);
            json.put("fanPresets", fanPresets);
            json.put("fanLayout", fanLayout.name());
            json.put("fanAuto", fanAuto);
            json.put("fanLabels", fanLabels);
            json.put("cardLayout", cardLayout.name());
            json.put("style", style.name());
            JSONArray tiles = new JSONArray();
            for (ClimateFunction function : functions) {
                tiles.put(function.name());
            }
            json.put("functions", tiles);
            JSONArray off = new JSONArray();
            for (ClimateFunction function : offTargets) {
                off.put(function.name());
            }
            if (!preset.isEmpty()) {
                json.put("preset", presetSpec());
            }
            json.put("offTargets", off);
            if (!tileLevels.isEmpty()) {
                JSONObject levels = new JSONObject();
                for (Map.Entry<ClimateFunction, int[]> entry : tileLevels.entrySet()) {
                    JSONArray array = new JSONArray();
                    for (int level : entry.getValue()) {
                        array.put(level);
                    }
                    levels.put(entry.getKey().name(), array);
                }
                json.put("tileLevels", levels);
            }
            json.put("columns", columns);
            json.put("tileStyle", tileStyle.name());
            json.put("palette", palette.name());
            json.put("semanticTileColors", semanticTileColors);
            json.put("filledActive", filledActive);
            json.put("iconSet", iconSet.name());
            json.put("cardColor", cardColor);
            json.put("dayPalette", dayPalette.name());
            json.put("dayCardColor", dayCardColor);
            json.put("cardOpacityPercent", cardOpacityPercent);
            json.put("contentOpacityPercent", contentOpacityPercent);
            json.put("cardRadiusDp", cardRadiusDp);
            json.put("cardPaddingDp", cardPaddingDp);
            json.put("tileRadiusPercent", tileRadiusPercent);
            json.put("gapDp", gapDp);
            json.put("scalePercent", scalePercent);
            return json.toString();
        } catch (JSONException error) {
            throw new IllegalStateException(error);
        }
    }

    static WidgetConfig fromJson(String raw) {
        WidgetConfig config = new WidgetConfig();
        if (raw == null || raw.isEmpty()) {
            return config;
        }
        JSONObject json;
        try {
            json = new JSONObject(raw);
        } catch (JSONException error) {
            return config;
        }
        JSONArray order = json.optJSONArray("blockOrder");
        if (order != null) {
            List<Block> parsed = new ArrayList<>();
            for (int index = 0; index < order.length(); index++) {
                Block block = enumValue(Block.class, order.optString(index), null);
                if (block != null && !parsed.contains(block)) {
                    parsed.add(block);
                }
            }
            int temperature = parsed.indexOf(Block.TEMPERATURE);
            if (!parsed.contains(Block.INFO) && temperature >= 0) {
                // The sensor line used to head the temperature block.
                parsed.add(temperature, Block.INFO);
            }
            for (Block block : Block.values()) {
                if (!parsed.contains(block)) {
                    parsed.add(block);
                }
            }
            config.blockOrder.clear();
            config.blockOrder.addAll(parsed);
        }
        config.temperatureEnabled = json.optBoolean("temperatureEnabled", config.temperatureEnabled);
        config.fanEnabled = json.optBoolean("fanEnabled", config.fanEnabled);
        config.tilesEnabled = json.optBoolean("tilesEnabled", config.tilesEnabled);
        config.temperatureZones = enumValue(TempZones.class, json.optString("temperatureZones"),
                json.optBoolean("temperatureDual") ? TempZones.BOTH : TempZones.DRIVER);
        config.headerAlign = enumValue(HeaderAlign.class, json.optString("headerAlign"),
                config.headerAlign);
        if (json.has("headerCar") && json.opt("headerCar") instanceof Boolean) {
            config.headerCar = json.optBoolean("headerCar", false);
        } else if (json.has("headerCarImage")) {
            String image = json.optString("headerCarImage", "NONE");
            config.headerCar = !"NONE".equals(image) && !image.isEmpty();
        } else {
            // Oldest builds stored OFF / LEFT / RIGHT.
            String legacy = json.optString("headerCar", "OFF");
            config.headerCar = "LEFT".equals(legacy) || "RIGHT".equals(legacy)
                    || "true".equalsIgnoreCase(legacy);
        }
        config.headerCarColor = json.optString("headerCarColor", "");
        config.headerCarOpacityPercent = clamp(json.optInt("headerCarOpacityPercent",
                HEADER_CAR_OPACITY_DEFAULT), HEADER_CAR_OPACITY_MIN, HEADER_CAR_OPACITY_MAX);
        config.headerTextScalePercent = clamp(json.optInt("headerTextScalePercent",
                HEADER_TEXT_SCALE_DEFAULT), HEADER_TEXT_SCALE_MIN, HEADER_TEXT_SCALE_MAX);
        // Both temperatures used to share one switch.
        boolean temperatures = json.optBoolean("headerTemperatures", true);
        config.headerCabin = json.optBoolean("headerCabin", temperatures);
        config.headerOutside = json.optBoolean("headerOutside", temperatures);
        config.headerValuesRight = json.optBoolean("headerValuesRight", false);
        config.headerFuelBar = json.optBoolean("headerFuelBar", false);
        config.headerFuelBarThemed = json.optBoolean("headerFuelBarThemed", true);
        config.headerFuel = json.optBoolean("headerFuel", config.headerFuel);
        config.headerFuelPercent = json.optBoolean("headerFuelPercent", config.headerFuelPercent);
        config.headerFuelFree = json.optBoolean("headerFuelFree", config.headerFuelFree);
        config.headerRange = json.optBoolean("headerRange", config.headerRange);
        if (json.optInt("version", 1) < 3) {
            // The temperature block held the sensor line and the bar; each is a block now.
            config.infoEnabled = config.temperatureEnabled
                    && json.optBoolean("temperatureHeader", true);
            config.temperatureEnabled = config.temperatureEnabled
                    && json.optBoolean("temperatureBar", true);
            boolean onlyTemperatures = !config.headerShowsFuel();
            config.headerCabin |= onlyTemperatures;
            config.headerOutside |= onlyTemperatures;
        } else {
            config.infoEnabled = json.optBoolean("infoEnabled", config.infoEnabled);
        }
        config.temperatureLayout = enumValue(TempLayout.class,
                json.optString("temperatureLayout"), config.temperatureLayout);
        config.temperatureButtons = json.optBoolean("temperatureButtons",
                config.temperatureButtons);
        config.fanButtons = json.optBoolean("fanButtons", config.fanButtons);
        if (json.has("fanBar")) {
            config.fanBar = json.optBoolean("fanBar", config.fanBar);
            config.fanDirections = json.optBoolean("fanDirections", config.fanDirections);
            config.fanPresets = json.optBoolean("fanPresets", config.fanPresets);
        } else if (json.has("fanStyle")) {
            // Layouts saved before the combined fan block keep their single part.
            boolean presets = "PRESETS".equals(json.optString("fanStyle"));
            config.fanBar = !presets;
            config.fanPresets = presets;
            config.fanDirections = false;
        }
        // Layouts saved before the bar layout keep their rows.
        config.fanLayout = enumValue(FanLayout.class, json.optString("fanLayout"),
                FanLayout.ROWS);
        config.fanAuto = json.optBoolean("fanAuto", config.fanAuto);
        config.fanLabels = json.optBoolean("fanLabels", config.fanLabels);
        config.cardLayout = enumValue(CardLayout.class, json.optString("cardLayout"),
                config.cardLayout);
        config.style = enumValue(Style.class, json.optString("style"), config.style);
        JSONArray tiles = json.optJSONArray("functions");
        if (tiles != null) {
            config.functions.clear();
            for (int index = 0; index < tiles.length(); index++) {
                ClimateFunction function = ClimateFunction.fromName(tiles.optString(index));
                if (function != null && !config.functions.contains(function)) {
                    config.functions.add(function);
                }
            }
        }
        config.readPreset(json.optString("preset", ""));
        JSONArray off = json.optJSONArray("offTargets");
        if (off != null) {
            List<ClimateFunction> parsed = new ArrayList<>();
            for (int index = 0; index < off.length(); index++) {
                ClimateFunction function = ClimateFunction.fromName(off.optString(index));
                if (function != null && function.canSwitchOff() && !parsed.contains(function)) {
                    parsed.add(function);
                }
            }
            if (!parsed.isEmpty()) {
                Collections.sort(parsed);
                config.offTargets.clear();
                config.offTargets.addAll(parsed);
            }
        }
        JSONObject levelsJson = json.optJSONObject("tileLevels");
        if (levelsJson != null) {
            Iterator<String> keys = levelsJson.keys();
            while (keys.hasNext()) {
                String name = keys.next();
                ClimateFunction function = ClimateFunction.fromName(name);
                if (function == null || !function.hasLevels()) {
                    continue;
                }
                JSONArray array = levelsJson.optJSONArray(name);
                if (array == null) {
                    continue;
                }
                int max = function.levelCount();
                int[] parsed = new int[array.length()];
                int count = 0;
                for (int index = 0; index < array.length(); index++) {
                    int value = array.optInt(index, -1);
                    if (value >= 1 && value <= max) {
                        parsed[count++] = value;
                    }
                }
                if (count > 0) {
                    config.setTileLevels(function, Arrays.copyOf(parsed, count));
                }
            }
        }
        if (config.style == Style.CONSOLE && json.optInt("version", 1) < 2) {
            config.adoptLegacyConsoleOrder();
        }
        config.columns = clamp(json.optInt("columns", config.columns), COLUMNS_MIN, COLUMNS_MAX);
        config.tileStyle = enumValue(TileStyle.class, json.optString("tileStyle"),
                config.tileStyle);
        config.palette = enumValue(Palette.class, json.optString("palette"), config.palette);
        if (json.has("semanticTileColors")) {
            config.semanticTileColors = json.optBoolean("semanticTileColors", true);
        } else {
            config.semanticTileColors = config.palette == Palette.SEMANTIC
                    || config.palette == Palette.ATLAS;
        }
        config.filledActive = json.optBoolean("filledActive", config.filledActive);
        config.iconSet = enumValue(IconSet.class, json.optString("iconSet"), config.iconSet);
        int version = json.optInt("version", 1);
        config.cardColor = savedCardColor(json.optInt("cardColor", config.cardColor), version);
        if (version < 5) {
            // One colour set: a picked colour stayed in both themes.
            config.dayPalette = config.palette;
            config.dayCardColor = config.cardColor;
        } else {
            config.dayPalette = enumValue(Palette.class, json.optString("dayPalette"),
                    config.dayPalette);
            config.dayCardColor = savedCardColor(
                    json.optInt("dayCardColor", config.dayCardColor), version);
        }
        config.cardOpacityPercent = clamp(json.optInt("cardOpacityPercent",
                config.cardOpacityPercent), 0, 100);
        config.contentOpacityPercent = clamp(json.optInt("contentOpacityPercent",
                config.contentOpacityPercent), CONTENT_OPACITY_MIN_PERCENT, 100);
        config.cardPaddingDp = clamp(json.optInt("cardPaddingDp", config.cardPaddingDp),
                PADDING_MIN_DP, PADDING_MAX_DP);
        config.tileRadiusPercent = clamp(json.optInt("tileRadiusPercent",
                config.tileRadiusPercent), 0, TILE_RADIUS_MAX_PERCENT);
        config.gapDp = clamp(json.optInt("gapDp", config.gapDp), GAP_MIN_DP, GAP_MAX_DP);
        config.scalePercent = clamp(json.optInt("scalePercent", SCALE_LEGACY_PERCENT),
                SCALE_MIN_PERCENT, SCALE_MAX_PERCENT);
        if (json.optInt("version", 1) < 4) {
            // The radius used to grow with the widget scale; keep the corners users saw.
            config.cardRadiusDp = Math.round(json.optInt("cardRadiusDp", CARD_RADIUS_LEGACY_DP)
                    * config.scalePercent / 100f);
        } else {
            config.cardRadiusDp = json.optInt("cardRadiusDp", config.cardRadiusDp);
        }
        config.cardRadiusDp = clamp(config.cardRadiusDp, 0, CARD_RADIUS_MAX_DP);
        return config;
    }

    private static <T> void move(List<T> list, T item, int direction) {
        int index = list.indexOf(item);
        int target = index + direction;
        if (index < 0 || target < 0 || target >= list.size()) {
            return;
        }
        list.remove(index);
        list.add(target, item);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static <E extends Enum<E>> E enumValue(Class<E> type, String name, E fallback) {
        if (name == null || name.isEmpty()) {
            return fallback;
        }
        try {
            return Enum.valueOf(type, name);
        } catch (IllegalArgumentException error) {
            return fallback;
        }
    }
}
