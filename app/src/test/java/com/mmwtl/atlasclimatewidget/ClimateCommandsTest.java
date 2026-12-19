package com.mmwtl.atlasclimatewidget;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

public final class ClimateCommandsTest {
    private static ClimateStore store(long now) {
        return new ClimateStore();
    }

    @Test public void presetAppliesOnlyMissingLevelsThenTurnsOffWithPowerLast() {
        WidgetConfig config = new WidgetConfig();
        ClimateStore store = store(0);
        ClimateState state = store.snapshot(0);
        CarModel model = CarModel.ATLAS;
        assertTrue(ClimateCommands.togglePreset(config, state, model).isEmpty());
        config.setPresetLevel(ClimateFunction.DRIVER_HEAT, 3);
        config.setPresetLevel(ClimateFunction.WHEEL_HEAT, 2);
        config.setPresetLevel(ClimateFunction.POWER, 1);
        store.putProperty(Hvac.STEERING_WHEEL_HEAT, Gib.AREA_GLOBAL, 2, 0);
        store.putProperty(Hvac.SEAT_HEATING, Hvac.ZONE_DRIVER, 1, 0);
        assertFalse(ClimateCommands.presetState(config, state, model).active);
        List<ClimateCommands.Command> commands = ClimateCommands.togglePreset(config, state, model);
        assertEquals(2, commands.size());
        assertEquals(Hvac.POWER, commands.get(0).id);
        assertEquals(1, (int) commands.get(0).value);
        assertEquals(0, commands.get(0).delayMs);
        assertEquals(Hvac.SEAT_HEATING, commands.get(1).id);
        assertEquals(Hvac.ZONE_DRIVER, commands.get(1).area);
        assertEquals(Hvac.SEAT_HEAT_LEVELS[3], (int) commands.get(1).value);
        assertEquals(ClimateCommands.OFF_SPACING_MS, commands.get(1).delayMs);
        store.putProperty(Hvac.POWER, Gib.AREA_GLOBAL, 1, 0);
        store.putProperty(Hvac.SEAT_HEATING, Hvac.ZONE_DRIVER, 3, 0);
        assertTrue(ClimateCommands.presetState(config, state, model).active);
        commands = ClimateCommands.togglePreset(config, state, model);
        assertEquals(3, commands.size());
        assertEquals(Hvac.POWER, commands.get(2).id);
        for (ClimateCommands.Command command : commands) {
            assertEquals(0, (int) command.value);
        }
    }

    @Test public void blowerChoiceNudgesOrSetsTheSpeed() {
        ClimateStore store = store(0);
        store.putProperty(Hvac.FAN_SPEED, Hvac.ZONE_ROW_1_ALL, Hvac.FAN_SPEED_LEVEL_1 + 2, 0);
        store.putProperty(Hvac.AUTO, Hvac.ZONE_DRIVER, 0, 0);
        ClimateCommands.Command speed = ClimateCommands.stepFan(store.snapshot(0), false, 1, 3)
                .get(0);
        assertEquals(Hvac.FAN_SPEED, speed.id);
        assertEquals(Hvac.FAN_SPEED_LEVEL_1 + 3, (int) speed.value);
        ClimateCommands.Command blower = ClimateCommands.stepFan(store.snapshot(0), true, 1, 3)
                .get(0);
        assertEquals(ClimateCommands.FAN_BLOWER, blower.id);
        assertEquals(ClimateCommands.FAN_BLOWER_UP, (int) blower.value);
    }

    @Test public void togglesFromKnownState() {
        ClimateStore store = store(0);
        store.putProperty(Hvac.AC, Gib.AREA_GLOBAL, 1, 0);
        List<ClimateCommands.Command> commands = ClimateCommands.press(ClimateFunction.AC,
                store.snapshot(0), CarModel.ATLAS, false);
        assertEquals(1, commands.size());
        assertEquals(0d, commands.get(0).value, 0d);
    }

    @Test public void recirculationUsesEncodedValues() {
        ClimateStore store = store(0);
        store.putProperty(Hvac.CIRCULATION, Gib.AREA_GLOBAL, Hvac.CIRCULATION_OUTSIDE, 0);
        ClimateCommands.Command command = ClimateCommands.press(ClimateFunction.RECIRCULATION,
                store.snapshot(0), CarModel.ATLAS, false).get(0);
        assertEquals(Hvac.CIRCULATION_INNER, (int) command.value);
    }

    @Test public void recirculationIconFollowsTheAirSource() {
        ClimateFunction function = ClimateFunction.RECIRCULATION;
        ClimateStore store = store(0);
        store.putProperty(Hvac.CIRCULATION, Gib.AREA_GLOBAL, Hvac.CIRCULATION_OUTSIDE, 0);
        int outside = ClimateCommands.tileState(function, store.snapshot(0), CarModel.ATLAS).level;
        assertEquals(R.drawable.ic_fn_outside_air, function.icon(WidgetConfig.IconSet.ATLAS, outside));
        assertEquals(R.drawable.ic_oem_outside_air, function.icon(WidgetConfig.IconSet.OEM, outside));

        store.putProperty(Hvac.CIRCULATION, Gib.AREA_GLOBAL, Hvac.CIRCULATION_INNER, 1);
        int inner = ClimateCommands.tileState(function, store.snapshot(1), CarModel.ATLAS).level;
        assertEquals(R.drawable.ic_oem_recirculation, function.icon(WidgetConfig.IconSet.ATLAS, inner));
        assertEquals(R.drawable.ic_oem_recirculation, function.icon(WidgetConfig.IconSet.OEM, inner));
    }

    @Test public void interiorLightSwitchesEveryZoneFromThePassengers() {
        ClimateStore store = store(0);
        store.putProperty(Hvac.READING_LIGHT, Hvac.ZONE_PASSENGER, 1, 0);
        ClimateState state = store.snapshot(0);
        assertTrue(ClimateCommands.tileState(ClimateFunction.INTERIOR_LIGHT, state,
                CarModel.ATLAS).active);
        List<ClimateCommands.Command> commands = ClimateCommands.press(
                ClimateFunction.INTERIOR_LIGHT, state, CarModel.ATLAS, false);
        assertEquals(Hvac.READING_LIGHT_ZONES.length, commands.size());
        for (int index = 0; index < commands.size(); index++) {
            assertEquals(Hvac.READING_LIGHT, commands.get(index).id);
            assertEquals(Hvac.READING_LIGHT_ZONES[index], commands.get(index).area);
            assertEquals(0d, commands.get(index).value, 0d);
        }
    }

    @Test public void interiorLightIsOnWhileAnyZoneIs() {
        ClimateStore store = store(0);
        store.putProperty(Hvac.READING_LIGHT, Hvac.ZONE_PASSENGER, 0, 0);
        store.putProperty(Hvac.READING_LIGHT, Hvac.ZONE_DRIVER, 1, 0);
        ClimateState state = store.snapshot(0);
        assertTrue(ClimateCommands.tileState(ClimateFunction.INTERIOR_LIGHT, state,
                CarModel.ATLAS).active);
        for (ClimateCommands.Command command : ClimateCommands.press(
                ClimateFunction.INTERIOR_LIGHT, state, CarModel.ATLAS, false)) {
            assertEquals(0d, command.value, 0d);
        }
    }

    @Test public void unknownBodyTilesSendNothing() {
        ClimateState state = store(0).snapshot(0);
        assertTrue(ClimateCommands.press(ClimateFunction.TRUNK, state, CarModel.ATLAS,
                false).isEmpty());
        assertTrue(ClimateCommands.press(ClimateFunction.MIRRORS, state, CarModel.ATLAS,
                false).isEmpty());
        assertTrue(ClimateCommands.press(ClimateFunction.HEADLIGHTS, state, CarModel.PREFACE,
                false).isEmpty());
    }

    @Test public void trunkIgnoresTheGlobalDoor() {
        ClimateStore store = store(0);
        store.putProperty(Hvac.DOOR, Gib.AREA_GLOBAL, 1, 0);
        ClimateState state = store.snapshot(0);
        assertFalse(ClimateCommands.tileState(ClimateFunction.TRUNK, state,
                CarModel.ATLAS).known);
        assertTrue(ClimateCommands.press(ClimateFunction.TRUNK, state, CarModel.ATLAS,
                false).isEmpty());
    }

    @Test public void autoHoldOnlyTogglesConfirmedBinaryValues() {
        assertConfirmedToggle(ClimateFunction.AUTO_HOLD, 537265152);
    }

    @Test public void hdcOnlyTogglesConfirmedBinaryValues() {
        assertConfirmedToggle(ClimateFunction.HDC, 537265408);
    }

