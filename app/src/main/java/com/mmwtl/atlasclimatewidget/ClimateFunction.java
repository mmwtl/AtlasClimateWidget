package com.mmwtl.atlasclimatewidget;

import java.util.Arrays;

/** A climate function that can be placed on the widget as a tile. */
enum ClimateFunction {
    POWER(R.string.fn_power, R.string.fn_power_short, Tone.NEUTRAL,
            Spec.toggle(Hvac.POWER, Gib.AREA_GLOBAL, 1, 0).icon(R.drawable.ic_power)),
    AUTO(R.string.fn_auto, R.string.fn_auto_short, Tone.NEUTRAL,
            Spec.toggle(Hvac.AUTO, Hvac.ZONE_DRIVER, 1, 0).glyph("AUTO")
                    .oem(R.drawable.ic_oem_auto).oemScale(1.14f)),
    AC(R.string.fn_ac, R.string.fn_ac_short, Tone.COOL,
            Spec.toggle(Hvac.AC, Gib.AREA_GLOBAL, 1, 0).glyph("A/C").oem(R.drawable.ic_oem_ac)),
    AC_MAX(R.string.fn_ac_max, R.string.fn_ac_max_short, Tone.COOL,
            Spec.toggle(Hvac.AC_MAX, Gib.AREA_GLOBAL, 1, 0).icon(R.drawable.ic_oem_ac_max)
                    .oem(R.drawable.ic_oem_ac_max)),
    RECIRCULATION(R.string.fn_recirculation, R.string.fn_recirculation_short, Tone.NEUTRAL,
            Spec.toggle(Hvac.CIRCULATION, Gib.AREA_GLOBAL,
                    Hvac.CIRCULATION_INNER, Hvac.CIRCULATION_OUTSIDE)
                    .icons(R.drawable.ic_fn_outside_air, R.drawable.ic_oem_recirculation)
                    .oem(R.drawable.ic_oem_outside_air, R.drawable.ic_oem_recirculation)),
    WINDSHIELD_HEAT(R.string.fn_windshield_heat, R.string.fn_windshield_heat_short, Tone.WARM,
            Spec.toggle(Spec.MODEL_WINDSHIELD, Gib.AREA_GLOBAL, 1, 0)
                    .icon(R.drawable.ic_fn_windshield_heat)
                    .oem(R.drawable.ic_oem_windshield_heat)),
    DEFROST_MAX(R.string.fn_defrost_max, R.string.fn_defrost_max_short, Tone.NEUTRAL,
            Spec.toggle(Hvac.DEFROST_FRONT_MAX, Gib.AREA_GLOBAL, 1, 0)
                    .icon(R.drawable.ic_fn_max_defrost)
                    .oem(R.drawable.ic_oem_front_defrost)),
    REAR_DEFROST(R.string.fn_rear_defrost, R.string.fn_rear_defrost_short, Tone.WARM,
            Spec.toggle(Hvac.DEFROST_REAR, Gib.AREA_GLOBAL, 1, 0)
                    .icon(R.drawable.ic_fn_rear_defrost)
                    .oem(R.drawable.ic_oem_rear_defrost)),
    MIRROR_DEFROST(R.string.fn_mirror_defrost, R.string.fn_mirror_defrost_short, Tone.WARM,
            Spec.toggle(Hvac.MIRROR_DEFROST, Gib.AREA_GLOBAL, 1, 0)
                    .icon(R.drawable.ic_fn_mirror_defrost)),
    WHEEL_HEAT(R.string.fn_wheel_heat, R.string.fn_wheel_heat_short, Tone.WARM,
            Spec.level(Hvac.STEERING_WHEEL_HEAT, Gib.AREA_GLOBAL, Hvac.STEERING_HEAT_LEVELS)
                    .icons(R.drawable.ic_fn_wheel_heat_0, R.drawable.ic_fn_wheel_heat_1,
                            R.drawable.ic_fn_wheel_heat_2, R.drawable.ic_fn_wheel_heat_3)
                    .oem(R.drawable.ic_oem_wheel_heat_0, R.drawable.ic_oem_wheel_heat_1,
                            R.drawable.ic_oem_wheel_heat_2, R.drawable.ic_oem_wheel_heat_3)),
    DRIVER_HEAT(R.string.fn_driver_heat, R.string.fn_driver_heat_short, Tone.WARM,
            Spec.level(Hvac.SEAT_HEATING, Hvac.ZONE_DRIVER, Hvac.SEAT_HEAT_LEVELS)
                    .icons(DriverIcons.HEAT)
                    .oem(DriverIcons.OEM_HEAT)),
    PASSENGER_HEAT(R.string.fn_passenger_heat, R.string.fn_passenger_heat_short, Tone.WARM,
            Spec.level(Hvac.SEAT_HEATING, Hvac.ZONE_PASSENGER, Hvac.SEAT_HEAT_LEVELS)
                    .icons(PassengerIcons.HEAT)
                    .oem(PassengerIcons.OEM_HEAT)),
    DRIVER_VENT(R.string.fn_driver_vent, R.string.fn_driver_vent_short, Tone.COOL,
            Spec.level(Hvac.SEAT_VENTILATION, Hvac.ZONE_DRIVER, Hvac.SEAT_VENT_LEVELS)
                    .icons(DriverIcons.VENT)
                    .oem(DriverIcons.OEM_VENT)),
    PASSENGER_VENT(R.string.fn_passenger_vent, R.string.fn_passenger_vent_short, Tone.COOL,
            Spec.level(Hvac.SEAT_VENTILATION, Hvac.ZONE_PASSENGER, Hvac.SEAT_VENT_LEVELS)
                    .icons(PassengerIcons.VENT)
                    .oem(PassengerIcons.OEM_VENT)),
    REAR_LEFT_HEAT(R.string.fn_rear_left_heat, R.string.fn_rear_left_heat_short, Tone.WARM,
            Spec.level(Hvac.SEAT_HEATING, Hvac.ZONE_REAR_LEFT, Hvac.SEAT_HEAT_LEVELS)
                    .icons(DriverIcons.HEAT)
                    .oem(R.drawable.ic_oem_rear_seat_left)),
    REAR_RIGHT_HEAT(R.string.fn_rear_right_heat, R.string.fn_rear_right_heat_short, Tone.WARM,
            Spec.level(Hvac.SEAT_HEATING, Hvac.ZONE_REAR_RIGHT, Hvac.SEAT_HEAT_LEVELS)
                    .icons(PassengerIcons.HEAT)
                    .oem(R.drawable.ic_oem_rear_seat_right)),
    SUNROOF(R.string.fn_sunroof, R.string.fn_sunroof_short, Tone.NEUTRAL,
            Spec.position(Hvac.WINDOW_POS, Hvac.ZONE_SUNROOF, Hvac.SUNROOF_POSITIONS)
                    .levelNames(R.string.level_sunroof_airing, 0, 0)
                    .icon(R.drawable.ic_fn_sunroof)),
    SUNSHADE(R.string.fn_sunshade, R.string.fn_sunshade_short, Tone.NEUTRAL,
            Spec.position(Hvac.WINDOW_POS, Hvac.ZONE_SUNSHADE, Hvac.SUNSHADE_POSITIONS)
                    .icon(R.drawable.ic_fn_sunshade)),
    BLOW_FACE(R.string.fn_blow_face, R.string.fn_blow_face_short, Tone.NEUTRAL,
            Spec.blow(ClimateCommands.BLOW_FACE).icon(R.drawable.ic_blow_face)
                    .oem(R.drawable.ic_oem_blow_face)),
    BLOW_LEGS(R.string.fn_blow_legs, R.string.fn_blow_legs_short, Tone.NEUTRAL,
            Spec.blow(ClimateCommands.BLOW_LEGS).icon(R.drawable.ic_blow_legs)
                    .oem(R.drawable.ic_oem_blow_legs)),
    BLOW_WINDOW(R.string.fn_blow_window, R.string.fn_blow_window_short, Tone.NEUTRAL,
            Spec.blow(ClimateCommands.BLOW_WINDOW).icon(R.drawable.ic_blow_window)
                    .oem(R.drawable.ic_oem_blow_window)),
    FAN_SOFT(R.string.fn_fan_soft, R.string.fn_fan_soft_short, Tone.NEUTRAL,
            Spec.select(Hvac.AUTO_FAN_SETTING, Hvac.ZONE_ROW_1_ALL, Hvac.AUTO_FAN_QUIETER, 1)
                    .icon(R.drawable.ic_fan).oem(R.drawable.ic_oem_fan)),
    FAN_NORMAL(R.string.fn_fan_normal, R.string.fn_fan_normal_short, Tone.NEUTRAL,
            Spec.select(Hvac.AUTO_FAN_SETTING, Hvac.ZONE_ROW_1_ALL, Hvac.AUTO_FAN_NORMAL, 2)
                    .icon(R.drawable.ic_fan).oem(R.drawable.ic_oem_fan)),
    FAN_STRONG(R.string.fn_fan_strong, R.string.fn_fan_strong_short, Tone.NEUTRAL,
            Spec.select(Hvac.AUTO_FAN_SETTING, Hvac.ZONE_ROW_1_ALL, Hvac.AUTO_FAN_HIGHER, 3)
                    .icon(R.drawable.ic_fan).oem(R.drawable.ic_oem_fan)),
    TEMP_SYNC(R.string.fn_temp_sync, R.string.fn_temp_sync_short, Tone.NEUTRAL,
            Spec.toggle(Hvac.TEMP_DUAL, Gib.AREA_GLOBAL, 1, 0).glyph("SYNC")),
    ECO(R.string.fn_eco, R.string.fn_eco_short, Tone.NEUTRAL,
            Spec.toggle(Hvac.ECO, Gib.AREA_GLOBAL, 1, 0).glyph("ECO").oem(R.drawable.ic_oem_eco)),
    IONIZER(R.string.fn_ionizer, R.string.fn_ionizer_short, Tone.NEUTRAL,
            Spec.toggle(Hvac.IONIZER, Gib.AREA_GLOBAL, 1, 0).glyph("ION")),
    ME_HOT(R.string.fn_me_hot, R.string.fn_me_hot_short, Tone.COOL,
            Spec.action("ME_HOT").icon(R.drawable.ic_fn_me_hot)),
    ME_COLD(R.string.fn_me_cold, R.string.fn_me_cold_short, Tone.WARM,
            Spec.action("ME_COLD").icon(R.drawable.ic_fn_me_cold)),
    CLIMATE_MENU(R.string.fn_climate_menu, R.string.fn_climate_menu_short, Tone.NEUTRAL,
            Spec.action("CLIMATE_MENU").icon(R.drawable.ic_fn_climate)),
    INTERIOR_LIGHT(R.string.fn_interior_light, R.string.fn_interior_light_short, Tone.NEUTRAL,
            Spec.toggle(Hvac.READING_LIGHT, Hvac.ZONE_PASSENGER, 1, 0)
                    .writeAreas(Hvac.READING_LIGHT_ZONES).body()
                    .icon(R.drawable.ic_fn_interior_light)),
    HEADLIGHTS(R.string.fn_headlights, R.string.fn_headlights_short, Tone.NEUTRAL,
            Spec.level(Hvac.EXTERIOR_LIGHT, Gib.AREA_GLOBAL, Hvac.EXTERIOR_LIGHT_LEVELS).body()
                    .models(CarModel.PREFACE)
                    .levelNames(R.string.level_headlights_pos, R.string.level_headlights_low,
                            R.string.level_headlights_auto)
                    .icons(R.drawable.ic_fn_light, R.drawable.ic_fn_light_pos,
                            R.drawable.ic_fn_light_low, R.drawable.ic_fn_light_auto)),
    TRUNK(R.string.fn_trunk, R.string.fn_trunk_short, Tone.NEUTRAL,
            Spec.toggle(Hvac.DOOR, Hvac.ZONE_TRUNK, 1, 0).body()
                    .icon(R.drawable.ic_fn_trunk)),
    MIRRORS(R.string.fn_mirrors, R.string.fn_mirrors_short, Tone.NEUTRAL,
            Spec.toggle(Hvac.FOLD_REAR_MIRROR, Gib.AREA_GLOBAL, 1, 0).body()
                    .icon(R.drawable.ic_fn_mirrors)),
    WIPERS(R.string.fn_wipers, R.string.fn_wipers_short, Tone.NEUTRAL,
            Spec.toggle(Hvac.WINDSCREEN_SERVICE_POSITION, Hvac.ZONE_DRIVER, 1, 0).body()
                    .icon(R.drawable.ic_fn_wipers)),
    TRACTION(R.string.fn_traction, R.string.fn_traction_short, Tone.NEUTRAL,
            Spec.toggle(Hvac.ESC_SPORT_MODE, Gib.AREA_GLOBAL, 1, 0).body()
                    .icon(R.drawable.ic_fn_antibuks)),
    START_STOP(R.string.fn_start_stop, R.string.fn_start_stop, Tone.NEUTRAL,
            Spec.toggle(Hvac.ENGINE_STOP_START, Gib.AREA_GLOBAL, 1, 0).body()
                    .icon(R.drawable.ic_fn_start_stop)),
    AUTO_HOLD(R.string.fn_auto_hold, R.string.fn_auto_hold, Tone.NEUTRAL,
            Spec.toggle(Hvac.AUTO_HOLD, Gib.AREA_GLOBAL, 1, 0).body()
                    .icon(R.drawable.ic_fn_auto_hold)),
    HDC(R.string.fn_hdc, R.string.fn_hdc_short, Tone.NEUTRAL,
            Spec.toggle(Hvac.HDC_SWITCH, Gib.AREA_GLOBAL, 1, 0).body()
                    .icon(R.drawable.ic_fn_hdc)
                    .oem(R.drawable.ic_geely_hdc).oemScale(1.30f)),
    SEAT_MEMORY(R.string.fn_seat_memory, R.string.fn_seat_memory_short, Tone.NEUTRAL,
            Spec.action("SEAT_MEMORY").models(CarModel.ATLAS, CarModel.CITYRAY)
                    .icon(R.drawable.ic_fn_seat_memory)),
    SEAT_SETTINGS2(R.string.fn_seat_settings2, R.string.fn_seat_memory_short, Tone.NEUTRAL,
            Spec.action("SEAT_SETTINGS2").icon(R.drawable.ic_fn_seat_memory)),
    PRESET(R.string.fn_preset, R.string.fn_preset, Tone.NEUTRAL,
            Spec.group().icon(R.drawable.ic_fn_preset)),
    /** Switches off the widget's chosen functions, see {@link WidgetConfig#offTargets}. */
    ALL_OFF(R.string.fn_all_off, R.string.fn_all_off_short, Tone.NEUTRAL,
            Spec.group().glyph("ALL\nOFF"));

