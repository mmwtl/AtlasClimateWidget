package com.mmwtl.atlasclimatewidget;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public final class WidgetGeometryTest {
    @Test public void fuelBarOwnsItsValueAndLeavesRoomForOtherSensors() {
        WidgetConfig config = new WidgetConfig();
        config.headerCabin = config.headerOutside = false;
        config.headerFuelBar = config.headerFuelPercent = true;
        assertTrue(config.hasInfoParts());
        assertEquals(0, config.headerMetricCount());
        assertEquals(WidgetGeometry.FUEL_BAR_DP,
                WidgetGeometry.headerContentHeightPx(config, 320f, 1f), 0.01f);
        config.headerOutside = true;
        assertEquals(WidgetGeometry.FUEL_BAR_DP + WidgetGeometry.HEADER_HEIGHT_DP,
                WidgetGeometry.headerContentHeightPx(config, 320f, 1f), 0.01f);
        config.headerCar = true;
        assertEquals(1, config.headerMetricCount());
    }

    @Test public void stripsCoverEachCardExactly() {
        WidgetConfig config = new WidgetConfig();
        WidgetGeometry.Plan plan = WidgetGeometry.plan(config, 640f, 0f, 1f, 25);
        float card = 0f;
        for (WidgetGeometry.Strip strip : plan.strips) {
            if (strip.firstInCard) {
                card = 0f;
            }
            assertEquals(card, strip.cardOffset, 0.01f);
            card += strip.height;
            if (strip.lastInCard) {
                assertEquals(strip.cardHeight, card, 0.01f);
            }
        }
        // header, temperature, fan directions, fan speeds and two tile rows
        assertEquals(6, plan.strips.size());
    }

    @Test public void sensorLineIsABlockOfItsOwn() {
        WidgetConfig config = new WidgetConfig();
        config.temperatureEnabled = false;
        config.fanEnabled = false;
        config.tilesEnabled = false;
        WidgetGeometry.Plan plan = WidgetGeometry.plan(config, 640f, 0f, 1f, 25);
        assertEquals(1, plan.strips.size());
        assertEquals(WidgetGeometry.RowKind.HEADER, plan.strips.get(0).row.kind);
        assertEquals(0, plan.strips.get(0).zoneCount);
        float scale = config.scalePercent / 100f;
        assertEquals(WidgetGeometry.HEADER_HEIGHT_DP * scale,
                plan.strips.get(0).contentHeight, 0.01f);
    }

    @Test public void sensorLineGrowsForCarSilhouette() {
        WidgetConfig config = new WidgetConfig();
        config.temperatureEnabled = false;
        config.fanEnabled = false;
        config.tilesEnabled = false;
        config.headerCar = true;
        WidgetGeometry.Plan plan = WidgetGeometry.plan(config, 640f, 0f, 1f, 25);
        float density = 1f * config.scalePercent / 100f;
        float contentWidth = plan.width - 2f * plan.padding;
        float expected = WidgetGeometry.headerContentHeightPx(config, contentWidth, density);
        assertEquals(expected, plan.strips.get(0).contentHeight, 0.01f);
        assertTrue(expected > WidgetGeometry.HEADER_HEIGHT_DP * density);
    }

    @Test public void vehicleUsesSpaceLeftAfterTextWithinHeightLimit() {
        assertEquals(520f, WidgetGeometry.headerCarWidthPx(640f, 300f, 2f, 120f), 0.01f);
        assertEquals(360f, WidgetGeometry.headerCarWidthPx(640f, 300f, 2f, 280f), 0.01f);
        assertEquals(80f, WidgetGeometry.headerCarWidthPx(240f, 300f, 2f, 400f), 0.01f);
        WidgetConfig config = new WidgetConfig();
        config.temperatureEnabled = config.fanEnabled = config.tilesEnabled = false;
        config.headerCar = true;
        for (CarModel model : CarModel.values()) {
            config.headerCarAspect = model.headerAspect;
            WidgetGeometry.Plan plan = WidgetGeometry.plan(config, 960f, 180f, 1f, 25);
            assertEquals(180f, plan.totalHeight(), 0.01f);
            float height = plan.strips.get(0).contentHeight;
            float width = WidgetGeometry.headerCarWidthPx(880f, height, model.headerAspect, 120f);
            assertEquals(height, width / model.headerAspect, 0.01f);
        }
    }

    @Test public void vehicleCardReservesSpaceForDisconnectAndAllReadings() {
        WidgetConfig config = new WidgetConfig();
        config.headerCar = true;
        float density = config.scalePercent / 100f;
        config.headerFuel = config.headerFuelPercent = config.headerFuelFree = config.headerRange = true;
        assertEquals(5, config.headerMetricCount());
        assertTrue(WidgetGeometry.plan(config, 400f, 0f, 1f, 25).strips.get(0).contentHeight
                >= WidgetGeometry.headerTextHeightDp(6) * density);
    }

    @Test public void sensorTextScaleResizesSingleLineAndVehicleCardHeight() {
        WidgetConfig config = new WidgetConfig();
        config.temperatureEnabled = config.fanEnabled = config.tilesEnabled = false;
        config.scalePercent = 100;
        assertEquals(WidgetGeometry.HEADER_HEIGHT_DP,
                WidgetGeometry.headerContentHeightPx(config, 600f, 1f), 0.01f);

        config.headerTextScalePercent = 150;
        assertEquals(WidgetGeometry.HEADER_HEIGHT_DP * 1.5f,
                WidgetGeometry.headerContentHeightPx(config, 600f, 1f), 0.01f);

        config.headerFuelBar = true;
        assertEquals((WidgetGeometry.HEADER_HEIGHT_DP + WidgetGeometry.FUEL_BAR_DP) * 1.5f,
                WidgetGeometry.headerContentHeightPx(config, 600f, 1f), 0.01f);

        config.headerCar = true;
        config.headerFuel = config.headerFuelFree = config.headerRange = true;
        float scaledCarHeight = WidgetGeometry.headerContentHeightPx(config, 400f, 1f);
        config.headerTextScalePercent = 100;
        float defaultCarHeight = WidgetGeometry.headerContentHeightPx(config, 400f, 1f);
        assertTrue(scaledCarHeight > defaultCarHeight);
    }

    @Test public void enlargingSensorTextNeverCollapsesWidgetWidthInTightCell() {
        WidgetConfig config = new WidgetConfig();
        config.temperatureEnabled = false;
        config.fanEnabled = false;
        config.cardLayout = WidgetConfig.CardLayout.SINGLE;
        config.headerCar = true;
        config.headerFuelBar = true;
        config.headerFuelFree = true;
        config.headerRange = true;
        config.tileStyle = WidgetConfig.TileStyle.ICON_LARGE;
        WidgetGeometry.Plan atDefault = WidgetGeometry.plan(config, 504f, 312f, 1f, 25);
        config.headerTextScalePercent = 160;
        WidgetGeometry.Plan atLarge = WidgetGeometry.plan(config, 504f, 312f, 1f, 25);
        assertEquals(atDefault.width, atLarge.width, 0.01f);
        assertEquals(504f, atLarge.width, 0.01f);
    }

    @Test public void largeIconStyleFlattensInShortCellsAndStaysSquareWhenFilled() {
        WidgetConfig config = new WidgetConfig();
        config.infoEnabled = config.temperatureEnabled = config.fanEnabled = false;
        config.tileStyle = WidgetConfig.TileStyle.ICON_LARGE;
        config.columns = 4;
        config.functions.clear();
        config.functions.addAll(java.util.Arrays.asList(
                ClimateFunction.DRIVER_HEAT, ClimateFunction.WINDSHIELD_HEAT,
                ClimateFunction.WHEEL_HEAT, ClimateFunction.AC));
        WidgetGeometry.Plan natural = WidgetGeometry.plan(config, 640f, 0f, 1f, 25);
        float tile = tileHeight(natural);

        // Short cell flattens tile row before squashing or narrowing the card.
        float tightHeight = natural.totalHeight() - tile * 0.25f;
        WidgetGeometry.Plan tight = WidgetGeometry.plan(config, 640f, tightHeight, 1f, 25);
        assertEquals(tightHeight, tight.totalHeight(), 0.5f);
        assertEquals(640f, tight.width, 0.01f);
        assertEquals(1f, tight.verticalScale, 0f);
        assertEquals(tile * 0.75f, tileHeight(tight), 0.5f);

        // Tall cell keeps large-icon rows square and centres them via card padding.
        WidgetGeometry.Plan filled = WidgetGeometry.plan(config, 640f,
                natural.totalHeight() + 200f, 1f, 25);
        assertEquals(natural.totalHeight() + 200f, filled.totalHeight(), 0.5f);
        assertEquals(tile, tileHeight(filled), 0.01f);
    }

    @Test public void singleTileMakesAWidgetOfItsOwn() {
        WidgetConfig config = new WidgetConfig();
        config.infoEnabled = false;
        config.temperatureEnabled = false;
        config.fanEnabled = false;
        config.functions.clear();
        config.functions.add(ClimateFunction.AUTO);
        config.columns = 1;
        config = WidgetConfig.fromJson(config.toJson());
        assertEquals(1, config.columns);
        WidgetGeometry.Plan plan = WidgetGeometry.plan(config, 120f, 0f, 1f, 25);
        assertEquals(1, plan.strips.size());
        assertEquals(WidgetGeometry.RowKind.TILES, plan.strips.get(0).row.kind);
        assertEquals(1, plan.strips.get(0).zoneCount);
        assertTrue(plan.totalHeight() > 0f);
    }

    @Test public void tileCellsCentreOnTiles() {
        WidgetConfig config = new WidgetConfig();
        WidgetGeometry.Plan plan = WidgetGeometry.plan(config, 640f, 0f, 1f, 25);
        WidgetGeometry.Strip tiles = plan.strips.get(plan.strips.size() - 1);
        float cell = (plan.width - 2f * tiles.zonePadding) / tiles.zoneCount;
        float tileCell = plan.tileCellWidth(config.columns);
        assertEquals(tileCell, cell, 0.01f);
    }

    @Test public void fitsAvailableHeight() {
        WidgetConfig config = new WidgetConfig();
        float natural = WidgetGeometry.plan(config, 640f, 0f, 1f, 25).totalHeight();
        WidgetGeometry.Plan fitted = WidgetGeometry.plan(config, 640f, natural * 0.8f, 1f, 25);
        assertEquals(natural * 0.8f, fitted.totalHeight(), 0.5f);
    }

    @Test public void narrowsContentWhenSquashingIsNotEnough() {
        WidgetConfig config = new WidgetConfig();
        WidgetGeometry.Plan plan = WidgetGeometry.plan(config, 264f, 120f, 1f, 25);
        assertTrue(Math.round(plan.totalHeight()) <= 120);
        assertTrue(plan.width < plan.fullWidth);
        assertEquals(264f, plan.fullWidth, 0f);
    }

    @Test public void temperatureCellsMapToSteps() {
        WidgetConfig config = new WidgetConfig();
        config.infoEnabled = false;
        WidgetGeometry.Plan plan = WidgetGeometry.plan(config, 640f, 0f, 1f, 25);
        WidgetGeometry.Strip temp = plan.strips.get(0);
        assertTrue(temp.buttonCells >= 1);
        assertEquals(25 + 2 * temp.buttonCells, temp.zoneCount);
        assertEquals("tempstep/1/-1", WidgetViews.control(config, temp, 0));
        assertEquals("temp/1/0", WidgetViews.control(config, temp, temp.buttonCells));
        assertEquals("temp/1/24", WidgetViews.control(config, temp,
                temp.zoneCount - temp.buttonCells - 1));
        assertEquals("tempstep/1/1", WidgetViews.control(config, temp, temp.zoneCount - 1));
    }

    @Test public void emptyTileCellsAreInert() {
        WidgetConfig config = new WidgetConfig();
        config.functions.remove(ClimateFunction.PASSENGER_VENT);
        WidgetGeometry.Plan plan = WidgetGeometry.plan(config, 640f, 0f, 1f, 25);
        WidgetGeometry.Strip last = plan.strips.get(plan.strips.size() - 1);
        assertNull(WidgetViews.control(config, last, config.columns - 1));
        assertEquals("fn/DRIVER_HEAT", WidgetViews.control(config,
                plan.strips.get(plan.strips.size() - 2), 0));
    }

    @Test public void customTileLevelsTravelInControlUri() {
        WidgetConfig config = new WidgetConfig();
        config.setTileLevels(ClimateFunction.DRIVER_HEAT, 2);
        WidgetGeometry.Plan plan = WidgetGeometry.plan(config, 640f, 0f, 1f, 25);
        WidgetGeometry.Strip firstTiles = plan.strips.get(plan.strips.size() - 2);
        assertEquals("fn/DRIVER_HEAT/2", WidgetViews.control(config, firstTiles, 0));

        config.setTileLevels(ClimateFunction.DRIVER_HEAT, 2, 3);
        assertEquals("fn/DRIVER_HEAT/2,3", WidgetViews.control(config, firstTiles, 0));

        config.setTileLevels(ClimateFunction.DRIVER_HEAT, 1, 2, 3);
        assertEquals("fn/DRIVER_HEAT", WidgetViews.control(config, firstTiles, 0));
    }

    @Test public void fanBlockStacksBarAndControlRow() {
        WidgetConfig config = new WidgetConfig();
        config.fanLayout = WidgetConfig.FanLayout.ROWS;
        config.temperatureEnabled = false;
        config.infoEnabled = false;
        config.tilesEnabled = false;
        WidgetGeometry.Plan plan = WidgetGeometry.plan(config, 640f, 0f, 1f, 25);
        assertEquals(2, plan.strips.size());
        WidgetGeometry.Strip bar = plan.strips.get(0);
        WidgetGeometry.Strip controls = plan.strips.get(1);
        assertEquals(WidgetGeometry.RowKind.FAN, bar.row.kind);
        assertEquals(WidgetGeometry.RowKind.FAN_CONTROLS, controls.row.kind);
        assertEquals(6, controls.zoneCount);
        assertEquals("fn/BLOW_WINDOW", WidgetViews.control(config, controls, 0));
        assertEquals("fn/BLOW_LEGS", WidgetViews.control(config, controls, 2));
        assertEquals("fanpreset/0", WidgetViews.control(config, controls, 3));
        assertEquals("fanpreset/2", WidgetViews.control(config, controls, 5));

        config.fanDirections = false;
        config.fanPresetCount = 5;
        WidgetGeometry.Strip five = WidgetGeometry.plan(config, 640f, 0f, 1f, 25).strips.get(1);
        assertEquals(5, five.zoneCount);
        assertEquals("fanpreset/4", WidgetViews.control(config, five, 4));

        config.fanBar = false;
        config.fanPresets = false;
        assertTrue(!config.isEnabled(WidgetConfig.Block.FAN));
    }

    @Test public void fanBarShowsSpeedsOrPresetsByMode() {
        WidgetConfig config = new WidgetConfig();
        config.temperatureEnabled = false;
        config.infoEnabled = false;
        config.tilesEnabled = false;
        WidgetGeometry.Plan plan = WidgetGeometry.plan(config, 640f, 0f, 1f, 25);
        assertEquals("directions above speeds", 2, plan.strips.size());
        WidgetGeometry.Strip top = plan.strips.get(0);
        WidgetGeometry.Strip speeds = plan.strips.get(1);
        assertEquals(WidgetGeometry.RowKind.FAN_TOP, top.row.kind);
        assertEquals(WidgetGeometry.RowKind.FAN, speeds.row.kind);
        assertEquals("both rows share one grid", top.zoneCount, speeds.zoneCount);
        assertEquals(top.autoCells, speeds.autoCells);
        assertTrue(speeds.autoCells > speeds.buttonCells);
        assertEquals(speeds.autoCells + speeds.buttonCells, speeds.stepStart);
        assertEquals(speeds.stepStart + 9 * speeds.stepSpan + speeds.buttonCells,
                speeds.zoneCount);

        // Manual: AUTO on both rows, directions above, −, speeds and + below.
        assertEquals("fn/AUTO", WidgetViews.control(config, top, 0, false));
        assertEquals("fn/AUTO", WidgetViews.control(config, speeds, speeds.autoCells - 1, false));
        assertEquals("fn/BLOW_WINDOW", WidgetViews.control(config, top, top.autoCells, false));
        assertEquals("fn/BLOW_LEGS", WidgetViews.control(config, top, top.zoneCount - 1, false));
        assertEquals("fanstep/-1", WidgetViews.control(config, speeds, speeds.autoCells, false));
        assertEquals("fan/1", WidgetViews.control(config, speeds, speeds.stepStart, false));
        assertEquals("fanstep/1", WidgetViews.control(config, speeds, speeds.zoneCount - 1,
                false));
        // AUTO: the preset levels in the speeds' place, their names right above them.
        assertEquals("fn/AUTO", WidgetViews.control(config, speeds, 0, true));
        assertEquals("fanstep/-1", WidgetViews.control(config, speeds, speeds.autoCells, true));
        assertEquals("fanstep/1", WidgetViews.control(config, speeds, speeds.zoneCount - 1,
                true));
        assertEquals("fanpreset/0", WidgetViews.control(config, speeds, speeds.stepStart, true));
        assertEquals("fanpreset/2", WidgetViews.control(config, speeds,
                speeds.levelStart(3, 3) - 1, true));
        assertEquals("names span the row", "fanpreset/0",
                WidgetViews.control(config, top, top.autoCells, true));
        assertEquals("fanpreset/2", WidgetViews.control(config, top, top.zoneCount - 1, true));

        for (int presets : new int[]{3, 5}) {
            for (boolean auto : new boolean[]{true, false}) {
                for (boolean buttons : new boolean[]{true, false}) {
                    config.fanPresetCount = presets;
                    config.fanAuto = auto;
                    config.fanButtons = buttons;
                    plan = WidgetGeometry.plan(config, 640f, 0f, 1f, 25);
                    WidgetGeometry.Strip strip = plan.strips.get(1);
                    int rest = strip.zoneCount - strip.autoCells;
                    assertTrue("the top row splits evenly or finely",
                            rest % 3 == 0 && rest % presets == 0
                            || rest >= WidgetGeometry.FAN_BAR_MIN_CELLS);
                    assertEquals("levels split the speeds evenly", 0,
                            9 * strip.stepSpan % presets);
                    WidgetGeometry.Strip names = plan.strips.get(0);
                    for (int preset = 0; preset < presets; preset++) {
                        int first = strip.levelStart(preset, presets);
                        int last = strip.levelStart(preset + 1, presets) - 1;
                        assertEquals("fanpreset/" + preset,
                                WidgetViews.control(config, strip, first, true));
                        assertEquals("fanpreset/" + preset,
                                WidgetViews.control(config, strip, last, true));
                        first = names.partStart(preset, presets);
                        last = names.partStart(preset + 1, presets) - 1;
                        assertEquals("fanpreset/" + preset,
                                WidgetViews.control(config, names, first, true));
                        assertEquals("fanpreset/" + preset,
                                WidgetViews.control(config, names, last, true));
                    }
                    for (int level = 1; level <= 9; level++) {
                        int first = strip.stepStart + (level - 1) * strip.stepSpan;
                        assertEquals("fan/" + level,
                                WidgetViews.control(config, strip, first, false));
                        assertEquals("fan/" + level, WidgetViews.control(config, strip,
                                first + strip.stepSpan - 1, false));
                    }
                }
            }
        }
        config.fanAuto = false;
        config.fanDirections = false;
        plan = WidgetGeometry.plan(config, 640f, 0f, 1f, 25);
        assertEquals("without directions only the speed row is left", 1, plan.strips.size());
        assertTrue(config.isEnabled(WidgetConfig.Block.FAN));
    }

    @Test public void onlyBarCellsOpenTheScrubber() {
        assertTrue(WidgetViews.isScrubbable("temp/1/4"));
        assertTrue(WidgetViews.isScrubbable("fan/3"));
        assertTrue(!WidgetViews.isScrubbable("tempstep/1/1"));
        assertTrue(!WidgetViews.isScrubbable("fanstep/-1"));
        assertTrue(!WidgetViews.isScrubbable("fn/AC"));
        assertTrue(!WidgetViews.isScrubbable("fanpreset/2"));
    }

    @Test public void fillStretchesTilesToTheCellBottom() {
        WidgetConfig config = new WidgetConfig();
        float natural = WidgetGeometry.plan(config, 640f, 0f, 1f, 25).totalHeight();
        WidgetGeometry.Plan filled = WidgetGeometry.plan(config, 640f, natural + 100f, 1f, 25);
        assertEquals(natural + 100f, filled.totalHeight(), 0.5f);
        WidgetGeometry.Strip tiles = filled.strips.get(filled.strips.size() - 1);
        float tileWidth = filled.tileCellWidth(config.columns) - filled.gap;
        assertTrue(tiles.contentHeight > tileWidth);
        assertTrue(tiles.contentHeight <= tileWidth * WidgetGeometry.MAX_TILE_ASPECT + 0.01f);
    }

    @Test public void fillSqueezesToTheCellBottom() {
        WidgetConfig config = new WidgetConfig();
        float natural = WidgetGeometry.plan(config, 640f, 0f, 1f, 25).totalHeight();
        float cell = natural * 0.8f;
        WidgetGeometry.Plan fitted = WidgetGeometry.plan(config, 640f, cell, 1f, 25);
        assertEquals(cell, fitted.totalHeight(), 0.5f);
        // Just below the natural height still reaches the bottom instead of the fit margin.
        cell = natural + 1f;
        fitted = WidgetGeometry.plan(config, 640f, cell, 1f, 25);
        assertEquals(cell, fitted.totalHeight(), 0.5f);
    }

    @Test public void snappedStripsAddUpToTheCell() {
        WidgetConfig config = new WidgetConfig();
        for (float cell : new float[] {333f, 517f, 744f, 1001f}) {
            WidgetGeometry.Plan plan = WidgetGeometry.plan(config, 744f, cell, 1.6f, 25);
            int total = 0;
            for (WidgetGeometry.Strip strip : plan.strips) {
                total += plan.pixelHeight(strip);
            }
            assertEquals(Math.round(plan.totalHeight()), total);
            assertTrue(total <= cell);
        }
    }

    @Test public void fillKeepsBarsAndSpreadsRestOverCards() {
        WidgetConfig config = new WidgetConfig();
        config.tilesEnabled = false;
        float natural = WidgetGeometry.plan(config, 640f, 0f, 1f, 25).totalHeight();
        WidgetGeometry.Plan filled = WidgetGeometry.plan(config, 640f, natural + 200f, 1f, 25);
        assertEquals(natural + 200f, filled.totalHeight(), 0.5f);
        for (WidgetGeometry.Strip strip : filled.strips) {
            if (strip.row.kind == WidgetGeometry.RowKind.FAN) {
                assertEquals(WidgetGeometry.FAN_ROW_DP * filled.density, strip.contentHeight,
                        0.01f);
            }
        }
    }

    @Test public void singleCardHoldsAllBlocksWithDividers() {
        WidgetConfig config = new WidgetConfig();
        config.cardLayout = WidgetConfig.CardLayout.SINGLE;
        WidgetGeometry.Plan plan = WidgetGeometry.plan(config, 640f, 0f, 1f, 25);
        assertEquals(6, plan.strips.size());
        float card = 0f;
        int sections = 0;
        for (int index = 0; index < plan.strips.size(); index++) {
            WidgetGeometry.Strip strip = plan.strips.get(index);
            assertEquals(index == 0, strip.firstInCard);
            assertEquals(index == plan.strips.size() - 1, strip.lastInCard);
            assertEquals(0f, strip.trailingGap, 0f);
            assertEquals(card, strip.cardOffset, 0.01f);
            card += strip.height;
            if (strip.row.sectionStart) {
                sections++;
                assertTrue(strip.block != plan.strips.get(index - 1).block);
            }
        }
        assertEquals(plan.strips.get(0).cardHeight, card, 0.01f);
        assertEquals("temperature, fan and tiles start their own sections", 3, sections);
        assertEquals(WidgetConfig.Block.TILES, plan.strips.get(5).block);
    }

    @Test public void singleCardFillsToTheCellBottom() {
        WidgetConfig config = new WidgetConfig();
        config.cardLayout = WidgetConfig.CardLayout.SINGLE;
        config.tilesEnabled = false;
        float natural = WidgetGeometry.plan(config, 640f, 0f, 1f, 25).totalHeight();
        for (float cell : new float[] {natural * 0.8f, natural + 200f}) {
            WidgetGeometry.Plan plan = WidgetGeometry.plan(config, 640f, cell, 1f, 25);
            assertEquals(cell, plan.totalHeight(), 0.5f);
        }
    }

    @Test public void scaleEnlargesBarsButKeepsTileColumns() {
        WidgetConfig config = new WidgetConfig();
        config.infoEnabled = false;
        config.scalePercent = 100;
        WidgetGeometry.Plan normal = WidgetGeometry.plan(config, 640f, 0f, 1f, 25);
        config.scalePercent = 150;
        WidgetGeometry.Plan large = WidgetGeometry.plan(config, 640f, 0f, 1f, 25);
        assertEquals(normal.strips.get(0).contentHeight * 1.5f,
                large.strips.get(0).contentHeight, 0.01f);
        assertEquals(1.5f, large.density, 0f);
        WidgetGeometry.Strip tiles = large.strips.get(large.strips.size() - 1);
        assertEquals(config.columns, tiles.zoneCount);
    }

    @Test public void consoleSplitsTemperatureAndFanButtons() {
        WidgetConfig config = new WidgetConfig();
        config.infoEnabled = false;
        config.style = WidgetConfig.Style.CONSOLE;
        config.fanLayout = WidgetConfig.FanLayout.ROWS;
        config.scalePercent = 100;
        WidgetGeometry.Plan plan = WidgetGeometry.plan(config, 640f, 0f, 1f, 25);
        WidgetGeometry.Strip value = plan.strips.get(0);
        WidgetGeometry.Strip bar = plan.strips.get(1);
        assertEquals(WidgetGeometry.RowKind.TEMP_VALUE, value.row.kind);
        assertEquals(WidgetGeometry.CONSOLE_VALUE_ROW_DP, value.contentHeight, 0.01f);
        assertEquals("− and + take the outer cells", 1, value.buttonCells);
        assertTrue(value.zoneCount >= 3);
        assertEquals(WidgetGeometry.RowKind.TEMPERATURE, bar.row.kind);
        assertEquals("the bar is all steps", 25, bar.zoneCount);
        assertEquals(0, bar.buttonCells);
        WidgetGeometry.Strip directions = plan.strips.get(3);
        WidgetGeometry.Strip presets = plan.strips.get(4);
        assertEquals(WidgetGeometry.RowKind.FAN_CONTROLS, directions.row.kind);
        assertEquals(WidgetConfig.FAN_ROW_DIRECTIONS, directions.row.index);
        assertEquals(WidgetConfig.FAN_DIRECTIONS.length, directions.zoneCount);
        assertEquals(WidgetConfig.FAN_ROW_PRESETS, presets.row.index);
        assertEquals(config.fanControlCells(WidgetConfig.FAN_ROW_PRESETS), presets.zoneCount);
        assertEquals(directions.contentHeight, presets.contentHeight, 0.01f);
        config.fanDirections = false;
        config.temperatureButtons = false;
        plan = WidgetGeometry.plan(config, 640f, 0f, 1f, 25);
        assertEquals("without buttons the value row is inert", 0, plan.strips.get(0).zoneCount);
        assertEquals(WidgetConfig.FAN_ROW_PRESETS, plan.strips.get(3).row.index);
    }

    @Test public void buttonLayoutPutsZonesSideBySide() {
        for (WidgetConfig.Style style : WidgetConfig.Style.values()) {
            WidgetConfig config = new WidgetConfig();
            config.infoEnabled = false;
            config.style = style;
            config.temperatureZones = WidgetConfig.TempZones.BOTH;
            config.temperatureLayout = WidgetConfig.TempLayout.BUTTONS;
            config.temperatureButtons = false;
            config.scalePercent = 100;
            WidgetGeometry.Plan plan = WidgetGeometry.plan(config, 640f, 0f, 1f, 25);
            WidgetGeometry.Strip row = plan.strips.get(0);
            assertEquals("one row for both zones", WidgetGeometry.RowKind.TEMP_BUTTONS,
                    row.row.kind);
            assertTrue(plan.strips.get(1).row.kind != WidgetGeometry.RowKind.TEMPERATURE);
            assertEquals(WidgetGeometry.temperatureButtonsRowDp(config), row.contentHeight,
                    0.01f);
            assertEquals(0, row.zoneCount % 2);
            assertTrue(row.zoneCount >= 6);
            int half = row.zoneCount / 2;
            assertEquals("tempstep/1/-1", WidgetViews.control(config, row, 0));
            assertNull(WidgetViews.control(config, row, 1));
            assertEquals("tempstep/1/1", WidgetViews.control(config, row, half - 1));
            assertEquals("tempstep/4/-1", WidgetViews.control(config, row, half));
            assertEquals("tempstep/4/1", WidgetViews.control(config, row, row.zoneCount - 1));

            config.temperatureZones = WidgetConfig.TempZones.DRIVER;
            row = WidgetGeometry.plan(config, 640f, 0f, 1f, 25).strips.get(0);
            assertEquals(WidgetGeometry.RowKind.TEMP_BUTTONS, row.row.kind);
            assertTrue(row.zoneCount >= 3);
            assertEquals("tempstep/1/-1", WidgetViews.control(config, row, 0));
            assertEquals("tempstep/1/1", WidgetViews.control(config, row, row.zoneCount - 1));
            assertNull(WidgetViews.control(config, row, row.zoneCount / 2));
        }
    }

    @Test public void edgeLayoutStacksPlusAboveMinusAtTheEdges() {
        WidgetConfig config = new WidgetConfig();
        config.infoEnabled = false;
        config.temperatureZones = WidgetConfig.TempZones.BOTH;
        config.temperatureLayout = WidgetConfig.TempLayout.EDGES;
        config.scalePercent = 100;
        WidgetGeometry.Plan plan = WidgetGeometry.plan(config, 640f, 0f, 1f, 25);
        WidgetGeometry.Strip plus = plan.strips.get(0);
        WidgetGeometry.Strip minus = plan.strips.get(1);
        assertEquals(WidgetGeometry.RowKind.TEMP_BUTTONS, plus.row.kind);
        assertEquals(WidgetGeometry.RowKind.TEMP_BUTTONS, minus.row.kind);
        assertEquals(0, plus.row.index);
        assertEquals(1, minus.row.index);
        assertEquals(WidgetGeometry.TEMP_EDGE_ROW_DP, plus.contentHeight, 0.01f);
        assertTrue(plan.strips.get(2).row.kind != WidgetGeometry.RowKind.TEMP_BUTTONS);
        int last = plus.zoneCount - 1;
        assertEquals("tempstep/1/1", WidgetViews.control(config, plus, 0));
        assertEquals("tempstep/4/1", WidgetViews.control(config, plus, last));
        assertEquals("tempstep/1/-1", WidgetViews.control(config, minus, 0));
        assertEquals("tempstep/4/-1", WidgetViews.control(config, minus, last));
        assertNull("the values are inert", WidgetViews.control(config, plus, last / 2));

        config.temperatureZones = WidgetConfig.TempZones.DRIVER;
        plus = WidgetGeometry.plan(config, 640f, 0f, 1f, 25).strips.get(0);
        assertNull("one zone keeps its stack on the right", WidgetViews.control(config, plus, 0));
        assertEquals("tempstep/1/1", WidgetViews.control(config, plus, plus.zoneCount - 1));
    }

    @Test public void consoleDualZoneStacksValueAndBarPerZone() {
        WidgetConfig config = new WidgetConfig();
        config.infoEnabled = false;
        config.temperatureZones = WidgetConfig.TempZones.BOTH;
        config.style = WidgetConfig.Style.CONSOLE;
        WidgetGeometry.Plan plan = WidgetGeometry.plan(config, 640f, 0f, 1f, 25);
        WidgetGeometry.RowKind[] kinds = {WidgetGeometry.RowKind.TEMP_VALUE,
                WidgetGeometry.RowKind.TEMPERATURE, WidgetGeometry.RowKind.TEMP_VALUE,
                WidgetGeometry.RowKind.TEMPERATURE};
        for (int index = 0; index < kinds.length; index++) {
            assertEquals(kinds[index], plan.strips.get(index).row.kind);
            assertEquals(index / 2, plan.strips.get(index).row.index);
        }
    }

    @Test public void consoleFlattensTilesBeforeSquashingControls() {
        WidgetConfig config = new WidgetConfig();
        config.style = WidgetConfig.Style.CONSOLE;
        config.cardLayout = WidgetConfig.CardLayout.SINGLE;
        config.fanLayout = WidgetConfig.FanLayout.ROWS;
        config.columns = 4;
        WidgetGeometry.Plan natural = WidgetGeometry.plan(config, 740f, 0f, 1f, 25);
        float tile = tileHeight(natural);
        float segment = WidgetGeometry.CONSOLE_SEGMENT_ROW_DP * natural.density;
        int rows = config.tileRows().size();

        // A little too tall: only the tiles give up height.
        float cell = natural.totalHeight() - tile * 0.2f * rows;
        WidgetGeometry.Plan tight = WidgetGeometry.plan(config, 740f, cell, 1f, 25);
        assertEquals(cell, tight.totalHeight(), 0.5f);
        assertEquals(1f, tight.verticalScale, 0f);
        assertEquals(tile * 0.8f, tileHeight(tight), 0.5f);
        assertEquals(segment, segmentHeight(tight), 0.01f);

        // Far too tall: tiles stop at the minimum aspect and the rest is squashed evenly.
        cell = natural.totalHeight() - tile * 0.6f * rows;
        WidgetGeometry.Plan squashed = WidgetGeometry.plan(config, 740f, cell, 1f, 25);
        assertEquals(cell, squashed.totalHeight(), 0.5f);
        assertTrue(squashed.verticalScale < 1f);
        assertEquals(tile * WidgetGeometry.CONSOLE_MIN_TILE_ASPECT * squashed.verticalScale,
                tileHeight(squashed), 0.5f);
        assertEquals(segment * squashed.verticalScale, segmentHeight(squashed), 0.01f);
    }

    @Test public void consoleFillKeepsTilesSquare() {
        WidgetConfig config = new WidgetConfig();
        config.style = WidgetConfig.Style.CONSOLE;
        WidgetGeometry.Plan natural = WidgetGeometry.plan(config, 740f, 0f, 1f, 25);
        WidgetGeometry.Plan filled = WidgetGeometry.plan(config, 740f,
                natural.totalHeight() + 300f, 1f, 25);
        assertEquals(natural.totalHeight() + 300f, filled.totalHeight(), 0.5f);
        assertEquals(tileHeight(natural), tileHeight(filled), 0.01f);
    }

    private static float tileHeight(WidgetGeometry.Plan plan) {
        for (WidgetGeometry.Strip strip : plan.strips) {
            if (strip.row.kind == WidgetGeometry.RowKind.TILES) {
                return strip.contentHeight;
            }
        }
        throw new AssertionError("no tiles");
    }

    private static float segmentHeight(WidgetGeometry.Plan plan) {
        for (WidgetGeometry.Strip strip : plan.strips) {
            if (strip.row.kind == WidgetGeometry.RowKind.FAN_CONTROLS) {
                return strip.contentHeight;
            }
        }
        throw new AssertionError("no fan buttons");
    }

    @Test public void cardRadiusIgnoresScaleAndSqueeze() {
        WidgetConfig config = new WidgetConfig();
        config.cardRadiusDp = 24;
        config.scalePercent = 100;
        assertEquals(24f * 2f, WidgetGeometry.plan(config, 640f, 0f, 2f, 25).cardRadius, 0f);
        config.scalePercent = 250;
        WidgetGeometry.Plan large = WidgetGeometry.plan(config, 640f, 0f, 2f, 25);
        assertEquals(48f, large.cardRadius, 0f);
        WidgetGeometry.Plan squeezed = WidgetGeometry.plan(config, 640f,
                large.totalHeight() * 0.3f, 2f, 25);
        assertTrue(squeezed.verticalScale < 1f);
        assertEquals(48f, squeezed.cardRadius, 0f);
    }

    @Test public void zoneLeftFollowsLinearLayoutShares() {
        // 897 px in 48 cells: 18 px cells first, the remainder pushed to the end.
        assertEquals(0, WidgetGeometry.zoneLeft(897, 48, 0));
        assertEquals(18, WidgetGeometry.zoneLeft(897, 48, 1));
        int left = WidgetGeometry.zoneLeft(897, 48, 24);
        assertTrue("drifts left of the even split", left < Math.round(24 * 897f / 48));
        assertEquals(897 - 19, WidgetGeometry.zoneLeft(897, 48, 47));
        assertEquals(897, WidgetGeometry.zoneLeft(897, 48, 48));
        assertEquals(0, WidgetGeometry.zoneAt(897, 48, 0));
        assertEquals(1, WidgetGeometry.zoneAt(897, 48, 18));
        assertEquals(24, WidgetGeometry.zoneAt(897, 48, left));
        assertEquals(23, WidgetGeometry.zoneAt(897, 48, left - 1));
        assertEquals(47, WidgetGeometry.zoneAt(897, 48, 896));
        assertEquals(-1, WidgetGeometry.zoneAt(897, 48, -1));
        assertEquals(-1, WidgetGeometry.zoneAt(897, 48, 897));
    }
}