    private void assertConfirmedToggle(ClimateFunction hold, int id) {
        ClimateStore store = store(0);
        assertFalse(hold.canSwitchOff());
        for (int value : new int[]{0, 1, -1, 0, 2}) {
            store.putProperty(id, Gib.AREA_GLOBAL, value, 0);
            ClimateState state = store.snapshot(0);
            ClimateCommands.TileState tile = ClimateCommands.tileState(hold, state, CarModel.ATLAS);
            if (value == 0 || value == 1) {
                assertTrue(tile.known);
                assertEquals(value == 1, tile.active);
                ClimateCommands.Command command = ClimateCommands.press(hold, state,
                        CarModel.ATLAS, false).get(0);
                assertEquals(id, command.id);
                assertEquals(Gib.AREA_GLOBAL, command.area);
                assertEquals(1 - value, (int) command.value);
                assertFalse(command.isOptimistic());
            } else {
                assertFalse(tile.known);
                assertTrue(ClimateCommands.press(hold, state, CarModel.ATLAS, false).isEmpty());
                assertTrue(ClimateCommands.switchOff(hold, state, CarModel.ATLAS).isEmpty());
            }
        }
    }

    @Test public void binaryTilesFollowTheirOwnPropertyAndIgnoreFailedReads() {
        for (ClimateFunction tile : new ClimateFunction[]{ClimateFunction.TRACTION,
                ClimateFunction.START_STOP, ClimateFunction.MIRROR_DEFROST}) {
            ClimateStore store = store(0);
            int id = tile.propertyId(CarModel.ATLAS);
            for (int value : new int[]{0, 1}) {
                store.putProperty(id, Gib.AREA_GLOBAL, value, 0);
                ClimateState state = store.snapshot(0);
                assertEquals(value == 1, ClimateCommands.tileState(tile, state, CarModel.ATLAS).active);
                ClimateCommands.Command command = ClimateCommands.press(tile, state,
                        CarModel.ATLAS, false).get(0);
                assertEquals(id, command.id);
                assertEquals(1 - value, (int) command.value);
            }
            store.putProperty(id, Gib.AREA_GLOBAL, -1, 0);
            assertTrue(ClimateCommands.press(tile, store.snapshot(0), CarModel.ATLAS, false).isEmpty());
        }
    }

    @Test public void trunkOpensInItsZone() {
        ClimateStore store = store(0);
        store.putProperty(Hvac.DOOR, Hvac.ZONE_TRUNK, 0, 0);
        ClimateCommands.Command command = ClimateCommands.press(ClimateFunction.TRUNK,
                store.snapshot(0), CarModel.ATLAS, false).get(0);
        assertEquals(Hvac.ZONE_TRUNK, command.area);
        assertEquals(1, (int) command.value);
    }

    @Test public void headlightsStepUpwardsEvenFromMax() {
        ClimateStore store = store(0);
        store.putProperty(Hvac.EXTERIOR_LIGHT, Gib.AREA_GLOBAL, 0, 0);
        assertEquals(Hvac.EXTERIOR_LIGHT_LEVELS[1], (int) ClimateCommands.press(
                ClimateFunction.HEADLIGHTS, store.snapshot(0), CarModel.PREFACE, true)
                .get(0).value);
    }

    @Test public void unsupportedBodyTilesCannotSendCommandsOrAppearActive() {
        ClimateStore store = store(0);
        store.putProperty(Hvac.EXTERIOR_LIGHT, Gib.AREA_GLOBAL,
                Hvac.EXTERIOR_LIGHT_LEVELS[3], 0);
        ClimateState state = store.snapshot(0);
        for (CarModel model : CarModel.values()) {
            boolean preface = model == CarModel.PREFACE;
            assertEquals(preface, !ClimateCommands.press(ClimateFunction.HEADLIGHTS,
                    state, model, false).isEmpty());
            assertEquals(preface, ClimateCommands.tileState(ClimateFunction.HEADLIGHTS,
                    state, model).active);
            assertEquals(!preface, !ClimateCommands.press(ClimateFunction.SEAT_MEMORY,
                    state, model, false).isEmpty());
            assertEquals(!preface, ClimateCommands.tileState(ClimateFunction.SEAT_MEMORY,
                    state, model).known);
        }
    }

    @Test public void bodyFunctionsAreNotSwitchedOffWithTheClimate() {
        assertFalse(ClimateFunction.TRUNK.canSwitchOff());
        assertFalse(ClimateFunction.HEADLIGHTS.canSwitchOff());
        assertFalse(ClimateFunction.INTERIOR_LIGHT.canSwitchOff());
        assertTrue(ClimateFunction.WHEEL_HEAT.canSwitchOff());
    }

    @Test public void cyclesSeatHeatForwardAndFromMax() {
        ClimateStore store = store(0);
        store.putProperty(Hvac.SEAT_HEATING, Hvac.ZONE_DRIVER, Hvac.SEAT_HEAT_LEVELS[3], 0);
        ClimateState state = store.snapshot(0);
        assertEquals(0, (int) ClimateCommands.press(ClimateFunction.DRIVER_HEAT, state,
                CarModel.ATLAS, false).get(0).value);
        assertEquals(Hvac.SEAT_HEAT_LEVELS[2], (int) ClimateCommands.press(
                ClimateFunction.DRIVER_HEAT, state, CarModel.ATLAS, true).get(0).value);
        ClimateStore off = store(0);
        off.putProperty(Hvac.SEAT_HEATING, Hvac.ZONE_DRIVER, 0, 0);
        assertEquals(Hvac.SEAT_HEAT_LEVELS[3], (int) ClimateCommands.press(
                ClimateFunction.DRIVER_HEAT, off.snapshot(0), CarModel.ATLAS, true).get(0).value);
    }

    @Test public void sunroofStepsThroughStopsAsFloats() {
        ClimateStore store = store(0);
        store.putProperty(Hvac.WINDOW_POS, Hvac.ZONE_SUNROOF, 20, 0);
        store.putProperty(Hvac.WINDOW_POS, Hvac.ZONE_SUNSHADE, 100, 0);
        ClimateState state = store.snapshot(0);
        List<ClimateCommands.Command> commands = ClimateCommands.press(ClimateFunction.SUNROOF,
                state, CarModel.ATLAS, false);
        assertEquals(1, commands.size());
        assertEquals(ClimateCommands.Command.Type.FLOAT, commands.get(0).type);
        assertEquals(Hvac.ZONE_SUNROOF, commands.get(0).area);
        assertEquals(100d, commands.get(0).value, 0d);
    }

    @Test public void levelsFromMaxDoesNotReverseRoofControls() {
        ClimateStore store = store(0);
        store.putProperty(Hvac.WINDOW_POS, Hvac.ZONE_SUNROOF, 0, 0);
        store.putProperty(Hvac.SUNROOF_TILT, Hvac.ZONE_SUNROOF, 0, 0);
        store.putProperty(Hvac.WINDOW_POS, Hvac.ZONE_SUNSHADE, 0, 0);
        ClimateState state = store.snapshot(0);
        List<ClimateCommands.Command> roof = ClimateCommands.press(ClimateFunction.SUNROOF,
                state, CarModel.ATLAS, true);
        assertTilt(roof.subList(1, 3), 1);
        assertEquals(20d, ClimateCommands.press(ClimateFunction.SUNSHADE, state, CarModel.ATLAS,
                true).get(0).value, 0d);
    }

    @Test public void sunroofAiringIsSentAsTiltAndClosedByIt() {
        ClimateStore store = store(0);
        store.putProperty(Hvac.WINDOW_POS, Hvac.ZONE_SUNROOF, 0, 0);
        store.putProperty(Hvac.WINDOW_POS, Hvac.ZONE_SUNSHADE, 100, 0);
        List<ClimateCommands.Command> commands = ClimateCommands.press(ClimateFunction.SUNROOF,
                store.snapshot(0), CarModel.ATLAS, false);
        assertTilt(commands, 1);

        store.putProperty(Hvac.SUNROOF_TILT, Hvac.ZONE_SUNROOF, 1, 0);
        ClimateState airing = store.snapshot(0);
        ClimateCommands.TileState tile = ClimateCommands.tileState(ClimateFunction.SUNROOF,
                airing, CarModel.ATLAS);
        assertTrue(tile.active);
        assertEquals(ClimateCommands.SUNROOF_AIRING, tile.level);
        commands = ClimateCommands.press(ClimateFunction.SUNROOF, airing, CarModel.ATLAS, false);
        assertEquals(1, commands.size());
        assertEquals(Hvac.WINDOW_POS, commands.get(0).id);
        assertEquals(20d, commands.get(0).value, 0d);

        store.putProperty(Hvac.WINDOW_POS, Hvac.ZONE_SUNROOF, 100, 0);
        commands = ClimateCommands.press(ClimateFunction.SUNROOF, store.snapshot(0),
                CarModel.ATLAS, false);
        assertTilt(commands.subList(0, 2), 0);
        assertEquals(3, commands.size());
        assertEquals(0d, commands.get(2).value, 0d);
    }

    @Test public void closingFullyOpenSunroofSetsPositionOnly() {
        ClimateStore store = store(0);
        store.putProperty(Hvac.WINDOW_POS, Hvac.ZONE_SUNROOF, 100, 0);
        store.putProperty(Hvac.SUNROOF_TILT, Hvac.ZONE_SUNROOF, 0, 0);
        List<ClimateCommands.Command> commands = ClimateCommands.press(ClimateFunction.SUNROOF,
                store.snapshot(0), CarModel.ATLAS, false);
        assertEquals(1, commands.size());
        assertEquals(Hvac.WINDOW_POS, commands.get(0).id);
        assertEquals(0d, commands.get(0).value, 0d);
    }