    enum Kind {
        TOGGLE,
        LEVEL,
        /** A float percentage stepped through {@link #levels}, such as the sunroof. */
        POSITION,
        BLOW,
        SELECT,
        ACTION,
        /** Controls several other functions at once. */
        GROUP
    }

    /** Colour family used by the "by meaning" palette. */
    enum Tone {
        NEUTRAL,
        WARM,
        COOL
    }

    final int titleRes;
    final int shortRes;
    final Tone tone;
    final Kind kind;
    final int area;
    final int onValue;
    final int offValue;
    final int[] levels;
    final int blowBit;
    final int rank;
    final String carFunction;
    /** Areas a toggle writes, for a light switched in every zone; null writes {@link #area}. */
    final int[] writeAreas;
    /**
     * A body function from GInputBridge rather than a climate one: «switch off all» skips it
     * and its levels always step upwards.
     */
    final boolean body;
    /** Car models that have the function; null for all of them. */
    private final CarModel[] models;
    final String glyph;
    final int iconRes;
    final int[] levelIcons;
    final int[] levelNames;
    private final int[] oemIcons;
    private final float oemScale;
    private final int propertyId;

    ClimateFunction(int titleRes, int shortRes, Tone tone, Spec spec) {
        this.titleRes = titleRes;
        this.shortRes = shortRes;
        this.tone = tone;
        this.kind = spec.kind;
        this.propertyId = spec.propertyId;
        this.area = spec.area;
        this.onValue = spec.onValue;
        this.offValue = spec.offValue;
        this.levels = spec.levels;
        this.blowBit = spec.blowBit;
        this.rank = spec.rank;
        this.carFunction = spec.carFunction;
        this.writeAreas = spec.writeAreas;
        this.body = spec.body;
        this.models = spec.models;
        this.glyph = spec.glyph;
        this.iconRes = spec.iconRes;
        this.levelIcons = spec.levelIcons;
        this.levelNames = spec.levelNames;
        this.oemIcons = spec.oemIcons;
        this.oemScale = spec.oemScale;
    }

