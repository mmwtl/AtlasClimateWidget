package com.mmwtl.atlasclimatewidget;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public final class WidgetConfigTest {
    @Test public void ignoresLegacyCarSizeWhileKeepingAppearance() {
        WidgetConfig config = WidgetConfig.fromJson("{\"headerCar\":true,\"headerCarSizePercent\":50,"
                + "\"headerCarColor\":\"Racing Green\",\"headerCarOpacityPercent\":70}");
        assertTrue(config.headerCar);
        assertEquals("Racing Green", config.headerCarColor);
        assertEquals(70, config.headerCarOpacityPercent);
        assertFalse(config.toJson().contains("headerCarSizePercent"));
    }

    @Test public void carColorUsesOnlyTheSelectedModelsFinishes() {
        WidgetConfig config = WidgetConfig.fromJson("{}");
        assertEquals("Starry Blue", CarModel.ATLAS.finish(config.headerCarColor).name);
        config.headerCarColor = "Diamond Purple";
        assertEquals("Diamond Purple", CarModel.PREFACE.finish(config.copy().headerCarColor).name);
        assertEquals("Aurora Blue", CarModel.CITYRAY.finish(config.headerCarColor).name);
        assertEquals("Starry Blue", CarModel.ATLAS.finish("unknown").name);
    }

    @Test public void temperatureModesPreserveLegacyLayoutsAndFollowFreshSyncOnly() {
        assertEquals(WidgetConfig.TempZones.DRIVER,
                WidgetConfig.fromJson("{\"temperatureDual\":false}").temperatureZones);
        assertEquals(WidgetConfig.TempZones.BOTH,
                WidgetConfig.fromJson("{\"temperatureDual\":true}").temperatureZones);

        WidgetConfig config = new WidgetConfig();
        config.temperatureZones = WidgetConfig.TempZones.SYNC;
        assertEquals(WidgetConfig.TempZones.SYNC, config.copy().temperatureZones);

        ClimateStore store = new ClimateStore();
        assertTrue(config.forClimate(store.snapshot(1)).hasPassengerTemperature());
        store.putProperty(Hvac.TEMP_DUAL, Gib.AREA_GLOBAL, 1, 2);
        assertFalse(config.forClimate(store.snapshot(2)).hasPassengerTemperature());
        assertTrue(config.forClimate(store.snapshot(3 + ClimateStore.STALE_AFTER_MS))
                .hasPassengerTemperature());
        store.putProperty(Hvac.TEMP_DUAL, Gib.AREA_GLOBAL, 0, 3);
        store.putProperty(Hvac.TEMP, Hvac.ZONE_DRIVER, 22, 3);
        store.putProperty(Hvac.TEMP, Hvac.ZONE_PASSENGER, 22, 3);
        assertTrue(config.forClimate(store.snapshot(3)).hasPassengerTemperature());
        assertEquals(WidgetConfig.TempZones.SYNC, config.temperatureZones);
    }

    @Test public void roundTripsAllFields() {
        WidgetConfig config = new WidgetConfig();
        config.moveBlock(WidgetConfig.Block.TILES, -3);
        config.fanEnabled = false;
        config.temperatureZones = WidgetConfig.TempZones.BOTH;
        config.setFunctionEnabled(ClimateFunction.ME_HOT, true);
        config.setFunctionEnabled(ClimateFunction.AC, false);
        config.columns = 4;
        config.tileStyle = WidgetConfig.TileStyle.ICON;
        config.palette = Palette.SEMANTIC;
        config.cardOpacityPercent = 40;
        config.contentOpacityPercent = 65;
        config.fanBar = false;
        config.fanDirections = false;
        config.cardLayout = WidgetConfig.CardLayout.SINGLE;
        config.headerAlign = WidgetConfig.HeaderAlign.RIGHT;
        config.headerCar = true;
        config.headerCarOpacityPercent = 70;
        config.headerTextScalePercent = 145;
        config.headerValuesRight = true;
        config.headerFuelBar = true;
        config.headerFuelBarThemed = false;
        config.headerFuelFree = true;
        config.headerFuelPercent = true;
        config.headerRange = true;
        config.headerCabin = false;
        config.style = WidgetConfig.Style.CONSOLE;
        config.iconSet = WidgetConfig.IconSet.OEM;
        config.fanLayout = WidgetConfig.FanLayout.ROWS;
        config.fanAuto = false;
        config.fanLabels = false;
        config.temperatureLayout = WidgetConfig.TempLayout.BUTTONS;
        WidgetConfig copy = WidgetConfig.fromJson(config.toJson());
        assertEquals(WidgetConfig.Block.TILES, copy.blockOrder.get(0));
        assertFalse(copy.fanEnabled);
        assertTrue(copy.hasPassengerTemperature());
        assertTrue(copy.functions.contains(ClimateFunction.ME_HOT));
        assertFalse(copy.functions.contains(ClimateFunction.AC));
        assertEquals(4, copy.columns);
        assertEquals(WidgetConfig.TileStyle.ICON, copy.tileStyle);
        assertEquals(Palette.SEMANTIC, copy.palette);
        assertEquals(WidgetConfig.IconSet.OEM, copy.iconSet);
        assertEquals(40, copy.cardOpacityPercent);
        assertEquals(65, copy.contentOpacityPercent);
        assertFalse(copy.fanBar);
        assertFalse(copy.fanDirections);
        assertTrue(copy.fanPresets);
        assertEquals(WidgetConfig.FanLayout.ROWS, copy.fanLayout);
        assertFalse(copy.fanAuto);
        assertFalse(copy.fanLabels);
        assertEquals(WidgetConfig.TempLayout.BUTTONS, copy.temperatureLayout);
        assertEquals("saved layouts keep the bar", WidgetConfig.TempLayout.BAR,
                WidgetConfig.fromJson("{\"temperatureLayout\":\"WHEEL\"}").temperatureLayout);
        assertTrue("icon-only tiles bare the fan buttons too", copy.bareButtons());
        assertFalse(WidgetConfig.fromJson(null).bareButtons());
        WidgetConfig largeIcons = new WidgetConfig();
        largeIcons.tileStyle = WidgetConfig.TileStyle.ICON_LARGE;
        WidgetConfig largeIconsCopy = WidgetConfig.fromJson(largeIcons.toJson());
        assertEquals(WidgetConfig.TileStyle.ICON_LARGE, largeIconsCopy.tileStyle);
        assertTrue("large icon tiles bare the fan buttons too", largeIconsCopy.bareButtons());
        assertEquals("new widgets get the bar", WidgetConfig.FanLayout.BAR,
                WidgetConfig.fromJson(null).fanLayout);
        assertEquals("saved layouts keep their rows", WidgetConfig.FanLayout.ROWS,
                WidgetConfig.fromJson("{}").fanLayout);
        assertTrue(WidgetConfig.fromJson("{}").fanAuto);
        assertTrue(WidgetConfig.fromJson("{}").fanLabels);
        WidgetConfig fresh = WidgetConfig.fromJson("{}");
        assertTrue(fresh.fanBar && fresh.fanDirections && fresh.fanPresets);
        WidgetConfig legacyPresets = WidgetConfig.fromJson("{\"fanStyle\":\"PRESETS\"}");
        assertFalse(legacyPresets.fanBar);
        assertTrue(legacyPresets.fanPresets);
        WidgetConfig legacyLevels = WidgetConfig.fromJson("{\"fanStyle\":\"LEVELS\"}");
        assertTrue(legacyLevels.fanBar);
        assertFalse(legacyLevels.fanPresets || legacyLevels.fanDirections);
        assertEquals(WidgetConfig.CardLayout.SINGLE, copy.cardLayout);
        assertEquals(WidgetConfig.CardLayout.SEPARATE, WidgetConfig.fromJson("{}").cardLayout);
        assertEquals(WidgetConfig.HeaderAlign.RIGHT, copy.headerAlign);
        assertTrue(copy.headerCar);
        assertEquals(70, copy.headerCarOpacityPercent);
        assertEquals(145, copy.headerTextScalePercent);
        assertEquals(WidgetConfig.HEADER_CAR_OPACITY_DEFAULT,
                WidgetConfig.fromJson("{}").headerCarOpacityPercent);
        assertEquals(WidgetConfig.HEADER_TEXT_SCALE_DEFAULT,
                WidgetConfig.fromJson("{}").headerTextScalePercent);
        assertEquals(WidgetConfig.HEADER_TEXT_SCALE_MIN,
                WidgetConfig.fromJson("{\"headerTextScalePercent\":10}").headerTextScalePercent);
        assertEquals(WidgetConfig.HEADER_TEXT_SCALE_MAX,
                WidgetConfig.fromJson("{\"headerTextScalePercent\":999}").headerTextScalePercent);
        assertFalse(WidgetConfig.fromJson("{}").headerCar);
        assertTrue(WidgetConfig.fromJson("{\"headerCar\":true}").headerCar);
        assertTrue(WidgetConfig.fromJson("{\"headerCar\":\"LEFT\"}").headerCar);
        assertTrue(WidgetConfig.fromJson("{\"headerCarImage\":\"PREFACE\"}").headerCar);
        assertFalse(WidgetConfig.fromJson("{\"headerCarImage\":\"NONE\"}").headerCar);
        assertTrue(copy.headerValuesRight);
        assertFalse(WidgetConfig.fromJson("{}").headerValuesRight);
        assertTrue(copy.headerFuelBar);
        assertFalse(copy.headerFuelBarThemed);
        assertTrue(WidgetConfig.fromJson("{}").headerFuelBarThemed);
        assertFalse(WidgetConfig.fromJson("{}").headerFuelBar);
        assertTrue(copy.headerFuelFree);
        assertFalse(copy.headerFuel);
        assertTrue(copy.headerFuelPercent);
        assertTrue(copy.headerRange);
        assertFalse(fresh.headerRange);
        assertFalse(fresh.headerFuel || fresh.headerFuelPercent || fresh.headerFuelFree);
        assertFalse(copy.headerCabin);
        assertTrue(copy.headerOutside);
        assertTrue(fresh.headerCabin && fresh.headerOutside);
        assertEquals(WidgetConfig.HeaderAlign.CENTER, WidgetConfig.fromJson("{}").headerAlign);
        assertEquals(WidgetConfig.Style.CONSOLE, copy.style);
        assertEquals(WidgetConfig.Style.CLASSIC, WidgetConfig.fromJson("{}").style);
        assertEquals(WidgetConfig.Style.CLASSIC,
                WidgetConfig.fromJson("{\"style\":\"NOPE\"}").style);
    }

    @Test public void classicTileRowsFollowTheUserOrder() {
        WidgetConfig config = new WidgetConfig();
        config.columns = 5;
        java.util.List<ClimateFunction[]> rows = config.tileRows();
        assertEquals(3, rows.size());
        assertEquals(config.functions.get(0), rows.get(0)[0]);
        assertEquals(config.functions.get(5), rows.get(1)[0]);
        assertEquals(config.functions.get(11), rows.get(2)[1]);
        assertEquals(null, rows.get(2)[2]);
    }

    @Test public void droppedTileTakesTheTargetSlot() {
        WidgetConfig config = new WidgetConfig();
        config.columns = 3;
        config.functions.clear();
        config.functions.addAll(java.util.Arrays.asList(
                ClimateFunction.AC, ClimateFunction.AUTO, ClimateFunction.POWER,
                ClimateFunction.DRIVER_HEAT));
        // Forward: AC lands where POWER was.
        assertTrue(config.dropTile(ClimateFunction.AC, 0, 2));
        assertEquals(java.util.Arrays.asList(ClimateFunction.AUTO, ClimateFunction.POWER,
                ClimateFunction.AC, ClimateFunction.DRIVER_HEAT), config.functions);
        // Backward, across rows.
        assertTrue(config.dropTile(ClimateFunction.DRIVER_HEAT, 0, 0));
        assertEquals(ClimateFunction.DRIVER_HEAT, config.functions.get(0));
        // An empty slot after the last tile moves it last.
        assertTrue(config.dropTile(ClimateFunction.DRIVER_HEAT, 1, 2));
        assertEquals(ClimateFunction.DRIVER_HEAT, config.functions.get(3));
        assertFalse(config.dropTile(ClimateFunction.DRIVER_HEAT, 1, 1));
        assertFalse(config.dropTile(ClimateFunction.DRIVER_HEAT, 2, 0));
    }

    @Test public void consoleTilesFollowTheUserOrderAndMoveFreely() {
        WidgetConfig config = new WidgetConfig();
        config.style = WidgetConfig.Style.CONSOLE;
        config.columns = 3;
        config.functions.clear();
        config.functions.addAll(java.util.Arrays.asList(
                ClimateFunction.DRIVER_HEAT, ClimateFunction.WINDSHIELD_HEAT,
                ClimateFunction.AC, ClimateFunction.PASSENGER_HEAT));
        java.util.List<ClimateFunction[]> rows = config.tileRows();
        assertEquals(2, rows.size());
        assertEquals(ClimateFunction.DRIVER_HEAT, rows.get(0)[0]);
        assertEquals(ClimateFunction.PASSENGER_HEAT, rows.get(1)[0]);
        // Seats and glass move across the former groups, and onto an empty slot.
        assertTrue(config.dropTile(ClimateFunction.PASSENGER_HEAT, 0, 1));
        assertEquals(ClimateFunction.PASSENGER_HEAT, config.tileRows().get(0)[1]);
        assertTrue(config.dropTile(ClimateFunction.DRIVER_HEAT, 1, 2));
        assertEquals(ClimateFunction.DRIVER_HEAT, config.functions.get(3));
    }

    @Test public void legacyConsoleLayoutKeepsItsGroupedOrder() {
        WidgetConfig config = WidgetConfig.fromJson("{\"version\":1,\"style\":\"CONSOLE\","
                + "\"functions\":[\"PASSENGER_HEAT\",\"WINDSHIELD_HEAT\",\"AC\","
                + "\"DRIVER_HEAT\",\"AUTO\",\"REAR_DEFROST\",\"WHEEL_HEAT\"]}");
        assertEquals(java.util.Arrays.asList(ClimateFunction.AC, ClimateFunction.AUTO,
                ClimateFunction.WINDSHIELD_HEAT, ClimateFunction.REAR_DEFROST,
                ClimateFunction.DRIVER_HEAT, ClimateFunction.WHEEL_HEAT,
                ClimateFunction.PASSENGER_HEAT), config.functions);
        // Once saved, the order is the user's own.
        config.dropTile(ClimateFunction.PASSENGER_HEAT, 0, 0);
        assertEquals(config.functions, WidgetConfig.fromJson(config.toJson()).functions);
        // Classic layouts never had groups.
        assertEquals(ClimateFunction.PASSENGER_HEAT, WidgetConfig.fromJson(
                "{\"functions\":[\"PASSENGER_HEAT\",\"AC\"]}").functions.get(0));
    }

    @Test public void sensorLineLeavesTheTemperatureBlock() {
        WidgetConfig fresh = WidgetConfig.fromJson("{}");
        assertEquals(WidgetConfig.Block.INFO, fresh.blockOrder.get(0));
        assertTrue(fresh.isEnabled(WidgetConfig.Block.INFO));
        WidgetConfig lineOnly = WidgetConfig.fromJson("{\"version\":2,"
                + "\"blockOrder\":[\"TILES\",\"TEMPERATURE\",\"FAN\"],"
                + "\"temperatureBar\":false,\"headerTemperatures\":false}");
        assertEquals(WidgetConfig.Block.INFO, lineOnly.blockOrder.get(1));
        assertEquals(WidgetConfig.Block.TEMPERATURE, lineOnly.blockOrder.get(2));
        assertTrue(lineOnly.isEnabled(WidgetConfig.Block.INFO));
        assertFalse(lineOnly.isEnabled(WidgetConfig.Block.TEMPERATURE));
        assertTrue("without fuel the old line kept the temperatures",
                lineOnly.headerCabin && lineOnly.headerOutside);
        WidgetConfig fuelOnly = WidgetConfig.fromJson("{\"version\":3,\"headerFuel\":true,"
                + "\"headerTemperatures\":false}");
        assertFalse(fuelOnly.headerCabin || fuelOnly.headerOutside);
        WidgetConfig barOnly = WidgetConfig.fromJson(
                "{\"version\":2,\"temperatureHeader\":false}");
        assertFalse(barOnly.isEnabled(WidgetConfig.Block.INFO));
        assertTrue(barOnly.isEnabled(WidgetConfig.Block.TEMPERATURE));
        WidgetConfig hidden = WidgetConfig.fromJson(
                "{\"version\":2,\"temperatureEnabled\":false}");
        assertFalse(hidden.isEnabled(WidgetConfig.Block.INFO));
        WidgetConfig config = new WidgetConfig();
        config.headerCabin = false;
        config.headerOutside = false;
        assertFalse("the line needs a part", config.isEnabled(WidgetConfig.Block.INFO));
        config.headerFuelFree = true;
        assertTrue(WidgetConfig.fromJson(config.toJson()).isEnabled(WidgetConfig.Block.INFO));
    }

    @Test public void toleratesUnknownAndInvalidValues() {
        WidgetConfig config = WidgetConfig.fromJson("{\"blockOrder\":[\"FAN\",\"NOPE\"],"
                + "\"functions\":[\"AC\",\"GONE\",\"AC\"],\"columns\":99,\"palette\":\"X\"}");
        assertEquals(4, config.blockOrder.size());
        assertEquals(WidgetConfig.Block.FAN, config.blockOrder.get(0));
        assertEquals(1, config.functions.size());
        assertEquals(WidgetConfig.COLUMNS_MAX, config.columns);
        assertEquals(Palette.ATLAS, config.palette);
        assertTrue(config.semanticTileColors);
        assertEquals(WidgetConfig.IconSet.ATLAS, config.iconSet);
        assertEquals(12, WidgetConfig.fromJson("broken").functions.size());

        WidgetConfig off = new WidgetConfig();
        assertTrue(off.semanticTileColors);
        off.semanticTileColors = false;
        assertFalse(WidgetConfig.fromJson(off.toJson()).semanticTileColors);
    }

    @Test public void iconSetPicksStockIconsWithAtlasFallback() {
        WidgetConfig.IconSet oem = WidgetConfig.IconSet.OEM;
        WidgetConfig.IconSet atlas = WidgetConfig.IconSet.ATLAS;
        assertEquals(R.drawable.ic_oem_seat_heat_driver_2,
                ClimateFunction.DRIVER_HEAT.icon(oem, 2));
        assertEquals(R.drawable.ic_fn_seat_heat_driver_3,
                ClimateFunction.DRIVER_HEAT.icon(atlas, 9));
        assertEquals(R.drawable.ic_oem_rear_seat_left,
                ClimateFunction.REAR_LEFT_HEAT.icon(oem, 3));
        assertEquals(R.drawable.ic_fn_hdc, ClimateFunction.HDC.icon(atlas, 0));
        assertEquals(R.drawable.ic_geely_hdc, ClimateFunction.HDC.icon(oem, 0));
        assertEquals(R.drawable.ic_oem_auto, ClimateFunction.AUTO.icon(oem, 0));
        assertEquals(0, ClimateFunction.AUTO.icon(atlas, 0));
        assertEquals(0, ClimateFunction.TEMP_SYNC.icon(oem, 0));
        assertEquals(R.drawable.ic_power, ClimateFunction.POWER.icon(oem, 1));
    }

    @Test public void tilesBlockHidesWithoutFunctions() {
        WidgetConfig config = new WidgetConfig();
        config.functions.clear();
        assertFalse(config.visibleBlocks().contains(WidgetConfig.Block.TILES));
    }

    @Test public void scaleRoundTripsAndDefaults() {
        WidgetConfig config = new WidgetConfig();
        config.scalePercent = 130;
        assertEquals(130, WidgetConfig.fromJson(config.toJson()).scalePercent);
        assertEquals(100, WidgetConfig.fromJson("{\"columns\":4}").scalePercent);
        assertEquals(WidgetConfig.SCALE_DEFAULT_PERCENT, WidgetConfig.fromJson(null).scalePercent);
        assertEquals(WidgetConfig.SCALE_MAX_PERCENT,
                WidgetConfig.fromJson("{\"scalePercent\":999}").scalePercent);
    }

    @Test public void newCardsUseTheOneOsRadius() {
        assertEquals(24, new WidgetConfig().cardRadiusDp);
        assertEquals(24, WidgetConfig.fromJson(null).cardRadiusDp);
        WidgetConfig config = new WidgetConfig();
        config.cardRadiusDp = 31;
        config.scalePercent = 200;
        assertEquals("current layouts keep screen dp", 31,
                WidgetConfig.fromJson(config.toJson()).cardRadiusDp);
    }

    @Test public void legacyCardRadiusKeepsItsVisibleSize() {
        assertEquals("18 at 160 %", 29, WidgetConfig.fromJson(
                "{\"version\":3,\"cardRadiusDp\":18,\"scalePercent\":160}").cardRadiusDp);
        assertEquals("the old default at 130 %", 23,
                WidgetConfig.fromJson("{\"version\":3,\"scalePercent\":130}").cardRadiusDp);
        assertEquals("no scale meant 100 %", 12,
                WidgetConfig.fromJson("{\"cardRadiusDp\":12}").cardRadiusDp);
        assertEquals("no fields at all", 18, WidgetConfig.fromJson("{\"columns\":4}").cardRadiusDp);
        assertEquals("square corners stay square", 0, WidgetConfig.fromJson(
                "{\"version\":3,\"cardRadiusDp\":0,\"scalePercent\":250}").cardRadiusDp);
        assertEquals("the slider range still holds", WidgetConfig.CARD_RADIUS_MAX_DP,
                WidgetConfig.fromJson("{\"version\":3,\"cardRadiusDp\":18,"
                        + "\"scalePercent\":250}").cardRadiusDp);
    }

    @Test public void presetRoundTripKeepsOnlyCompatibleClimateTargets() {
        WidgetConfig config = new WidgetConfig();
        config.readPreset("DRIVER_HEAT=1,DRIVER_VENT=3,POWER=2,AUTO_HOLD=1,"
                + "ALL_OFF=1,PRESET=1,UNKNOWN=1,AC=x,WHEEL_HEAT=2,PASSENGER_HEAT=4");
        assertEquals(2, config.preset.size());
        assertEquals(3, (int) config.preset.get(ClimateFunction.DRIVER_VENT));
        assertEquals(2, (int) config.preset.get(ClimateFunction.WHEEL_HEAT));
        config.setPresetLevel(ClimateFunction.PASSENGER_VENT, 2);
        config.setPresetLevel(ClimateFunction.PASSENGER_HEAT, 3);
        assertFalse(config.preset.containsKey(ClimateFunction.PASSENGER_VENT));
        assertEquals(config.preset, WidgetConfig.fromJson(config.toJson()).preset);
        assertTrue(WidgetConfig.fromJson("{}").preset.isEmpty());
    }

    @Test public void offTargetsRoundTripAndKeepOne() {
        WidgetConfig config = new WidgetConfig();
        assertEquals(WidgetConfig.DEFAULT_OFF_TARGETS, config.offTargets);
        config.offTargets.clear();
        config.offTargets.add(ClimateFunction.WHEEL_HEAT);
        config.setOffTarget(ClimateFunction.POWER, true);
        config.setOffTarget(ClimateFunction.SUNROOF, true);
        config.setOffTarget(ClimateFunction.WHEEL_HEAT, false);
        assertEquals(java.util.Collections.singletonList(ClimateFunction.POWER),
                config.offTargets);
        config.setOffTarget(ClimateFunction.POWER, false);
        assertEquals(1, config.offTargets.size());
        config.setOffTarget(ClimateFunction.AC, true);
        assertEquals(config.offTargets, WidgetConfig.fromJson(config.toJson()).offTargets);

        WidgetConfig broken = WidgetConfig.fromJson(
                "{\"offTargets\":[\"SUNROOF\",\"NOPE\"]}");
        assertEquals(WidgetConfig.DEFAULT_OFF_TARGETS, broken.offTargets);
        assertEquals(WidgetConfig.DEFAULT_OFF_TARGETS, WidgetConfig.fromJson("{}").offTargets);
    }

    @Test public void tileLevelsRoundTripKeepOneAndNormalize() {
        WidgetConfig config = new WidgetConfig();
        assertFalse(config.hasCustomLevels(ClimateFunction.DRIVER_HEAT));
        assertTrue(java.util.Arrays.equals(new int[]{1, 2, 3},
                config.activeLevels(ClimateFunction.DRIVER_HEAT)));

        assertTrue(config.setTileLevel(ClimateFunction.DRIVER_HEAT, 1, false));
        assertTrue(config.setTileLevel(ClimateFunction.DRIVER_HEAT, 3, false));
        assertFalse("keeps at least one level",
                config.setTileLevel(ClimateFunction.DRIVER_HEAT, 2, false));
        assertTrue(config.isTileLevelEnabled(ClimateFunction.DRIVER_HEAT, 2));
        assertTrue(java.util.Arrays.equals(new int[]{2},
                config.activeLevels(ClimateFunction.DRIVER_HEAT)));

        config.setTileLevels(ClimateFunction.WHEEL_HEAT, 3, 2, 3);
        assertTrue(java.util.Arrays.equals(new int[]{2, 3},
                config.activeLevels(ClimateFunction.WHEEL_HEAT)));

        WidgetConfig copy = WidgetConfig.fromJson(config.toJson());
        assertTrue(java.util.Arrays.equals(new int[]{2},
                copy.activeLevels(ClimateFunction.DRIVER_HEAT)));
        assertTrue(java.util.Arrays.equals(new int[]{2, 3},
                copy.activeLevels(ClimateFunction.WHEEL_HEAT)));
        copy.setTileLevel(ClimateFunction.DRIVER_HEAT, 1, true);
        assertTrue("copy stays isolated",
                java.util.Arrays.equals(new int[]{2},
                        config.activeLevels(ClimateFunction.DRIVER_HEAT)));

        // Enabling all levels clears custom entry.
        assertTrue(copy.setTileLevel(ClimateFunction.DRIVER_HEAT, 3, true));
        assertFalse(copy.hasCustomLevels(ClimateFunction.DRIVER_HEAT));
        assertFalse(copy.toJson().contains("tileLevels")
                && WidgetConfig.fromJson(copy.toJson()).hasCustomLevels(ClimateFunction.DRIVER_HEAT));

        // Non-level functions are ignored.
        assertFalse(config.setTileLevel(ClimateFunction.AC, 1, false));
        assertFalse(config.hasCustomLevels(ClimateFunction.AC));

        // Broken, out-of-range, duplicate and unknown entries in JSON are tolerated.
        WidgetConfig parsed = WidgetConfig.fromJson("{\"tileLevels\":{"
                + "\"NOPE\":[1],"
                + "\"AC\":[1],"
                + "\"DRIVER_HEAT\":[0,3,3,\"x\",9,1],"
                + "\"PASSENGER_HEAT\":[0,9],"
                + "\"WHEEL_HEAT\":\"bad\""
                + "}}");
        assertTrue(java.util.Arrays.equals(new int[]{1, 3},
                parsed.activeLevels(ClimateFunction.DRIVER_HEAT)));
        assertFalse(parsed.hasCustomLevels(ClimateFunction.PASSENGER_HEAT));
        assertFalse(parsed.hasCustomLevels(ClimateFunction.WHEEL_HEAT));
    }
}