    private static void assertTilt(List<ClimateCommands.Command> commands, int value) {
        assertEquals(2, commands.size());
        for (ClimateCommands.Command command : commands) {
            assertEquals(Hvac.SUNROOF_TILT, command.id);
            assertEquals(ClimateCommands.Command.Type.INT, command.type);
            assertEquals(value, (int) command.value);
        }
        assertEquals(Hvac.ZONE_SUNROOF, commands.get(0).area);
        assertEquals(Gib.AREA_GLOBAL, commands.get(1).area);
    }

    @Test public void positionIndexCountsAnyOpeningAndNearStops() {
        assertEquals(0, ClimateCommands.positionIndex(ClimateFunction.SUNROOF, 1));
        assertEquals(1, ClimateCommands.positionIndex(ClimateFunction.SUNROOF, 5));
        assertEquals(1, ClimateCommands.positionIndex(ClimateFunction.SUNROOF, 8));
        assertEquals(2, ClimateCommands.positionIndex(ClimateFunction.SUNROOF, 19));
        assertEquals(2, ClimateCommands.positionIndex(ClimateFunction.SUNROOF, 80));
        assertEquals(3, ClimateCommands.positionIndex(ClimateFunction.SUNROOF, 100));
        assertEquals(2, ClimateCommands.positionIndex(ClimateFunction.SUNSHADE, 49));
    }

    @Test public void sunshadeCannotCloseUnderOpenSunroof() {
        ClimateStore store = store(0);
        store.putProperty(Hvac.WINDOW_POS, Hvac.ZONE_SUNROOF, 50, 0);
        store.putProperty(Hvac.WINDOW_POS, Hvac.ZONE_SUNSHADE, 100, 0);
        ClimateState state = store.snapshot(0);
        assertEquals(20d, ClimateCommands.press(ClimateFunction.SUNSHADE, state,
                CarModel.ATLAS, false).get(0).value, 0d);
        ClimateStore lowest = store(0);
        lowest.putProperty(Hvac.WINDOW_POS, Hvac.ZONE_SUNROOF, 50, 0);
        lowest.putProperty(Hvac.WINDOW_POS, Hvac.ZONE_SUNSHADE, 20, 0);
        assertEquals(50d, ClimateCommands.press(ClimateFunction.SUNSHADE, lowest.snapshot(0),
                CarModel.ATLAS, false).get(0).value, 0d);

        ClimateStore closed = store(0);
        closed.putProperty(Hvac.WINDOW_POS, Hvac.ZONE_SUNROOF, 0, 0);
        closed.putProperty(Hvac.WINDOW_POS, Hvac.ZONE_SUNSHADE, 100, 0);
        assertEquals(0d, ClimateCommands.press(ClimateFunction.SUNSHADE, closed.snapshot(0),
                CarModel.ATLAS, false).get(0).value, 0d);
    }

    @Test public void openingSunroofOpensClosedSunshadeFirst() {
        ClimateStore store = store(0);
        store.putProperty(Hvac.WINDOW_POS, Hvac.ZONE_SUNROOF, 0, 0);
        store.putProperty(Hvac.WINDOW_POS, Hvac.ZONE_SUNSHADE, 0, 0);
        List<ClimateCommands.Command> commands = ClimateCommands.press(ClimateFunction.SUNROOF,
                store.snapshot(0), CarModel.ATLAS, false);
        assertEquals(3, commands.size());
        assertEquals(Hvac.ZONE_SUNSHADE, commands.get(0).area);
        assertEquals(20d, commands.get(0).value, 0d);
        assertEquals(0L, commands.get(0).delayMs);
        assertTilt(commands.subList(1, 3), 1);
        // The sunroof waits for the sunshade, so the car takes both.
        assertEquals(ClimateCommands.SUNSHADE_LEAD_MS, commands.get(1).delayMs);
        assertEquals(0L, commands.get(2).delayMs);

        store.putProperty(Hvac.WINDOW_POS, Hvac.ZONE_SUNROOF, 20, 0);
        commands = ClimateCommands.press(ClimateFunction.SUNROOF, store.snapshot(0),
                CarModel.ATLAS, false);
        assertEquals(100d, commands.get(0).value, 0d);
        assertEquals(100d, commands.get(1).value, 0d);
        assertEquals(ClimateCommands.SUNSHADE_LEAD_MS, commands.get(1).delayMs);

        store.putProperty(Hvac.WINDOW_POS, Hvac.ZONE_SUNSHADE, 100, 0);
        commands = ClimateCommands.press(ClimateFunction.SUNROOF, store.snapshot(0),
                CarModel.ATLAS, false);
        assertEquals(1, commands.size());
        assertEquals(0L, commands.get(0).delayMs);
    }

    @Test public void levelIndexAcceptsShortAndAliasValues() {
        assertEquals(2, ClimateCommands.levelIndex(ClimateFunction.DRIVER_HEAT, 2));
        assertEquals(3, ClimateCommands.levelIndex(ClimateFunction.DRIVER_HEAT, 0x1005020F));
        assertEquals(1, ClimateCommands.levelIndex(ClimateFunction.WHEEL_HEAT,
                Hvac.STEERING_HEAT_LEVELS[1]));
        assertEquals(0, ClimateCommands.levelIndex(ClimateFunction.WHEEL_HEAT, 777));
    }

    @Test public void blowModesCombineAndNeverTurnEverythingOff() {
        ClimateStore store = store(0);
        store.putProperty(Hvac.BLOWING_MODE, Hvac.ZONE_DRIVER, Hvac.BLOWING_FACE, 0);
        ClimateState state = store.snapshot(0);
        assertEquals(Hvac.BLOWING_FACE_AND_LEG, (int) ClimateCommands.press(
                ClimateFunction.BLOW_LEGS, state, CarModel.ATLAS, false).get(0).value);
        assertTrue(ClimateCommands.press(ClimateFunction.BLOW_FACE, state, CarModel.ATLAS,
                false).isEmpty());
        for (int bits = 1; bits <= 7; bits++) {
            assertEquals(bits, ClimateCommands.blowBits(ClimateCommands.blowMode(bits)));
        }
    }

    @Test public void windshieldIdDependsOnModel() {
        assertEquals(Hvac.WINDSHIELD_HEAT_ATLAS,
                ClimateFunction.WINDSHIELD_HEAT.propertyId(CarModel.ATLAS));
        assertEquals(Hvac.WINDSHIELD_HEAT_PREFACE,
                ClimateFunction.WINDSHIELD_HEAT.propertyId(CarModel.PREFACE));
    }

    @Test public void temperatureStepsClampAndSnap() {
        ClimateStore store = store(0);
        store.putProperty(Hvac.TEMP, Hvac.ZONE_DRIVER, 21.5, 0);
        ClimateState state = store.snapshot(0);
        assertEquals(22f, (float) ClimateCommands.stepTemperature(state, Hvac.ZONE_DRIVER, 1,
                0.5f).get(0).value, 0.001f);
        assertEquals(22f, (float) ClimateCommands.stepTemperature(state, Hvac.ZONE_DRIVER, 1,
                1f).get(0).value, 0.001f);
        assertEquals(21f, (float) ClimateCommands.stepTemperature(state, Hvac.ZONE_DRIVER, -1,
                1f).get(0).value, 0.001f);
        ClimateStore max = store(0);
        max.putProperty(Hvac.TEMP, Hvac.ZONE_DRIVER, 28, 0);
        assertTrue(ClimateCommands.stepTemperature(max.snapshot(0), Hvac.ZONE_DRIVER, 1, 0.5f)
                .isEmpty());
        assertEquals(16f, (float) ClimateCommands.setTemperature(state, Hvac.ZONE_DRIVER, 3f)
                .get(0).value, 0.001f);
    }

    @Test public void temperatureRangeUsesCarLimitsWhenValid() {
        ClimateStore store = store(0);
        store.putProperty(Hvac.TEMP_MIN, Gib.AREA_GLOBAL, 15.5, 0);
        store.putProperty(Hvac.TEMP_MAX, Gib.AREA_GLOBAL, 28.5, 0);
        ClimateCommands.TempRange range = ClimateCommands.tempRange(store.snapshot(0));
        assertEquals(15.5f, range.min, 0f);
        assertEquals(27, range.steps());
        assertEquals(ClimateCommands.TempRange.class, range.getClass());
        assertEquals(25, ClimateCommands.tempRange(ClimateState.EMPTY).steps());
    }