    /**
     * Drawable for the tile at {@code level}, or 0 when the tile shows its text glyph. The OEM
     * set falls back to the Atlas icon for functions the head unit has no icon for.
     */
    int icon(WidgetConfig.IconSet set, int level) {
        int[] icons = set == WidgetConfig.IconSet.OEM && oemIcons != null ? oemIcons : levelIcons;
        if (icons == null) {
            return glyph != null ? 0 : iconRes;
        }
        return icons[Math.max(0, Math.min(icons.length - 1, level))];
    }

    /** How much larger than the glyph box {@link #icon} is drawn for this set. */
    float iconScale(WidgetConfig.IconSet set) {
        return set == WidgetConfig.IconSet.OEM && oemIcons != null ? oemScale : 1f;
    }

    int propertyId(CarModel model) {
        return propertyId == Spec.MODEL_WINDSHIELD ? model.windshieldHeatId : propertyId;
    }

    boolean hasProperty() {
        return kind != Kind.ACTION && kind != Kind.GROUP;
    }

    /** Whether the car model has this function, as GInputBridge restricts its car functions. */
    boolean isAvailableFor(CarModel model) {
        return models == null || Arrays.asList(models).contains(model);
    }

    /** Whether {@link #ALL_OFF} can switch this function off: climate toggles and levels. */
    boolean canSwitchOff() {
        return !body && (kind == Kind.TOGGLE || kind == Kind.LEVEL);
    }

