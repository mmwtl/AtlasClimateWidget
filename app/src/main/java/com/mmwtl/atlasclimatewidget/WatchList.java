package com.mmwtl.atlasclimatewidget;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/** Car properties and sensors the configured widgets need. */
final class WatchList {
    static final class Key {
        final int id;
        final int area;
        final boolean isFloat;

        Key(int id, int area, boolean isFloat) {
            this.id = id;
            this.area = area;
            this.isFloat = isFloat;
        }

        @Override
        public boolean equals(Object other) {
            if (!(other instanceof Key)) {
                return false;
            }
            Key key = (Key) other;
            return id == key.id && area == key.area && isFloat == key.isFloat;
        }

        @Override
        public int hashCode() {
            return Objects.hash(id, area, isFloat);
        }
    }

    final Set<Key> properties = new LinkedHashSet<>();
    final Set<Integer> sensors = new LinkedHashSet<>();

    /** The watched key of a property and area, or null. */
    Key find(int id, int area) {
        for (Key key : properties) {
            if (key.id == id && key.area == area) {
                return key;
            }
        }
        return null;
    }

    static WatchList of(Collection<WidgetConfig> configs, CarModel model) {
        WatchList list = new WatchList();
        for (WidgetConfig config : configs) {
            list.add(config, model);
        }
        return list;
    }

    private void add(WidgetConfig config, CarModel model) {
        if (config.isEnabled(WidgetConfig.Block.TEMPERATURE)) {
            property(Hvac.TEMP, Hvac.ZONE_DRIVER, true);
            if (config.hasPassengerTemperature()) {
                property(Hvac.TEMP, Hvac.ZONE_PASSENGER, true);
            }
            if (config.temperatureZones == WidgetConfig.TempZones.SYNC) {
                property(Hvac.TEMP_DUAL, Gib.AREA_GLOBAL, false);
            }
            property(Hvac.TEMP_MIN, Hvac.ZONE_DRIVER, true);
            property(Hvac.TEMP_MAX, Hvac.ZONE_DRIVER, true);
        }
        if (config.isEnabled(WidgetConfig.Block.INFO)) {
            if (config.headerCabin) {
                sensors.add(Hvac.SENSOR_TEMPERATURE_INDOOR);
            }
            if (config.headerOutside) {
                sensors.add(Hvac.SENSOR_TEMPERATURE_AMBIENT);
            }
            if (config.headerShowsFuel()) {
                sensors.add(Hvac.SENSOR_FUEL_PERCENTAGE);
            }
            if (config.headerRange) {
                sensors.add(Hvac.SENSOR_RANGE_FUEL);
            }
        }
        boolean blow = false;
        boolean presets = false;
        boolean roof = false;
        if (config.isEnabled(WidgetConfig.Block.FAN)) {
            property(Hvac.FAN_SPEED, Hvac.ZONE_ROW_1_ALL, false);
            property(Hvac.AUTO_FAN_SETTING, Hvac.ZONE_ROW_1_ALL, false);
            blow = config.fanDirections;
            // The speed bar rests in AUTO as well.
            presets = true;
        }
        if (config.isEnabled(WidgetConfig.Block.TILES)) {
            for (ClimateFunction function : config.functions) {
                if (!function.isAvailableFor(model)) {
                    continue;
                }
                if (function.hasProperty()) {
                    property(function.propertyId(model), function.area, function.isFloat());
                }
                if (function.writeAreas != null) {
                    for (int area : function.writeAreas) {
                        property(function.propertyId(model), area, function.isFloat());
                    }
                }
                if (function.kind == ClimateFunction.Kind.GROUP) {
                    for (ClimateFunction target : function == ClimateFunction.ALL_OFF
                            ? config.offTargets : config.preset.keySet()) {
                        property(target.propertyId(model), target.area, false);
                    }
                }
                roof |= function.kind == ClimateFunction.Kind.POSITION;
                blow |= function.kind == ClimateFunction.Kind.BLOW;
                presets |= function.propertyId(model) == Hvac.AUTO_FAN_SETTING;
            }
        }
        if (blow) {
            property(Hvac.BLOWING_MODE, Hvac.ZONE_DRIVER, false);
        }
        if (roof) {
            // The sunshade may not close under an open sunroof, so each needs the other.
            property(Hvac.WINDOW_POS, Hvac.ZONE_SUNROOF, true);
            property(Hvac.WINDOW_POS, Hvac.ZONE_SUNSHADE, true);
            property(Hvac.SUNROOF_TILT, Hvac.ZONE_SUNROOF, false);
        }
        if (blow || presets) {
            // Directions apply only in manual mode and presets only in AUTO; both rest while
            // the climate is off.
            property(Hvac.AUTO, Hvac.ZONE_DRIVER, false);
            property(Hvac.POWER, ClimateFunction.POWER.area, false);
        }
    }

    /** Adds the zoned key and the global fallback that {@link ClimateStore} reads. */
    private void property(int id, int area, boolean isFloat) {
        properties.add(new Key(id, area, isFloat));
        if (ClimateStore.hasGlobalFallback(id, area)) {
            properties.add(new Key(id, Gib.AREA_GLOBAL, isFloat));
        }
    }
}