    @Test public void fanStepsManualAndAutoProfiles() {
        ClimateStore store = store(0);
        store.putProperty(Hvac.FAN_SPEED, Hvac.ZONE_ROW_1_ALL, Hvac.FAN_SPEED_LEVEL_1 + 8, 0);
        store.putProperty(Hvac.AUTO_FAN_SETTING, Hvac.ZONE_ROW_1_ALL, 0, 0);
        assertTrue(ClimateCommands.stepFan(store.snapshot(0), CarModel.ATLAS, 1, 3).isEmpty());
        assertEquals(Hvac.FAN_SPEED_LEVEL_1 + 7, (int) ClimateCommands.stepFan(
                store.snapshot(0), CarModel.ATLAS, -1, 3).get(0).value);

        ClimateStore auto = store(0);
        auto.putProperty(Hvac.AUTO_FAN_SETTING, Hvac.ZONE_ROW_1_ALL, Hvac.AUTO_FAN_NORMAL, 0);
        ClimateCommands.FanState fan = ClimateCommands.fanState(auto.snapshot(0));
        assertTrue(fan.auto);
        assertEquals(Hvac.AUTO_FAN_HIGHER, (int) ClimateCommands.stepFan(auto.snapshot(0),
                CarModel.ATLAS, 1, 3).get(0).value);
        assertEquals(Hvac.AUTO_FAN_HIGH, (int) ClimateCommands.stepFan(auto.snapshot(0),
                CarModel.ATLAS, 1, 5).get(0).value);
        // Every model steps the presets in AUTO, as the bar shows them.
        assertEquals(Hvac.AUTO_FAN_HIGHER, (int) ClimateCommands.stepFan(auto.snapshot(0),
                CarModel.PREFACE, 1, 3).get(0).value);
        assertEquals(Hvac.AUTO_FAN_HIGH, (int) ClimateCommands.stepFan(auto.snapshot(0),
                CarModel.CITYRAY, 1, 5).get(0).value);
        ClimateCommands.Command nudge = ClimateCommands.stepFan(store(0).snapshot(0),
                CarModel.PREFACE, 1, 3).get(0);
        assertEquals(ClimateCommands.FAN_BLOWER_UP, (int) nudge.value);
        assertNull("AUTO decides the nudge's outcome",
                ClimateCommands.nudgedFanSpeed(auto.snapshot(0), nudge));

        ClimateStore manual = store(0);
        manual.putProperty(Hvac.FAN_SPEED, Hvac.ZONE_ROW_1_ALL, Hvac.FAN_SPEED_LEVEL_1 + 2, 0);
        manual.putProperty(Hvac.AUTO_FAN_SETTING, Hvac.ZONE_ROW_1_ALL, 0, 0);
        ClimateCommands.Command up = ClimateCommands.stepFan(manual.snapshot(0),
                CarModel.CITYRAY, 1, 3).get(0);
        ClimateCommands.Command down = ClimateCommands.stepFan(manual.snapshot(0),
                CarModel.CITYRAY, -1, 3).get(0);
        assertFalse(up.isOptimistic());
        assertEquals(Hvac.FAN_SPEED_LEVEL_1 + 3,
                (int) ClimateCommands.nudgedFanSpeed(manual.snapshot(0), up));
        assertEquals(Hvac.FAN_SPEED_LEVEL_1 + 1,
                (int) ClimateCommands.nudgedFanSpeed(manual.snapshot(0), down));
        manual.putProperty(Hvac.FAN_SPEED, Hvac.ZONE_ROW_1_ALL, Hvac.FAN_SPEED_LEVEL_1 + 8, 0);
        assertNull("nothing above the top speed", ClimateCommands.nudgedFanSpeed(
                manual.snapshot(0), up));
        assertNull(ClimateCommands.nudgedFanSpeed(store(0).snapshot(0), up));
    }

    @Test public void fanPresetsMapToAutoFanProfiles() {
        assertEquals(Hvac.AUTO_FAN_QUIETER,
                (int) ClimateCommands.setFanPreset(0, 3).get(0).value);
        assertEquals(Hvac.AUTO_FAN_HIGHER,
                (int) ClimateCommands.setFanPreset(9, 3).get(0).value);
        assertEquals(Hvac.AUTO_FAN_SILENT,
                (int) ClimateCommands.setFanPreset(1, 5).get(0).value);
        assertEquals(Hvac.AUTO_FAN_HIGH,
                (int) ClimateCommands.setFanPreset(3, 5).get(0).value);
        ClimateStore store = new ClimateStore();
        store.putProperty(Hvac.AUTO_FAN_SETTING, Hvac.ZONE_ROW_1_ALL, Hvac.AUTO_FAN_NORMAL, 0);
        assertEquals(1, ClimateCommands.fanPreset(store.snapshot(0), 3));
        assertEquals(2, ClimateCommands.fanPreset(store.snapshot(0), 5));
        assertEquals(-1, ClimateCommands.fanPreset(ClimateState.EMPTY, 3));
    }

    @Test public void unknownStateIsReported() {
        ClimateCommands.TileState state = ClimateCommands.tileState(ClimateFunction.AC,
                ClimateState.EMPTY, CarModel.ATLAS);
        assertFalse(state.known);
        assertTrue(ClimateCommands.tileState(ClimateFunction.ME_HOT, ClimateState.EMPTY,
                CarModel.ATLAS).known);
    }

    @Test public void directionsRestInAutoAndPresetsOutsideIt() {
        ClimateStore store = store(0);
        store.putProperty(Hvac.BLOWING_MODE, Hvac.ZONE_DRIVER, Hvac.BLOWING_FACE_AND_LEG, 0);
        store.putProperty(Hvac.AUTO_FAN_SETTING, Hvac.ZONE_ROW_1_ALL, Hvac.AUTO_FAN_NORMAL, 0);
        ClimateState unknown = store.snapshot(0);
        assertFalse(ClimateCommands.tileState(ClimateFunction.BLOW_LEGS, unknown,
                CarModel.ATLAS).dormant);
        assertFalse(ClimateCommands.tileState(ClimateFunction.FAN_NORMAL, unknown,
                CarModel.ATLAS).dormant);

        store.putProperty(Hvac.AUTO, Hvac.ZONE_DRIVER, 1, 0);
        ClimateState auto = store.snapshot(0);
        ClimateCommands.TileState legs = ClimateCommands.tileState(ClimateFunction.BLOW_LEGS,
                auto, CarModel.ATLAS);
        assertTrue(legs.dormant);
        assertTrue(legs.active);
        // The Atlas reports no direction at all in AUTO.
        store.putProperty(Hvac.BLOWING_MODE, Hvac.ZONE_DRIVER, Hvac.BLOWING_AUTO, 0);
        assertFalse(ClimateCommands.tileState(ClimateFunction.BLOW_LEGS, store.snapshot(0),
                CarModel.ATLAS).active);
        store.putProperty(Hvac.BLOWING_MODE, Hvac.ZONE_DRIVER, Hvac.BLOWING_FACE_AND_LEG, 0);
        assertFalse(ClimateCommands.tileState(ClimateFunction.FAN_NORMAL, auto,
                CarModel.ATLAS).dormant);
        assertTrue(ClimateCommands.fanState(auto).auto);
        // In AUTO a tap picks only the tapped direction instead of toggling the kept ones.
        assertEquals(Hvac.BLOWING_LEG, (int) ClimateCommands.press(ClimateFunction.BLOW_LEGS,
                auto, CarModel.ATLAS, false).get(0).value);

        store.putProperty(Hvac.AUTO, Hvac.ZONE_DRIVER, 0, 0);
        ClimateState manual = store.snapshot(0);
        assertFalse(ClimateCommands.tileState(ClimateFunction.BLOW_LEGS, manual,
                CarModel.ATLAS).dormant);
        assertTrue(ClimateCommands.tileState(ClimateFunction.FAN_NORMAL, manual,
                CarModel.ATLAS).dormant);
    }

    @Test public void climateOffRestsTheFanBlockInTheModeItWasSwitchedOffIn() {
        ClimateStore store = store(0);
        store.putProperty(Hvac.POWER, Gib.AREA_GLOBAL, 1, 0);
        store.putProperty(Hvac.AUTO, Hvac.ZONE_DRIVER, 1, 0);
        store.putProperty(Hvac.AUTO_FAN_SETTING, Hvac.ZONE_ROW_1_ALL, Hvac.AUTO_FAN_NORMAL, 0);
        store.putProperty(Hvac.BLOWING_MODE, Hvac.ZONE_DRIVER, Hvac.BLOWING_FACE_AND_LEG, 0);
        assertFalse(ClimateCommands.powerOff(store.snapshot(0)));
        // The car reports AUTO off and a manual direction while the climate is off.
        store.putProperty(Hvac.AUTO, Hvac.ZONE_DRIVER, 0, 10_000);
        store.putProperty(Hvac.POWER, Gib.AREA_GLOBAL, 0, 10_000);
        store.putProperty(Hvac.FAN_SPEED, Hvac.ZONE_ROW_1_ALL, Hvac.FAN_SPEED_OFF, 10_000);
        ClimateState off = store.snapshot(10_000);
        assertTrue(ClimateCommands.powerOff(off));
        assertEquals(Boolean.FALSE, ClimateCommands.autoMode(off));
        assertTrue(ClimateCommands.fanState(off).auto);
        ClimateCommands.TileState legs = ClimateCommands.tileState(ClimateFunction.BLOW_LEGS,
                off, CarModel.ATLAS);
        assertTrue(legs.dormant);
        assertTrue(legs.active);
        assertTrue(ClimateCommands.tileState(ClimateFunction.FAN_NORMAL, off,
                CarModel.ATLAS).dormant);
        // A direction tap picks only that direction rather than toggling the kept ones off.
        assertEquals(Hvac.BLOWING_LEG, (int) ClimateCommands.press(ClimateFunction.BLOW_LEGS,
                off, CarModel.ATLAS, false).get(0).value);
        // The bar steps the kept presets and switches AUTO on first.
        List<ClimateCommands.Command> step = ClimateCommands.stepFan(off, CarModel.ATLAS, 1, 3);
        assertEquals(2, step.size());
        assertEquals(Hvac.AUTO, step.get(0).id);
        assertEquals(Hvac.AUTO_FAN_HIGHER, (int) step.get(1).value);

        store.putProperty(Hvac.POWER, Gib.AREA_GLOBAL, 1, 20_000);
        assertFalse(ClimateCommands.fanState(store.snapshot(20_000)).auto);
        assertFalse(ClimateCommands.tileState(ClimateFunction.BLOW_LEGS, store.snapshot(20_000),
                CarModel.ATLAS).dormant);
    }