    /** Whether a long press in the climate window can switch this function off directly. */
    boolean canLongPressOff() {
        return kind == Kind.TOGGLE || kind == Kind.LEVEL
                || kind == Kind.POSITION || kind == Kind.BLOW;
    }

    /** The value that switches this function off, see {@link #canSwitchOff}. */
    int offValue() {
        return kind == Kind.LEVEL ? levels[0] : offValue;
    }

    boolean isFloat() {
        return kind == Kind.POSITION;
    }

    /** Whether the tile cycles through multiple active levels above off. */
    boolean hasLevels() {
        return (kind == Kind.LEVEL || kind == Kind.POSITION)
                && levels != null && levels.length > 2;
    }

    /** Number of active levels {@code 1..levelCount()}, or 0 if not multi-level. */
    int levelCount() {
        return hasLevels() ? levels.length - 1 : 0;
    }

    /** String resource naming {@code level} (1-based), or 0 to show the default label. */
    int levelNameRes(int level) {
        return levelNames != null && level >= 1 && level <= levelNames.length
                ? levelNames[level - 1] : 0;
    }

    /** All active level indices {@code 1..levelCount()} in ascending order. */
    int[] allLevels() {
        int count = levelCount();
        int[] all = new int[count];
        for (int index = 0; index < count; index++) {
            all[index] = index + 1;
        }
        return all;
    }

