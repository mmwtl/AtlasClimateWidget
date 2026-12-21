package com.mmwtl.atlasclimatewidget;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Collections;

import org.junit.Test;

public final class WatchListTest {
    @Test public void temperatureFollowingSyncWatchesBothZonesWithoutSyncTile() {
        WidgetConfig config = new WidgetConfig();
        config.tilesEnabled = false;
        config.temperatureZones = WidgetConfig.TempZones.SYNC;
        WatchList watch = WatchList.of(Collections.singletonList(config), CarModel.ATLAS);
        assertTrue(watch.properties.contains(
                new WatchList.Key(Hvac.TEMP_DUAL, Gib.AREA_GLOBAL, false)));
        assertTrue(watch.properties.contains(
                new WatchList.Key(Hvac.TEMP, Hvac.ZONE_PASSENGER, true)));
    }

    @Test public void airDirectionTilesWatchDirectionAndAuto() {
        WidgetConfig config = new WidgetConfig();
        config.setFunctionEnabled(ClimateFunction.BLOW_FACE, true);
        WatchList watch = WatchList.of(Collections.singletonList(config), CarModel.ATLAS);
        assertTrue(watches(watch, Hvac.ZONE_DRIVER));
        assertTrue(watches(watch, Gib.AREA_GLOBAL));

        assertTrue(watch.properties.contains(
                new WatchList.Key(Hvac.AUTO, Hvac.ZONE_DRIVER, false)));
        assertTrue(watch.properties.contains(
                new WatchList.Key(Hvac.POWER, Gib.AREA_GLOBAL, false)));

        for (ClimateFunction function : ClimateFunction.values()) {
            if (function.kind == ClimateFunction.Kind.BLOW) {
                config.setFunctionEnabled(function, false);
            }
        }
        config.fanDirections = false;
        watch = WatchList.of(Collections.singletonList(config), CarModel.ATLAS);
        assertFalse(watches(watch, Hvac.ZONE_DRIVER));
    }

    @Test public void fuelSensorIsWatchedOnlyWhenTheLineShowsFuel() {
        WidgetConfig config = new WidgetConfig();
        WatchList watch = WatchList.of(Collections.singletonList(config), CarModel.ATLAS);
        assertFalse(watch.sensors.contains(Hvac.SENSOR_FUEL_PERCENTAGE));
        config.headerFuelBar = true;
        watch = WatchList.of(Collections.singletonList(config), CarModel.ATLAS);
        assertTrue(watch.sensors.contains(Hvac.SENSOR_FUEL_PERCENTAGE));
        config.headerFuelBar = false;
        config.headerFuelFree = true;
        watch = WatchList.of(Collections.singletonList(config), CarModel.ATLAS);
        assertTrue(watch.sensors.contains(Hvac.SENSOR_FUEL_PERCENTAGE));
        config.headerFuelFree = false;
        config.headerFuelPercent = true;
        watch = WatchList.of(Collections.singletonList(config), CarModel.ATLAS);
        assertTrue(watch.sensors.contains(Hvac.SENSOR_FUEL_PERCENTAGE));
        assertFalse(watch.sensors.contains(Hvac.SENSOR_RANGE_FUEL));
        config.headerRange = true;
        watch = WatchList.of(Collections.singletonList(config), CarModel.ATLAS);
        assertTrue(watch.sensors.contains(Hvac.SENSOR_RANGE_FUEL));
        config.infoEnabled = false;
        watch = WatchList.of(Collections.singletonList(config), CarModel.ATLAS);
        assertFalse(watch.sensors.contains(Hvac.SENSOR_FUEL_PERCENTAGE));
        assertFalse(watch.sensors.contains(Hvac.SENSOR_RANGE_FUEL));
    }

    @Test public void sensorLineWatchesOnlyItsParts() {
        WidgetConfig config = new WidgetConfig();
        config.headerCabin = false;
        config.headerFuel = true;
        WatchList watch = WatchList.of(Collections.singletonList(config), CarModel.ATLAS);
        assertFalse(watch.sensors.contains(Hvac.SENSOR_TEMPERATURE_INDOOR));
        assertTrue(watch.sensors.contains(Hvac.SENSOR_TEMPERATURE_AMBIENT));
        assertTrue(watch.sensors.contains(Hvac.SENSOR_FUEL_PERCENTAGE));
        assertTrue(watch.properties.contains(new WatchList.Key(Hvac.TEMP, Hvac.ZONE_DRIVER, true)));
    }

    @Test public void fanBlockDirectionsAreWatchedWithoutTiles() {
        WidgetConfig config = new WidgetConfig();
        config.tilesEnabled = false;
        WatchList watch = WatchList.of(Collections.singletonList(config), CarModel.ATLAS);
        assertTrue(watches(watch, Hvac.ZONE_DRIVER));
    }

    @Test public void sunroofTileWatchesSunshadeAsFloat() {
        WidgetConfig config = new WidgetConfig();
        config.setFunctionEnabled(ClimateFunction.SUNROOF, true);
        WatchList watch = WatchList.of(Collections.singletonList(config), CarModel.ATLAS);
        assertTrue(watch.properties.contains(
                new WatchList.Key(Hvac.WINDOW_POS, Hvac.ZONE_SUNROOF, true)));
        assertTrue(watch.properties.contains(
                new WatchList.Key(Hvac.WINDOW_POS, Hvac.ZONE_SUNSHADE, true)));
        assertFalse(watch.properties.contains(
                new WatchList.Key(Hvac.WINDOW_POS, Hvac.ZONE_SUNROOF, false)));
        assertFalse(watch.properties.contains(
                new WatchList.Key(Hvac.WINDOW_POS, Gib.AREA_GLOBAL, true)));
        assertTrue(watch.properties.contains(
                new WatchList.Key(Hvac.SUNROOF_TILT, Hvac.ZONE_SUNROOF, false)));
    }

    private static boolean watches(WatchList watch, int area) {
        return watch.properties.contains(new WatchList.Key(Hvac.BLOWING_MODE, area, false));
    }

    @Test public void presetWatchesTargetsWithoutIndividualTiles() {
        WidgetConfig config = new WidgetConfig();
        config.functions.clear();
        config.setFunctionEnabled(ClimateFunction.PRESET, true);
        config.setPresetLevel(ClimateFunction.REAR_RIGHT_HEAT, 2);
        WatchList watch = WatchList.of(Collections.singletonList(config), CarModel.ATLAS);
        assertTrue(watch.properties.contains(
                new WatchList.Key(Hvac.SEAT_HEATING, Hvac.ZONE_REAR_RIGHT, false)));
    }

    @Test public void switchOffTileWatchesItsTargets() {
        WidgetConfig config = new WidgetConfig();
        config.functions.clear();
        config.setFunctionEnabled(ClimateFunction.ALL_OFF, true);
        config.offTargets.clear();
        config.offTargets.add(ClimateFunction.REAR_LEFT_HEAT);
        WatchList watch = WatchList.of(Collections.singletonList(config), CarModel.ATLAS);
        assertTrue(watch.properties.contains(
                new WatchList.Key(Hvac.SEAT_HEATING, Hvac.ZONE_REAR_LEFT, false)));
    }
}