    @Test public void presetInManualModeTurnsAutoOnFirst() {
        ClimateStore store = store(0);
        store.putProperty(Hvac.AUTO, Hvac.ZONE_DRIVER, 0, 0);
        List<ClimateCommands.Command> commands = ClimateCommands.setFanPreset(
                store.snapshot(0), 2, 3);
        assertEquals(2, commands.size());
        assertEquals(Hvac.AUTO, commands.get(0).id);
        assertEquals(1, (int) commands.get(0).value);
        assertEquals(0L, commands.get(0).delayMs);
        assertEquals(Hvac.AUTO_FAN_HIGHER, (int) commands.get(1).value);
        assertTrue(commands.get(1).delayMs > 0L);
        assertEquals(2, ClimateCommands.press(ClimateFunction.FAN_SOFT, store.snapshot(0),
                CarModel.ATLAS, false).size());

        store.putProperty(Hvac.AUTO, Hvac.ZONE_DRIVER, 1, 0);
        assertEquals(1, ClimateCommands.setFanPreset(store.snapshot(0), 2, 3).size());
    }

    @Test public void fanSpeedInAutoLeavesAutoFirst() {
        ClimateStore store = store(0);
        store.putProperty(Hvac.AUTO, Hvac.ZONE_DRIVER, 1, 0);
        store.putProperty(Hvac.AUTO_FAN_SETTING, Hvac.ZONE_ROW_1_ALL, Hvac.AUTO_FAN_NORMAL, 0);
        List<ClimateCommands.Command> commands = ClimateCommands.setFan(store.snapshot(0), 4);
        assertEquals(2, commands.size());
        assertEquals(Hvac.AUTO, commands.get(0).id);
        assertEquals(0, (int) commands.get(0).value);
        assertEquals(Hvac.FAN_SPEED_LEVEL_1 + 3, (int) commands.get(1).value);
        assertTrue(commands.get(1).delayMs > 0L);

        // The kept profile does not mean AUTO once the car reports AUTO off.
        store.putProperty(Hvac.AUTO, Hvac.ZONE_DRIVER, 0, 0);
        store.putProperty(Hvac.FAN_SPEED, Hvac.ZONE_ROW_1_ALL, Hvac.FAN_SPEED_LEVEL_1 + 3, 0);
        assertFalse(ClimateCommands.fanState(store.snapshot(0)).auto);
        assertEquals(1, ClimateCommands.setFan(store.snapshot(0), 5).size());
    }

    @Test public void switchOffSendsOnlyWhatIsOnSpacedAndPowerLast() {
        ClimateStore store = store(0);
        store.putProperty(Hvac.SEAT_HEATING, Hvac.ZONE_DRIVER, Hvac.SEAT_HEAT_LEVELS[2], 0);
        store.putProperty(Hvac.SEAT_HEATING, Hvac.ZONE_PASSENGER, 0, 0);
        store.putProperty(Hvac.POWER, Gib.AREA_GLOBAL, 1, 0);
        store.putProperty(Hvac.CIRCULATION, Gib.AREA_GLOBAL, Hvac.CIRCULATION_INNER, 0);
        List<ClimateCommands.Command> commands = ClimateCommands.switchOff(Arrays.asList(
                ClimateFunction.POWER, ClimateFunction.DRIVER_HEAT,
                ClimateFunction.PASSENGER_HEAT, ClimateFunction.RECIRCULATION,
                ClimateFunction.WHEEL_HEAT, ClimateFunction.SUNROOF),
                store.snapshot(0), CarModel.ATLAS);
        assertEquals(4, commands.size());
        assertEquals(Hvac.SEAT_HEATING, commands.get(0).id);
        assertEquals(Hvac.ZONE_DRIVER, commands.get(0).area);
        assertEquals(0d, commands.get(0).value, 0d);
        assertEquals(0L, commands.get(0).delayMs);
        assertEquals(Hvac.CIRCULATION_OUTSIDE, (int) commands.get(1).value);
        // An unknown wheel heating is switched off as well.
        assertEquals(Hvac.STEERING_WHEEL_HEAT, commands.get(2).id);
        assertEquals(ClimateCommands.OFF_SPACING_MS, commands.get(2).delayMs);
        assertEquals(Hvac.POWER, commands.get(3).id);
        assertEquals(0d, commands.get(3).value, 0d);
    }

    @Test public void switchOffTileIsLitWhileATargetIsOn() {
        List<ClimateFunction> targets = Arrays.asList(
                ClimateFunction.DRIVER_HEAT, ClimateFunction.WHEEL_HEAT);
        ClimateStore store = store(0);
        assertFalse(ClimateCommands.offState(targets, store.snapshot(0), CarModel.ATLAS).known);
        store.putProperty(Hvac.SEAT_HEATING, Hvac.ZONE_DRIVER, 0, 0);
        ClimateCommands.TileState off = ClimateCommands.offState(targets, store.snapshot(0),
                CarModel.ATLAS);
        assertTrue(off.known);
        assertFalse(off.active);
        assertTrue(ClimateCommands.switchOff(Arrays.asList(ClimateFunction.DRIVER_HEAT),
                store.snapshot(0), CarModel.ATLAS).isEmpty());
        store.putProperty(Hvac.STEERING_WHEEL_HEAT, Gib.AREA_GLOBAL,
                Hvac.STEERING_HEAT_LEVELS[1], 0);
        assertTrue(ClimateCommands.offState(targets, store.snapshot(0), CarModel.ATLAS).active);
    }

    @Test public void autoSwitchedOffWinsOverAutoSpeed() {
        ClimateStore store = store(0);
        store.putProperty(Hvac.AUTO, ClimateFunction.AUTO.area, 1, 0);
        store.putProperty(Hvac.FAN_SPEED, Hvac.ZONE_ROW_1_ALL, Hvac.FAN_SPEED_AUTO, 0);
        assertTrue(ClimateCommands.fanState(store.snapshot(0)).auto);
        store.setPending(Hvac.AUTO, ClimateFunction.AUTO.area, 0, 0);
        ClimateCommands.FanState fan = ClimateCommands.fanState(store.snapshot(0));
        assertFalse("the AUTO tap shows manual mode at once", fan.auto);
        assertFalse("the manual speed is not known yet", fan.known);
    }

    @Test public void longPressSwitchesOffActiveAndUnknownLevels() {
        for (int level : new int[]{Hvac.SEAT_HEAT_LEVELS[1], Hvac.SEAT_HEAT_LEVELS[2],
                Hvac.SEAT_HEAT_LEVELS[3], 2, 0x1005020F}) {
            ClimateStore store = store(0);
            store.putProperty(Hvac.SEAT_HEATING, Hvac.ZONE_DRIVER, level, 0);
            List<ClimateCommands.Command> commands = ClimateCommands.switchOff(
                    ClimateFunction.DRIVER_HEAT, store.snapshot(0), CarModel.ATLAS);
            assertEquals(1, commands.size());
            assertEquals(Hvac.SEAT_HEATING, commands.get(0).id);
            assertEquals(Hvac.ZONE_DRIVER, commands.get(0).area);
            assertEquals(0d, commands.get(0).value, 0d);
        }
        ClimateStore unknown = store(0);
        List<ClimateCommands.Command> offFromUnknown = ClimateCommands.switchOff(
                ClimateFunction.DRIVER_HEAT, unknown.snapshot(0), CarModel.ATLAS);
        assertEquals(1, offFromUnknown.size());
        assertEquals(0d, offFromUnknown.get(0).value, 0d);

        ClimateStore off = store(0);
        off.putProperty(Hvac.SEAT_HEATING, Hvac.ZONE_DRIVER, 0, 0);
        assertTrue(ClimateCommands.switchOff(ClimateFunction.DRIVER_HEAT, off.snapshot(0),
                CarModel.ATLAS).isEmpty());

        ClimateStore windshield = store(0);
        windshield.putProperty(Hvac.WINDSHIELD_HEAT_PREFACE, Gib.AREA_GLOBAL, 1, 0);
        assertEquals(Hvac.WINDSHIELD_HEAT_PREFACE, ClimateCommands.switchOff(
                ClimateFunction.WINDSHIELD_HEAT, windshield.snapshot(0), CarModel.PREFACE)
                .get(0).id);
        assertEquals(Hvac.WINDSHIELD_HEAT_ATLAS, ClimateCommands.switchOff(
                ClimateFunction.WINDSHIELD_HEAT, unknown.snapshot(0), CarModel.ATLAS)
                .get(0).id);
    }