    /**
     * Deduplicates and sorts valid {@code 1..levelCount()} entries in ascending order; returns
     * {@code null} when the function has no levels or no valid entry remains.
     */
    int[] normalizeLevels(int[] raw) {
        int max = levelCount();
        if (max == 0 || raw == null || raw.length == 0) {
            return null;
        }
        boolean[] present = new boolean[max + 1];
        int count = 0;
        for (int level : raw) {
            if (level >= 1 && level <= max && !present[level]) {
                present[level] = true;
                count++;
            }
        }
        if (count == 0) {
            return null;
        }
        int[] normalized = new int[count];
        int out = 0;
        for (int level = 1; level <= max; level++) {
            if (present[level]) {
                normalized[out++] = level;
            }
        }
        return normalized;
    }

    /** Number of indicator bars under the glyph. */
    int indicatorCount() {
        switch (kind) {
            case LEVEL:
            case POSITION:
                return levels.length - 1;
            case SELECT:
                return 3;
            case TOGGLE:
            case BLOW:
                return 1;
            default:
                return 0;
        }
    }

    static ClimateFunction fromName(String name) {
        for (ClimateFunction function : values()) {
            if (function.name().equals(name)) {
                return function;
            }
        }
        return null;
    }

    private static final class DriverIcons {
        static final int[] HEAT = {R.drawable.ic_fn_seat_heat_driver_0,
                R.drawable.ic_fn_seat_heat_driver_1, R.drawable.ic_fn_seat_heat_driver_2,
                R.drawable.ic_fn_seat_heat_driver_3};
        static final int[] VENT = {R.drawable.ic_fn_seat_vent_driver_0,
                R.drawable.ic_fn_seat_vent_driver_1, R.drawable.ic_fn_seat_vent_driver_2,
                R.drawable.ic_fn_seat_vent_driver_3};
        static final int[] OEM_HEAT = {R.drawable.ic_oem_seat_heat_driver_0,
                R.drawable.ic_oem_seat_heat_driver_1, R.drawable.ic_oem_seat_heat_driver_2,
                R.drawable.ic_oem_seat_heat_driver_3};
        static final int[] OEM_VENT = {R.drawable.ic_oem_seat_vent_driver_0,
                R.drawable.ic_oem_seat_vent_driver_1, R.drawable.ic_oem_seat_vent_driver_2,
                R.drawable.ic_oem_seat_vent_driver_3};
    }