    @Test public void longPressSwitchesOffActiveAndUnknownToggles() {
        ClimateStore store = store(0);
        store.putProperty(Hvac.AC, Gib.AREA_GLOBAL, 1, 0);
        assertEquals(0d, ClimateCommands.switchOff(ClimateFunction.AC, store.snapshot(0),
                CarModel.ATLAS).get(0).value, 0d);
        assertEquals(0d, ClimateCommands.switchOff(ClimateFunction.AC, store(0).snapshot(0),
                CarModel.ATLAS).get(0).value, 0d);
        store.putProperty(Hvac.AC, Gib.AREA_GLOBAL, 0, 1);
        assertTrue(ClimateCommands.switchOff(ClimateFunction.AC, store.snapshot(1),
                CarModel.ATLAS).isEmpty());

        ClimateStore circulation = store(0);
        circulation.putProperty(Hvac.CIRCULATION, Gib.AREA_GLOBAL, Hvac.CIRCULATION_INNER, 0);
        assertEquals(Hvac.CIRCULATION_OUTSIDE, (int) ClimateCommands.switchOff(
                ClimateFunction.RECIRCULATION, circulation.snapshot(0), CarModel.ATLAS)
                .get(0).value);
        circulation.putProperty(Hvac.CIRCULATION, Gib.AREA_GLOBAL, Hvac.CIRCULATION_OUTSIDE, 1);
        assertTrue(ClimateCommands.switchOff(ClimateFunction.RECIRCULATION,
                circulation.snapshot(1), CarModel.ATLAS).isEmpty());

        ClimateStore auto = store(0);
        auto.putProperty(Hvac.AUTO, Hvac.ZONE_DRIVER, 1, 0);
        assertEquals(0d, ClimateCommands.switchOff(ClimateFunction.AUTO, auto.snapshot(0),
                CarModel.ATLAS).get(0).value, 0d);
        auto.putProperty(Hvac.AUTO, Hvac.ZONE_DRIVER, 0, 1);
        assertTrue(ClimateCommands.switchOff(ClimateFunction.AUTO, auto.snapshot(1),
                CarModel.ATLAS).isEmpty());

        ClimateStore power = store(0);
        power.putProperty(Hvac.POWER, Gib.AREA_GLOBAL, 1, 0);
        assertEquals(0d, ClimateCommands.switchOff(ClimateFunction.POWER, power.snapshot(0),
                CarModel.ATLAS).get(0).value, 0d);
        power.putProperty(Hvac.POWER, Gib.AREA_GLOBAL, 0, 1);
        assertTrue(ClimateCommands.switchOff(ClimateFunction.POWER, power.snapshot(1),
                CarModel.ATLAS).isEmpty());
    }

    @Test public void longPressSwitchesOffAvailableActiveBodyFunctionsOnly() {
        assertTrue(ClimateCommands.switchOff(ClimateFunction.INTERIOR_LIGHT,
                store(0).snapshot(0), CarModel.ATLAS).isEmpty());
        ClimateStore light = store(0);
        light.putProperty(Hvac.READING_LIGHT, Hvac.ZONE_DRIVER, 1, 0);
        List<ClimateCommands.Command> lightOff = ClimateCommands.switchOff(
                ClimateFunction.INTERIOR_LIGHT, light.snapshot(0), CarModel.ATLAS);
        assertEquals(Hvac.READING_LIGHT_ZONES.length, lightOff.size());
        for (int index = 0; index < lightOff.size(); index++) {
            assertEquals(Hvac.READING_LIGHT, lightOff.get(index).id);
            assertEquals(Hvac.READING_LIGHT_ZONES[index], lightOff.get(index).area);
            assertEquals(0d, lightOff.get(index).value, 0d);
        }
        light.putProperty(Hvac.READING_LIGHT, Hvac.ZONE_DRIVER, 0, 1);
        light.putProperty(Hvac.READING_LIGHT, Hvac.ZONE_PASSENGER, 0, 1);
        assertTrue(ClimateCommands.switchOff(ClimateFunction.INTERIOR_LIGHT, light.snapshot(1),
                CarModel.ATLAS).isEmpty());

        ClimateStore headlights = store(0);
        assertTrue(ClimateCommands.switchOff(ClimateFunction.HEADLIGHTS, headlights.snapshot(0),
                CarModel.PREFACE).isEmpty());
        headlights.putProperty(Hvac.EXTERIOR_LIGHT, Gib.AREA_GLOBAL,
                Hvac.EXTERIOR_LIGHT_LEVELS[2], 0);
        assertEquals(0d, ClimateCommands.switchOff(ClimateFunction.HEADLIGHTS,
                headlights.snapshot(0), CarModel.PREFACE).get(0).value, 0d);
        assertTrue(ClimateCommands.switchOff(ClimateFunction.HEADLIGHTS, headlights.snapshot(0),
                CarModel.ATLAS).isEmpty());
        headlights.putProperty(Hvac.EXTERIOR_LIGHT, Gib.AREA_GLOBAL, 0, 1);
        assertTrue(ClimateCommands.switchOff(ClimateFunction.HEADLIGHTS, headlights.snapshot(1),
                CarModel.PREFACE).isEmpty());

        ClimateStore body = store(0);
        assertTrue(ClimateCommands.switchOff(ClimateFunction.TRUNK, body.snapshot(0),
                CarModel.ATLAS).isEmpty());
        assertTrue(ClimateCommands.switchOff(ClimateFunction.MIRRORS, body.snapshot(0),
                CarModel.ATLAS).isEmpty());
        assertTrue(ClimateCommands.switchOff(ClimateFunction.WIPERS, body.snapshot(0),
                CarModel.ATLAS).isEmpty());
        assertTrue(ClimateCommands.switchOff(ClimateFunction.TRACTION, body.snapshot(0),
                CarModel.ATLAS).isEmpty());
        body.putProperty(Hvac.DOOR, Hvac.ZONE_TRUNK, 1, 0);
        body.putProperty(Hvac.FOLD_REAR_MIRROR, Gib.AREA_GLOBAL, 1, 0);
        body.putProperty(Hvac.WINDSCREEN_SERVICE_POSITION, Hvac.ZONE_DRIVER, 1, 0);
        body.putProperty(Hvac.ESC_SPORT_MODE, Gib.AREA_GLOBAL, 1, 0);
        ClimateState active = body.snapshot(0);
        assertEquals(0d, ClimateCommands.switchOff(ClimateFunction.TRUNK, active,
                CarModel.ATLAS).get(0).value, 0d);
        assertEquals(0d, ClimateCommands.switchOff(ClimateFunction.MIRRORS, active,
                CarModel.ATLAS).get(0).value, 0d);
        assertEquals(0d, ClimateCommands.switchOff(ClimateFunction.WIPERS, active,
                CarModel.ATLAS).get(0).value, 0d);
        assertEquals(0d, ClimateCommands.switchOff(ClimateFunction.TRACTION, active,
                CarModel.ATLAS).get(0).value, 0d);
    }