    private static final class PassengerIcons {
        static final int[] HEAT = {R.drawable.ic_fn_seat_heat_passenger_0,
                R.drawable.ic_fn_seat_heat_passenger_1, R.drawable.ic_fn_seat_heat_passenger_2,
                R.drawable.ic_fn_seat_heat_passenger_3};
        static final int[] VENT = {R.drawable.ic_fn_seat_vent_passenger_0,
                R.drawable.ic_fn_seat_vent_passenger_1, R.drawable.ic_fn_seat_vent_passenger_2,
                R.drawable.ic_fn_seat_vent_passenger_3};
        static final int[] OEM_HEAT = {R.drawable.ic_oem_seat_heat_passenger_0,
                R.drawable.ic_oem_seat_heat_passenger_1, R.drawable.ic_oem_seat_heat_passenger_2,
                R.drawable.ic_oem_seat_heat_passenger_3};
        static final int[] OEM_VENT = {R.drawable.ic_oem_seat_vent_passenger_0,
                R.drawable.ic_oem_seat_vent_passenger_1, R.drawable.ic_oem_seat_vent_passenger_2,
                R.drawable.ic_oem_seat_vent_passenger_3};
    }

    private static final class Spec {
        static final int MODEL_WINDSHIELD = -1;

        Kind kind;
        int propertyId;
        int area = Gib.AREA_GLOBAL;
        int onValue = 1;
        int offValue;
        int[] levels;
        int blowBit;
        int rank;
        String carFunction;
        int[] writeAreas;
        boolean body;
        CarModel[] models;
        String glyph;
        int iconRes;
        int[] levelIcons;
        int[] levelNames;
        int[] oemIcons;
        float oemScale = 1.10f;

        static Spec toggle(int propertyId, int area, int onValue, int offValue) {
            Spec spec = new Spec();
            spec.kind = Kind.TOGGLE;
            spec.propertyId = propertyId;
            spec.area = area;
            spec.onValue = onValue;
            spec.offValue = offValue;
            return spec;
        }

        static Spec level(int propertyId, int area, int[] levels) {
            Spec spec = new Spec();
            spec.kind = Kind.LEVEL;
            spec.propertyId = propertyId;
            spec.area = area;
            spec.levels = levels;
            return spec;
        }

        static Spec position(int propertyId, int area, int[] percents) {
            Spec spec = level(propertyId, area, percents);
            spec.kind = Kind.POSITION;
            return spec;
        }

        static Spec blow(int bit) {
            Spec spec = new Spec();
            spec.kind = Kind.BLOW;
            spec.propertyId = Hvac.BLOWING_MODE;
            spec.area = Hvac.ZONE_DRIVER;
            spec.blowBit = bit;
            return spec;
        }

        static Spec select(int propertyId, int area, int value, int rank) {
            Spec spec = new Spec();
            spec.kind = Kind.SELECT;
            spec.propertyId = propertyId;
            spec.area = area;
            spec.onValue = value;
            spec.rank = rank;
            return spec;
        }

        static Spec action(String carFunction) {
            Spec spec = new Spec();
            spec.kind = Kind.ACTION;
            spec.carFunction = carFunction;
            return spec;
        }

        static Spec group() {
            Spec spec = new Spec();
            spec.kind = Kind.GROUP;
            return spec;
        }

        Spec writeAreas(int... areas) {
            writeAreas = areas;
            return this;
        }

        Spec body() {
            body = true;
            return this;
        }

        Spec models(CarModel... supported) {
            models = supported;
            return this;
        }

        Spec icon(int res) {
            iconRes = res;
            return this;
        }

        Spec icons(int... res) {
            iconRes = res[0];
            levelIcons = res;
            return this;
        }

        Spec levelNames(int... res) {
            levelNames = res;
            return this;
        }

        /** Stock head-unit icon, one per level for level functions. */
        Spec oem(int... res) {
            oemIcons = res;
            return this;
        }

        /** Grows a stock icon whose word is set smaller than the text glyphs, as AUTO is. */
        Spec oemScale(float scale) {
            oemScale = scale;
            return this;
        }

        Spec glyph(String text) {
            glyph = text;
            return this;
        }
    }
}