    @Test public void longPressClosesSunroofAndRespectsOpenSunroofForSunshade() {
        ClimateStore airing = store(0);
        airing.putProperty(Hvac.SUNROOF_TILT, Hvac.ZONE_SUNROOF, 1, 0);
        airing.putProperty(Hvac.WINDOW_POS, Hvac.ZONE_SUNROOF, 0, 0);
        assertTilt(ClimateCommands.switchOff(ClimateFunction.SUNROOF, airing.snapshot(0),
                CarModel.ATLAS), 0);

        ClimateStore slid = store(0);
        slid.putProperty(Hvac.SUNROOF_TILT, Hvac.ZONE_SUNROOF, 0, 0);
        slid.putProperty(Hvac.WINDOW_POS, Hvac.ZONE_SUNROOF, 20, 0);
        List<ClimateCommands.Command> slidOff = ClimateCommands.switchOff(
                ClimateFunction.SUNROOF, slid.snapshot(0), CarModel.ATLAS);
        assertEquals(1, slidOff.size());
        assertEquals(Hvac.WINDOW_POS, slidOff.get(0).id);
        assertEquals(0d, slidOff.get(0).value, 0d);

        ClimateStore both = store(0);
        both.putProperty(Hvac.SUNROOF_TILT, Hvac.ZONE_SUNROOF, 1, 0);
        both.putProperty(Hvac.WINDOW_POS, Hvac.ZONE_SUNROOF, 100, 0);
        List<ClimateCommands.Command> bothOff = ClimateCommands.switchOff(
                ClimateFunction.SUNROOF, both.snapshot(0), CarModel.ATLAS);
        assertEquals(3, bothOff.size());
        assertTilt(bothOff.subList(0, 2), 0);
        assertEquals(0d, bothOff.get(2).value, 0d);

        ClimateStore closedRoof = store(0);
        closedRoof.putProperty(Hvac.SUNROOF_TILT, Hvac.ZONE_SUNROOF, 0, 0);
        closedRoof.putProperty(Hvac.WINDOW_POS, Hvac.ZONE_SUNROOF, 0, 0);
        assertTrue(ClimateCommands.switchOff(ClimateFunction.SUNROOF, closedRoof.snapshot(0),
                CarModel.ATLAS).isEmpty());

        ClimateStore shade = store(0);
        shade.putProperty(Hvac.WINDOW_POS, Hvac.ZONE_SUNROOF, 0, 0);
        shade.putProperty(Hvac.SUNROOF_TILT, Hvac.ZONE_SUNROOF, 0, 0);
        shade.putProperty(Hvac.WINDOW_POS, Hvac.ZONE_SUNSHADE, 50, 0);
        List<ClimateCommands.Command> shadeOff = ClimateCommands.switchOff(
                ClimateFunction.SUNSHADE, shade.snapshot(0), CarModel.ATLAS);
        assertEquals(1, shadeOff.size());
        assertEquals(Hvac.ZONE_SUNSHADE, shadeOff.get(0).area);
        assertEquals(0d, shadeOff.get(0).value, 0d);

        shade.putProperty(Hvac.WINDOW_POS, Hvac.ZONE_SUNSHADE, 0, 1);
        assertTrue(ClimateCommands.switchOff(ClimateFunction.SUNSHADE, shade.snapshot(1),
                CarModel.ATLAS).isEmpty());

        shade.putProperty(Hvac.WINDOW_POS, Hvac.ZONE_SUNSHADE, 50, 2);
        shade.putProperty(Hvac.SUNROOF_TILT, Hvac.ZONE_SUNROOF, 1, 2);
        assertTrue(ClimateCommands.switchOff(ClimateFunction.SUNSHADE, shade.snapshot(2),
                CarModel.ATLAS).isEmpty());

        shade.putProperty(Hvac.SUNROOF_TILT, Hvac.ZONE_SUNROOF, 0, 3);
        shade.putProperty(Hvac.WINDOW_POS, Hvac.ZONE_SUNROOF, 20, 3);
        assertTrue(ClimateCommands.switchOff(ClimateFunction.SUNSHADE, shade.snapshot(3),
                CarModel.ATLAS).isEmpty());
    }

    @Test public void longPressTurnsOffCombinedBlowDirectionWithoutDroppingTheLastOne() {
        ClimateStore store = store(0);
        assertTrue(ClimateCommands.switchOff(ClimateFunction.BLOW_FACE, store.snapshot(0),
                CarModel.ATLAS).isEmpty());

        store.putProperty(Hvac.AUTO, Hvac.ZONE_DRIVER, 0, 0);
        store.putProperty(Hvac.BLOWING_MODE, Hvac.ZONE_DRIVER, Hvac.BLOWING_FACE_AND_LEG, 0);
        assertEquals(Hvac.BLOWING_LEG, (int) ClimateCommands.switchOff(
                ClimateFunction.BLOW_FACE, store.snapshot(0), CarModel.ATLAS).get(0).value);
        assertTrue(ClimateCommands.switchOff(ClimateFunction.BLOW_WINDOW, store.snapshot(0),
                CarModel.ATLAS).isEmpty());

        store.putProperty(Hvac.BLOWING_MODE, Hvac.ZONE_DRIVER, Hvac.BLOWING_FACE, 1);
        assertTrue(ClimateCommands.switchOff(ClimateFunction.BLOW_FACE, store.snapshot(1),
                CarModel.ATLAS).isEmpty());

        store.putProperty(Hvac.BLOWING_MODE, Hvac.ZONE_DRIVER, Hvac.BLOWING_FACE_AND_LEG, 2);
        store.putProperty(Hvac.AUTO, Hvac.ZONE_DRIVER, 1, 2);
        assertTrue(ClimateCommands.switchOff(ClimateFunction.BLOW_FACE, store.snapshot(2),
                CarModel.ATLAS).isEmpty());

        store.putProperty(Hvac.AUTO, Hvac.ZONE_DRIVER, 0, 3);
        store.putProperty(Hvac.POWER, Gib.AREA_GLOBAL, 0, 3);
        assertTrue(ClimateCommands.switchOff(ClimateFunction.BLOW_FACE, store.snapshot(3),
                CarModel.ATLAS).isEmpty());
    }

    @Test public void nonOffFunctionsCannotBeSwitchedOffByLongPress() {
        for (ClimateFunction fn : new ClimateFunction[]{
                ClimateFunction.FAN_SOFT, ClimateFunction.ME_HOT,
                ClimateFunction.SEAT_MEMORY, ClimateFunction.ALL_OFF}) {
            assertFalse(fn.name(), fn.canLongPressOff());
            assertTrue(fn.name(), ClimateCommands.switchOff(fn, store(0).snapshot(0),
                    CarModel.ATLAS).isEmpty());
        }
    }

    @Test public void customSingleLevelCyclesBetweenSelectedLevelAndOff() {
        int[] onlyTwo = {2};
        ClimateStore store = store(0);
        assertEquals(Hvac.SEAT_HEAT_LEVELS[2], (int) ClimateCommands.press(
                ClimateFunction.DRIVER_HEAT, store.snapshot(0), CarModel.ATLAS, false,
                onlyTwo).get(0).value);
        assertEquals(Hvac.SEAT_HEAT_LEVELS[2], (int) ClimateCommands.press(
                ClimateFunction.DRIVER_HEAT, store.snapshot(0), CarModel.ATLAS, true,
                onlyTwo).get(0).value);

        store.putProperty(Hvac.SEAT_HEATING, Hvac.ZONE_DRIVER, Hvac.SEAT_HEAT_LEVELS[2], 0);
        assertEquals(0, (int) ClimateCommands.press(ClimateFunction.DRIVER_HEAT,
                store.snapshot(0), CarModel.ATLAS, false, onlyTwo).get(0).value);
        assertEquals(0, (int) ClimateCommands.press(ClimateFunction.DRIVER_HEAT,
                store.snapshot(0), CarModel.ATLAS, true, onlyTwo).get(0).value);

        store.putProperty(Hvac.SEAT_HEATING, Hvac.ZONE_DRIVER, Hvac.SEAT_HEAT_LEVELS[1], 0);
        assertEquals(Hvac.SEAT_HEAT_LEVELS[2], (int) ClimateCommands.press(
                ClimateFunction.DRIVER_HEAT, store.snapshot(0), CarModel.ATLAS, false,
                onlyTwo).get(0).value);
        assertEquals(0, (int) ClimateCommands.press(ClimateFunction.DRIVER_HEAT,
                store.snapshot(0), CarModel.ATLAS, true, onlyTwo).get(0).value);

        store.putProperty(Hvac.SEAT_HEATING, Hvac.ZONE_DRIVER, Hvac.SEAT_HEAT_LEVELS[3], 0);
        assertEquals(0, (int) ClimateCommands.press(ClimateFunction.DRIVER_HEAT,
                store.snapshot(0), CarModel.ATLAS, false, onlyTwo).get(0).value);
        assertEquals(Hvac.SEAT_HEAT_LEVELS[2], (int) ClimateCommands.press(
                ClimateFunction.DRIVER_HEAT, store.snapshot(0), CarModel.ATLAS, true,
                onlyTwo).get(0).value);
    }

    @Test public void customLevelSubsetCyclesForwardAndFromMax() {
        int[] twoThree = {2, 3};
        ClimateStore store = store(0);
        store.putProperty(Hvac.SEAT_HEATING, Hvac.ZONE_DRIVER, 0, 0);
        assertEquals(Hvac.SEAT_HEAT_LEVELS[2], (int) ClimateCommands.press(
                ClimateFunction.DRIVER_HEAT, store.snapshot(0), CarModel.ATLAS, false,
                twoThree).get(0).value);
        store.putProperty(Hvac.SEAT_HEATING, Hvac.ZONE_DRIVER, Hvac.SEAT_HEAT_LEVELS[2], 0);
        assertEquals(Hvac.SEAT_HEAT_LEVELS[3], (int) ClimateCommands.press(
                ClimateFunction.DRIVER_HEAT, store.snapshot(0), CarModel.ATLAS, false,
                twoThree).get(0).value);
        store.putProperty(Hvac.SEAT_HEATING, Hvac.ZONE_DRIVER, Hvac.SEAT_HEAT_LEVELS[3], 0);
        assertEquals(0, (int) ClimateCommands.press(ClimateFunction.DRIVER_HEAT,
                store.snapshot(0), CarModel.ATLAS, false, twoThree).get(0).value);

        store.putProperty(Hvac.SEAT_HEATING, Hvac.ZONE_DRIVER, 0, 0);
        assertEquals(Hvac.SEAT_HEAT_LEVELS[3], (int) ClimateCommands.press(
                ClimateFunction.DRIVER_HEAT, store.snapshot(0), CarModel.ATLAS, true,
                twoThree).get(0).value);
        store.putProperty(Hvac.SEAT_HEATING, Hvac.ZONE_DRIVER, Hvac.SEAT_HEAT_LEVELS[3], 0);
        assertEquals(Hvac.SEAT_HEAT_LEVELS[2], (int) ClimateCommands.press(
                ClimateFunction.DRIVER_HEAT, store.snapshot(0), CarModel.ATLAS, true,
                twoThree).get(0).value);
        store.putProperty(Hvac.SEAT_HEATING, Hvac.ZONE_DRIVER, Hvac.SEAT_HEAT_LEVELS[2], 0);
        assertEquals(0, (int) ClimateCommands.press(ClimateFunction.DRIVER_HEAT,
                store.snapshot(0), CarModel.ATLAS, true, twoThree).get(0).value);

        int[] oneThree = {1, 3};
        store.putProperty(Hvac.SEAT_HEATING, Hvac.ZONE_DRIVER, Hvac.SEAT_HEAT_LEVELS[1], 0);
        assertEquals(Hvac.SEAT_HEAT_LEVELS[3], (int) ClimateCommands.press(
                ClimateFunction.DRIVER_HEAT, store.snapshot(0), CarModel.ATLAS, false,
                oneThree).get(0).value);
        assertEquals(0, (int) ClimateCommands.press(ClimateFunction.DRIVER_HEAT,
                store.snapshot(0), CarModel.ATLAS, true, oneThree).get(0).value);
        store.putProperty(Hvac.SEAT_HEATING, Hvac.ZONE_DRIVER, Hvac.SEAT_HEAT_LEVELS[2], 0);
        assertEquals(Hvac.SEAT_HEAT_LEVELS[3], (int) ClimateCommands.press(
                ClimateFunction.DRIVER_HEAT, store.snapshot(0), CarModel.ATLAS, false,
                oneThree).get(0).value);
        assertEquals(Hvac.SEAT_HEAT_LEVELS[1], (int) ClimateCommands.press(
                ClimateFunction.DRIVER_HEAT, store.snapshot(0), CarModel.ATLAS, true,
                oneThree).get(0).value);
    }

    @Test public void bodyMultiLevelFunctionStepsUpwardsEvenFromMax() {
        ClimateStore store = store(0);
        store.putProperty(Hvac.EXTERIOR_LIGHT, Gib.AREA_GLOBAL, 0, 0);
        int[] subset = {2, 3};
        assertEquals(Hvac.EXTERIOR_LIGHT_LEVELS[2], (int) ClimateCommands.press(
                ClimateFunction.HEADLIGHTS, store.snapshot(0), CarModel.PREFACE, true,
                subset).get(0).value);
        store.putProperty(Hvac.EXTERIOR_LIGHT, Gib.AREA_GLOBAL, Hvac.EXTERIOR_LIGHT_LEVELS[2], 0);
        assertEquals(Hvac.EXTERIOR_LIGHT_LEVELS[3], (int) ClimateCommands.press(
                ClimateFunction.HEADLIGHTS, store.snapshot(0), CarModel.PREFACE, true,
                subset).get(0).value);
        store.putProperty(Hvac.EXTERIOR_LIGHT, Gib.AREA_GLOBAL, Hvac.EXTERIOR_LIGHT_LEVELS[3], 0);
        assertEquals(0, (int) ClimateCommands.press(ClimateFunction.HEADLIGHTS,
                store.snapshot(0), CarModel.PREFACE, true, subset).get(0).value);
    }

    @Test public void sunroofAndSunshadeRespectCustomLevelSubsets() {
        ClimateStore roofStore = store(0);
        roofStore.putProperty(Hvac.WINDOW_POS, Hvac.ZONE_SUNROOF, 0, 0);
        roofStore.putProperty(Hvac.WINDOW_POS, Hvac.ZONE_SUNSHADE, 100, 0);
        List<ClimateCommands.Command> openAiring = ClimateCommands.press(ClimateFunction.SUNROOF,
                roofStore.snapshot(0), CarModel.ATLAS, false, new int[]{1});
        assertTilt(openAiring, 1);
        roofStore.putProperty(Hvac.SUNROOF_TILT, Hvac.ZONE_SUNROOF, 1, 0);
        List<ClimateCommands.Command> closeAiring = ClimateCommands.press(ClimateFunction.SUNROOF,
                roofStore.snapshot(0), CarModel.ATLAS, false, new int[]{1});
        assertTilt(closeAiring.subList(0, 2), 0);

        ClimateStore slideOnly = store(0);
        slideOnly.putProperty(Hvac.WINDOW_POS, Hvac.ZONE_SUNROOF, 0, 0);
        slideOnly.putProperty(Hvac.WINDOW_POS, Hvac.ZONE_SUNSHADE, 0, 0);
        List<ClimateCommands.Command> slide = ClimateCommands.press(ClimateFunction.SUNROOF,
                slideOnly.snapshot(0), CarModel.ATLAS, false, new int[]{2, 3});
        assertEquals(2, slide.size());
        assertEquals(Hvac.ZONE_SUNSHADE, slide.get(0).area);
        assertEquals(20d, slide.get(0).value, 0d);
        assertEquals(20d, slide.get(1).value, 0d);
        assertEquals(ClimateCommands.SUNSHADE_LEAD_MS, slide.get(1).delayMs);

        // Sunshade with only [3] toggles 0 <-> 100 when closed, and never closes under open roof.
        ClimateStore shadeClosedRoof = store(0);
        shadeClosedRoof.putProperty(Hvac.WINDOW_POS, Hvac.ZONE_SUNROOF, 0, 0);
        shadeClosedRoof.putProperty(Hvac.WINDOW_POS, Hvac.ZONE_SUNSHADE, 0, 0);
        assertEquals(100d, ClimateCommands.press(ClimateFunction.SUNSHADE,
                shadeClosedRoof.snapshot(0), CarModel.ATLAS, false, new int[]{3}).get(0).value, 0d);
        shadeClosedRoof.putProperty(Hvac.WINDOW_POS, Hvac.ZONE_SUNSHADE, 100, 0);
        assertEquals(0d, ClimateCommands.press(ClimateFunction.SUNSHADE,
                shadeClosedRoof.snapshot(0), CarModel.ATLAS, false, new int[]{3}).get(0).value, 0d);

        ClimateStore shadeOpenRoof = store(0);
        shadeOpenRoof.putProperty(Hvac.WINDOW_POS, Hvac.ZONE_SUNROOF, 20, 0);
        shadeOpenRoof.putProperty(Hvac.WINDOW_POS, Hvac.ZONE_SUNSHADE, 20, 0);
        assertEquals(100d, ClimateCommands.press(ClimateFunction.SUNSHADE,
                shadeOpenRoof.snapshot(0), CarModel.ATLAS, false, new int[]{3}).get(0).value, 0d);
        shadeOpenRoof.putProperty(Hvac.WINDOW_POS, Hvac.ZONE_SUNSHADE, 100, 0);
        assertTrue(ClimateCommands.press(ClimateFunction.SUNSHADE,
                shadeOpenRoof.snapshot(0), CarModel.ATLAS, false, new int[]{3}).isEmpty());

        shadeOpenRoof.putProperty(Hvac.WINDOW_POS, Hvac.ZONE_SUNSHADE, 50, 0);
        assertEquals(100d, ClimateCommands.press(ClimateFunction.SUNSHADE,
                shadeOpenRoof.snapshot(0), CarModel.ATLAS, false, new int[]{2, 3}).get(0).value,
                0d);
        shadeOpenRoof.putProperty(Hvac.WINDOW_POS, Hvac.ZONE_SUNSHADE, 100, 0);
        assertEquals(50d, ClimateCommands.press(ClimateFunction.SUNSHADE,
                shadeOpenRoof.snapshot(0), CarModel.ATLAS, false, new int[]{2, 3}).get(0).value,
                0d);
    }

    @Test public void parsesAndFormatsCustomLevelLists() {
        assertEquals("2,3", ClimateCommands.formatLevels(new int[]{2, 3}));
        assertEquals("", ClimateCommands.formatLevels(null));
        assertTrue(Arrays.equals(new int[]{2},
                ClimateCommands.parseLevels(ClimateFunction.DRIVER_HEAT, "2")));
        assertTrue(Arrays.equals(new int[]{1, 3},
                ClimateCommands.parseLevels(ClimateFunction.DRIVER_HEAT, "3, 1, 9, 1, bad")));
        assertNull(ClimateCommands.parseLevels(ClimateFunction.DRIVER_HEAT, ""));
        assertNull(ClimateCommands.parseLevels(ClimateFunction.DRIVER_HEAT, "0,4,bad"));
        assertNull(ClimateCommands.parseLevels(ClimateFunction.AC, "1"));
    }
}
