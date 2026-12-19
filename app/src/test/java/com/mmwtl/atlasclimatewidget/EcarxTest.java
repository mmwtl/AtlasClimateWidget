package com.mmwtl.atlasclimatewidget;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.os.Handler;
import android.os.Looper;

import com.ecarx.xui.adaptapi.FunctionStatus;
import com.ecarx.xui.adaptapi.car.Car;
import com.ecarx.xui.adaptapi.car.CarImpl;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowLooper;
import org.robolectric.shadows.ShadowSystemClock;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30)
public final class EcarxTest {
    private static final int SEAT = Hvac.SEAT_HEATING;
    private static final int TEMP = Hvac.TEMP;

    private final List<String> answers = new ArrayList<>();
    private final CarLink.Sink sink = new CarLink.Sink() {
        @Override
        public void onProperty(int id, int area, double value) {
            answers.add(id + "@" + area + "=" + value);
        }

        @Override
        public void onSensor(int id, float value) {
            answers.add("s" + id + "=" + value);
        }
    };
    private Car car;

    @Before
    public void setUp() {
        Ecarx.supportWarmupMs = 0L;
        Car.createError = null;
        Car.creations = 0;
        CarImpl.createError = null;
        CarImpl.creations = 0;
        car = new Car();
        Car.instance = car;
    }

    @After
    public void tearDown() {
        Ecarx.supportWarmupMs = 3_000L;
        Car.instance = null;
        Car.createError = null;
        Car.creations = 0;
        CarImpl.createError = null;
        CarImpl.creations = 0;
    }

    private Ecarx connect() {
        Ecarx link = Ecarx.connect(RuntimeEnvironment.getApplication(),
                new Handler(Looper.getMainLooper()), sink);
        assertNotNull(link);
        return link;
    }


    @Test
    public void autoHoldRequiresActiveStatusEvenIfLastReadSucceeded() {
        int id = Hvac.AUTO_HOLD;
        Ecarx link = connect();
        car.support.put(id, FunctionStatus.active);
        car.values.put(id + "@g", 0);
        link.requestProperty(id, Gib.AREA_GLOBAL, false);
        assertEquals(List.of(id + "@" + Gib.AREA_GLOBAL + "=0.0"), answers);
        link.setInt(id, Gib.AREA_GLOBAL, 1);
        for (FunctionStatus status : List.of(FunctionStatus.notactive,
                FunctionStatus.notavailable, FunctionStatus.error)) {
            car.support.put(id, status);
            link.setInt(id, Gib.AREA_GLOBAL, 0);
            answers.clear();
            link.requestProperty(id, Gib.AREA_GLOBAL, false);
            assertEquals(List.of(id + "@" + Gib.AREA_GLOBAL + "=-1.0"), answers);
        }
        assertEquals(List.of(id + "@g=1"), car.sets);
    }

    private void noLegacyWindshield() {
        car.support.put(Hvac.WINDSHIELD_HEAT_ATLAS, FunctionStatus.notavailable);
        car.support.put(Hvac.WINDSHIELD_HEAT_PREFACE, FunctionStatus.notavailable);
        car.support.put(Hvac.WINDSHIELD_HEAT_CITYRAY, FunctionStatus.notavailable);
    }

    @Test
    public void windshield2026MapsReadsWritesAndCallbacksToTheLogicalId() {
        noLegacyWindshield();
        int logical = Hvac.WINDSHIELD_HEAT_ATLAS;
        int actual = Hvac.WINDSHIELD_HEAT_2026;
        car.support.put(actual, FunctionStatus.notactive);
        car.values.put(actual + "@g", 0);
        Ecarx link = connect();
        link.requestProperty(logical, Gib.AREA_GLOBAL, false);
        link.listenProperty(logical, Gib.AREA_GLOBAL, false);
        link.setInt(logical, Gib.AREA_GLOBAL, 1);
        assertEquals(List.of(actual + "@g=1"), car.sets);
        assertTrue(car.watchers.containsKey(actual));
        assertFalse(car.watchers.containsKey(logical));
        car.values.put(actual + "@g", 1);
        car.watchers.get(actual).onFunctionValueChanged(actual, 0, 1);
        ShadowLooper.idleMainLooper();
        assertEquals(List.of(logical + "@" + Gib.AREA_GLOBAL + "=0.0",
                logical + "@" + Gib.AREA_GLOBAL + "=1.0"), answers);
        link.close();
        assertTrue(car.watchers.isEmpty());
    }

    @Test
    public void windshield2026IgnoresOtherModelsLegacyIds() {
        car.support.put(Hvac.WINDSHIELD_HEAT_ATLAS, FunctionStatus.notavailable);
        car.support.put(Hvac.WINDSHIELD_HEAT_CITYRAY, FunctionStatus.active);
        car.support.put(Hvac.WINDSHIELD_HEAT_PREFACE, FunctionStatus.error);
        car.support.put(Hvac.WINDSHIELD_HEAT_2026, FunctionStatus.active);
        Ecarx link = connect();
        link.setInt(Hvac.WINDSHIELD_HEAT_ATLAS, Gib.AREA_GLOBAL, 1);
        assertEquals(List.of(Hvac.WINDSHIELD_HEAT_2026 + "@g=1"), car.sets);
    }

    @Test
    public void rearDefrostAlsoTogglesMirrorDefrostWhenSupported() {
        car.support.put(Hvac.MIRROR_DEFROST, FunctionStatus.active);
        Ecarx link = connect();
        link.setInt(Hvac.DEFROST_REAR, Gib.AREA_GLOBAL, 1);
        link.setInt(Hvac.DEFROST_REAR, Gib.AREA_GLOBAL, 0);
        assertEquals(List.of(
                Hvac.DEFROST_REAR + "@g=1",
                Hvac.MIRROR_DEFROST + "@g=1",
                Hvac.DEFROST_REAR + "@g=0",
                Hvac.MIRROR_DEFROST + "@g=0"
        ), car.sets);
    }

    @Test
    public void rearDefrostSkipsMirrorDefrostWhenUnsupportedOrUnknown() {
        car.support.put(Hvac.MIRROR_DEFROST, FunctionStatus.error);
        Ecarx link = connect();
        link.setInt(Hvac.DEFROST_REAR, Gib.AREA_GLOBAL, 1);
        car.support.put(Hvac.MIRROR_DEFROST, FunctionStatus.notavailable);
        link.setInt(Hvac.DEFROST_REAR, Gib.AREA_GLOBAL, 0);
        // Cached false stays false until reconnect.
        car.support.put(Hvac.MIRROR_DEFROST, FunctionStatus.active);
        link.setInt(Hvac.DEFROST_REAR, Gib.AREA_GLOBAL, 1);
        assertEquals(List.of(
                Hvac.DEFROST_REAR + "@g=1",
                Hvac.DEFROST_REAR + "@g=0",
                Hvac.DEFROST_REAR + "@g=1"
        ), car.sets);
        assertEquals(0, car.zonelessCalls);
    }

    @Test
    public void earlyLegacyAbsenceDoesNotSelectOrdinaryDefrost() {
        Ecarx.supportWarmupMs = 3_000L;
        int legacy = Hvac.WINDSHIELD_HEAT_ATLAS;
        car.support.put(legacy, FunctionStatus.notavailable);
        car.support.put(Hvac.WINDSHIELD_HEAT_2026, FunctionStatus.active);
        car.values.put(legacy + "@g", 1);
        Ecarx link = connect();
        link.requestProperty(legacy, Gib.AREA_GLOBAL, false);
        link.listenProperty(legacy, Gib.AREA_GLOBAL, false);
        link.setInt(legacy, Gib.AREA_GLOBAL, 1);
        car.support.put(legacy, FunctionStatus.active);
        ShadowSystemClock.advanceBy(Duration.ofMillis(3_000L));
        ShadowLooper.idleMainLooper();
        link.setInt(legacy, Gib.AREA_GLOBAL, 0);
        assertEquals(List.of(legacy + "@g=1", legacy + "@g=0"), car.sets);
        assertFalse(car.watchers.containsKey(Hvac.WINDSHIELD_HEAT_2026));
    }

    @Test
    public void onlyLatestMirrorCommandSurvivesWarmup() {
        Ecarx.supportWarmupMs = 3_000L;
        car.support.put(Hvac.MIRROR_DEFROST, FunctionStatus.notavailable);
        Ecarx link = connect();
        link.setInt(Hvac.DEFROST_REAR, Gib.AREA_GLOBAL, 1);
        link.setInt(Hvac.DEFROST_REAR, Gib.AREA_GLOBAL, 0);
        car.support.put(Hvac.MIRROR_DEFROST, FunctionStatus.active);
        ShadowSystemClock.advanceBy(Duration.ofMillis(3_000L));
        ShadowLooper.idleMainLooper();
        assertEquals(List.of(Hvac.DEFROST_REAR + "@g=1", Hvac.DEFROST_REAR + "@g=0",
                Hvac.MIRROR_DEFROST + "@g=0"), car.sets);
    }

    @Test
    public void reconnectDiscardsPendingMirrorCommand() {
        Ecarx.supportWarmupMs = 3_000L;
        car.support.put(Hvac.MIRROR_DEFROST, FunctionStatus.notavailable);
        Ecarx link = connect();
        link.setInt(Hvac.DEFROST_REAR, Gib.AREA_GLOBAL, 1);
        car.down = true;
        link.requestProperty(Hvac.DEFROST_REAR, Gib.AREA_GLOBAL, false);
        car.down = false;
        car.support.put(Hvac.MIRROR_DEFROST, FunctionStatus.active);
        link.requestProperty(Hvac.DEFROST_REAR, Gib.AREA_GLOBAL, false);
        ShadowSystemClock.advanceBy(Duration.ofMillis(3_000L));
        ShadowLooper.idleMainLooper();
        assertEquals(List.of(Hvac.DEFROST_REAR + "@g=1"), car.sets);
    }

    @Test
    public void negativeSupportDuringWarmupIsRetriedForWindshieldAndMirrors() {
        Ecarx.supportWarmupMs = 3_000L;
        int logical = Hvac.WINDSHIELD_HEAT_ATLAS;
        int actual = Hvac.WINDSHIELD_HEAT_2026;
        car.support.put(logical, FunctionStatus.notavailable);
        car.support.put(actual, FunctionStatus.notavailable);
        car.support.put(Hvac.MIRROR_DEFROST, FunctionStatus.notavailable);
        car.values.put(logical + "@g", 0);
        car.values.put(actual + "@g", 1);
        Ecarx link = connect();
        link.requestProperty(logical, Gib.AREA_GLOBAL, false);
        link.listenProperty(logical, Gib.AREA_GLOBAL, false);
        link.setInt(Hvac.DEFROST_REAR, Gib.AREA_GLOBAL, 1);
        assertEquals(List.of(Hvac.DEFROST_REAR + "@g=1"), car.sets);

        // Car service finishes warming up and reports 2026 features as supported.
        car.support.put(actual, FunctionStatus.active);
        car.support.put(Hvac.MIRROR_DEFROST, FunctionStatus.active);
        ShadowSystemClock.advanceBy(Duration.ofMillis(3_000L));
        ShadowLooper.idleMainLooper();

        assertTrue(car.watchers.containsKey(actual));
        assertTrue(answers.contains(logical + "@" + Gib.AREA_GLOBAL + "=1.0"));
        link.setInt(logical, Gib.AREA_GLOBAL, 0);
        link.setInt(Hvac.DEFROST_REAR, Gib.AREA_GLOBAL, 0);
        assertEquals(List.of(
                Hvac.DEFROST_REAR + "@g=1",
                Hvac.MIRROR_DEFROST + "@g=1",
                actual + "@g=0",
                Hvac.DEFROST_REAR + "@g=0",
                Hvac.MIRROR_DEFROST + "@g=0"
        ), car.sets);
        assertEquals(0, car.zonelessCalls);
    }

    @Test
    public void globalSupportFallsBackToZoneAllWhenZonelessReturnsError() {
        car.support.put(Hvac.MIRROR_DEFROST, FunctionStatus.error);
        car.zonedSupport.put(Hvac.MIRROR_DEFROST + "@" + Gib.AREA_GLOBAL, FunctionStatus.active);
        Ecarx link = connect();
        link.setInt(Hvac.DEFROST_REAR, Gib.AREA_GLOBAL, 1);
        assertEquals(List.of(
                Hvac.DEFROST_REAR + "@g=1",
                Hvac.MIRROR_DEFROST + "@g=1"
        ), car.sets);
    }

    @Test
    public void unknownSupportDoesNotSelect2026AndIsRetriedLater() {
        int logical = Hvac.WINDSHIELD_HEAT_ATLAS;
        car.support.put(logical, FunctionStatus.error);
        car.support.put(Hvac.WINDSHIELD_HEAT_2026, FunctionStatus.active);
        Ecarx link = connect();
        link.setInt(logical, Gib.AREA_GLOBAL, 1);
        assertEquals(List.of(logical + "@g=1"), car.sets);
        noLegacyWindshield();
        link.setInt(logical, Gib.AREA_GLOBAL, 0);
        assertEquals(Hvac.WINDSHIELD_HEAT_2026 + "@g=0", car.sets.get(1));
    }

    @Test
    public void sunshadeUsesNewAreaForReadsWritesAndCallbackRereads() {
        int id = Hvac.WINDOW_POS;
        car.zonedSupport.put(id + "@" + Hvac.ZONE_SUNSHADE, FunctionStatus.notavailable);
        car.zonedSupport.put(id + "@8", FunctionStatus.notactive);
        car.values.put(id + "@8", 20f);
        car.values.put(id + "@4", 0f);
        Ecarx link = connect();
        link.requestProperty(id, Hvac.ZONE_SUNSHADE, true);
        link.requestProperty(id, Hvac.ZONE_SUNROOF, true);
        link.listenProperty(id, Hvac.ZONE_SUNSHADE, true);
        link.listenProperty(id, Hvac.ZONE_SUNROOF, true);
        link.setFloat(id, Hvac.ZONE_SUNSHADE, 50f);
        assertEquals(List.of(id + "@8=50.0"), car.sets);
        answers.clear();
        car.values.put(id + "@8", 50f);
        car.watchers.get(id).onCustomizeFunctionValueChanged(id, 8, 50f);
        ShadowLooper.idleMainLooper();
        assertTrue(answers.contains(id + "@" + Hvac.ZONE_SUNSHADE + "=50.0"));
        assertTrue(answers.contains(id + "@4=0.0"));
    }

    @Test
    public void sunshadeKeepsLegacyAreaWhenSupportedOrUnknown() {
        Ecarx link = connect();
        car.zonedSupport.put(Hvac.WINDOW_POS + "@8", FunctionStatus.active);
        link.setFloat(Hvac.WINDOW_POS, Hvac.ZONE_SUNSHADE, 20f);
        car.zonedSupport.put(Hvac.WINDOW_POS + "@" + Hvac.ZONE_SUNSHADE,
                FunctionStatus.notactive);
        link.setFloat(Hvac.WINDOW_POS, Hvac.ZONE_SUNSHADE, 50f);
        assertEquals(List.of(Hvac.WINDOW_POS + "@" + Hvac.ZONE_SUNSHADE + "=20.0",
                Hvac.WINDOW_POS + "@" + Hvac.ZONE_SUNSHADE + "=50.0"), car.sets);
    }

    @Test
    public void tailgateReadsSeparateStateButWritesDoorWithTheStatesNextMove() {
        int logical = Hvac.DOOR;
        int actual = Hvac.TAILGATE_STATE;
        int zone = Hvac.ZONE_TRUNK;
        car.zonedSupport.put(actual + "@" + zone, FunctionStatus.active);
        car.values.put(actual + "@" + zone, Hvac.TAILGATE_CLOSED);
        Ecarx link = connect();
        link.requestProperty(logical, zone, false);
        link.listenProperty(logical, zone, false);
        link.setInt(logical, zone, 1);
        assertEquals(List.of(logical + "@" + zone + "=1"), car.sets);
        assertTrue(car.watchers.containsKey(actual));
        car.values.put(actual + "@" + zone, Hvac.TAILGATE_OPEN);
        car.watchers.get(actual).onFunctionValueChanged(actual, zone, Hvac.TAILGATE_OPEN);
        ShadowLooper.idleMainLooper();
        car.values.put(actual + "@" + zone, Hvac.TAILGATE_UNKNOWN);
        link.requestProperty(logical, zone, false);
        // Shown closed as in MyGeelyWidgets, and a tap there only closes.
        link.setInt(logical, zone, 1);
        car.values.put(actual + "@" + zone, 42);
        link.requestProperty(logical, zone, false);
        link.setInt(logical, zone, 1);
        assertEquals(List.of(logical + "@" + zone + "=1", logical + "@" + zone + "=0"),
                car.sets);
        assertEquals(List.of(logical + "@" + zone + "=0.0", logical + "@" + zone + "=1.0",
                logical + "@" + zone + "=0.0", logical + "@" + zone + "=-1.0"), answers);
    }

    @Test
    public void tailgateStoppedWhileClosingOpensAgainAndHalfOpenReversesTheLastMove() {
        int zone = Hvac.ZONE_TRUNK;
        String state = Hvac.TAILGATE_STATE + "@" + zone;
        car.zonedSupport.put(state, FunctionStatus.active);
        Ecarx link = connect();
        car.values.put(state, Hvac.TAILGATE_STOPPED_CLOSING);
        link.setInt(Hvac.DOOR, zone, 0);
        car.values.put(state, Hvac.TAILGATE_MIN_POSITION);
        link.setInt(Hvac.DOOR, zone, 0);
        car.values.put(state, Hvac.TAILGATE_CLOSING_SLOW);
        link.requestProperty(Hvac.DOOR, zone, false);
        car.values.put(state, Hvac.TAILGATE_HALF_OPEN);
        link.setInt(Hvac.DOOR, zone, 0);
        car.values.put(state, Hvac.TAILGATE_OPENING);
        link.requestProperty(Hvac.DOOR, zone, false);
        car.values.put(state, Hvac.TAILGATE_HALF_OPEN);
        link.setInt(Hvac.DOOR, zone, 1);
        String door = Hvac.DOOR + "@" + zone + "=";
        assertEquals(List.of(door + 1, door + 1, door + 1, door + 0), car.sets);
    }

    @Test
    public void fanBlowerFollowsTheModelUnlessTheCarHasNone() {
        Ecarx link = connect();
        String key = ClimateCommands.FAN_BLOWER + "@8";
        car.zonedSupport.put(key, FunctionStatus.active);
        assertFalse(link.fanBlower(false));
        car.zonedSupport.put(key, FunctionStatus.error);
        assertTrue(link.fanBlower(true));
        car.zonedSupport.put(key, FunctionStatus.notactive);
        assertTrue(link.fanBlower(true));
    }

    @Test
    public void missingFanBlowerIsRememberedUntilTheCarServiceIsLost() {
        String key = ClimateCommands.FAN_BLOWER + "@8";
        car.zonedSupport.put(key, FunctionStatus.notavailable);
        Ecarx link = connect();
        assertFalse(link.fanBlower(true));
        car.zonedSupport.put(key, FunctionStatus.active);
        assertFalse(link.fanBlower(true));
        car.down = true;
        link.requestProperty(TEMP, 1, true);
        car.down = false;
        assertTrue(link.fanBlower(true));
    }

    @Test
    public void movingTailgateUsesPauseInsteadOfReversing() {
        int zone = Hvac.ZONE_TRUNK;
        car.zonedSupport.put(Hvac.TAILGATE_STATE + "@" + zone, FunctionStatus.active);
        car.values.put(Hvac.TAILGATE_STATE + "@" + zone, 738330115);
        Ecarx link = connect();
        link.setInt(Hvac.DOOR, zone, 0);
        assertEquals(List.of(Hvac.DOOR + "@" + zone + "=" + Hvac.TAILGATE_PAUSE), car.sets);
    }

    @Test
    public void legacyTailgateKeepsItsReadWriteProperty() {
        int id = Hvac.DOOR;
        int zone = Hvac.ZONE_TRUNK;
        car.zonedSupport.put(Hvac.TAILGATE_STATE + "@" + zone, FunctionStatus.notavailable);
        car.values.put(id + "@" + zone, 1);
        Ecarx link = connect();
        link.requestProperty(id, zone, false);
        link.listenProperty(id, zone, false);
        link.setInt(id, zone, 0);
        assertEquals(List.of(id + "@" + zone + "=1.0"), answers);
        assertEquals(List.of(id + "@" + zone + "=0"), car.sets);
        assertTrue(car.watchers.containsKey(id));
    }

    @Test
    public void definiteAnswersAreAskedOnceAndCallbacksNeverAsk() {
        noLegacyWindshield();
        car.support.put(Hvac.WINDSHIELD_HEAT_2026, FunctionStatus.notavailable);
        car.zonedSupport.put(Hvac.TAILGATE_STATE + "@" + Hvac.ZONE_TRUNK,
                FunctionStatus.notavailable);
        car.zonedSupport.put(Hvac.WINDOW_POS + "@" + Hvac.ZONE_SUNSHADE,
                FunctionStatus.notavailable);
        car.zonedSupport.put(Hvac.WINDOW_POS + "@8", FunctionStatus.notavailable);
        car.values.put(Hvac.WINDSHIELD_HEAT_ATLAS + "@g", 0);
        car.values.put(Hvac.DOOR + "@" + Hvac.ZONE_TRUNK, 0);
        car.values.put(Hvac.WINDOW_POS + "@" + Hvac.ZONE_SUNSHADE, 0f);
        Ecarx link = connect();
        link.requestProperty(Hvac.WINDSHIELD_HEAT_ATLAS, Gib.AREA_GLOBAL, false);
        link.requestProperty(Hvac.DOOR, Hvac.ZONE_TRUNK, false);
        link.requestProperty(Hvac.WINDOW_POS, Hvac.ZONE_SUNSHADE, true);
        link.listenProperty(Hvac.WINDSHIELD_HEAT_ATLAS, Gib.AREA_GLOBAL, false);
        link.listenProperty(Hvac.DOOR, Hvac.ZONE_TRUNK, false);
        int asked = car.supportQueries;
        link.requestProperty(Hvac.WINDSHIELD_HEAT_ATLAS, Gib.AREA_GLOBAL, false);
        link.requestProperty(Hvac.DOOR, Hvac.ZONE_TRUNK, false);
        link.requestProperty(Hvac.WINDOW_POS, Hvac.ZONE_SUNSHADE, true);
        link.setInt(Hvac.WINDSHIELD_HEAT_ATLAS, Gib.AREA_GLOBAL, 1);
        car.watchers.get(Hvac.DOOR).onFunctionValueChanged(Hvac.DOOR, Hvac.ZONE_TRUNK, 1);
        ShadowLooper.idleMainLooper();
        assertEquals(asked, car.supportQueries);
        assertEquals(Hvac.WINDSHIELD_HEAT_ATLAS + "@g=1", car.sets.get(0));
    }

    @Test
    public void callbacksDoNotAskAboutUnknownVariants() {
        car.values.put(Hvac.WINDSHIELD_HEAT_ATLAS + "@g", 0);
        car.values.put(TEMP + "@1", 22f);
        Ecarx link = connect();
        link.requestProperty(Hvac.WINDSHIELD_HEAT_ATLAS, Gib.AREA_GLOBAL, false);
        link.requestProperty(TEMP, 1, true);
        link.listenProperty(Hvac.WINDSHIELD_HEAT_ATLAS, Gib.AREA_GLOBAL, false);
        link.listenProperty(TEMP, 1, true);
        int asked = car.supportQueries;
        car.watchers.get(TEMP).onCustomizeFunctionValueChanged(TEMP, 1, 23f);
        ShadowLooper.idleMainLooper();
        assertEquals(asked, car.supportQueries);
    }

    @Test
    public void serviceLossRechecksThePreviouslySelectedWindshieldVariant() {
        noLegacyWindshield();
        int logical = Hvac.WINDSHIELD_HEAT_ATLAS;
        car.support.put(Hvac.WINDSHIELD_HEAT_2026, FunctionStatus.active);
        car.values.put(Hvac.WINDSHIELD_HEAT_2026 + "@g", 1);
        Ecarx link = connect();
        link.requestProperty(logical, Gib.AREA_GLOBAL, false);
        car.down = true;
        link.requestProperty(logical, Gib.AREA_GLOBAL, false);
        car.down = false;
        car.support.put(logical, FunctionStatus.notactive);
        link.setInt(logical, Gib.AREA_GLOBAL, 0);
        assertEquals(List.of(logical + "@g=0"), car.sets);
    }

    private void newSeatMemory() {
        car.zonedSupport.put(Hvac.SEAT_MEMORY_RESTORE + "@1", FunctionStatus.notavailable);
        car.zonedSupport.put(Hvac.SEAT_POSITION_SET + "@1", FunctionStatus.active);
        car.zonedSupport.put(Hvac.SEAT_POSITION_BUTTON + "@1", FunctionStatus.active);
    }

    @Test
    public void newSeatMemoryAlternatesSlotsAndSendsRestoreAfterSelection() {
        newSeatMemory();
        Ecarx link = connect();
        assertTrue(link.carFunction("SEAT_MEMORY"));
        assertTrue(link.carFunction("SEAT_MEMORY"));
        assertEquals(List.of(Hvac.SEAT_POSITION_SET + "@1=1",
                Hvac.SEAT_POSITION_BUTTON + "@1=2", Hvac.SEAT_POSITION_SET + "@1=2",
                Hvac.SEAT_POSITION_BUTTON + "@1=2"), car.sets);
    }

    @Test
    public void seatMemoryDoesNotRestoreIfSelectionFailedOrFallBackAfterPartialCommand() {
        newSeatMemory();
        car.rejectedFunction = Hvac.SEAT_POSITION_SET;
        Ecarx link = connect();
        assertTrue(link.carFunction("SEAT_MEMORY"));
        assertEquals(List.of(Hvac.SEAT_POSITION_SET + "@1=1"), car.sets);
        car.rejectedFunction = 0;
        link.carFunction("SEAT_MEMORY");
        assertEquals(Hvac.SEAT_POSITION_SET + "@1=1", car.sets.get(1));
    }

    @Test
    public void legacyOrUnknownSeatMemoryKeepsTheBridgeAction() {
        Ecarx link = connect();
        assertFalse(link.carFunction("SEAT_MEMORY"));
        assertFalse(link.carFunction("CLIMATE_MENU"));
        car.zonedSupport.put(Hvac.SEAT_MEMORY_RESTORE + "@1", FunctionStatus.active);
        car.zonedSupport.put(Hvac.SEAT_POSITION_SET + "@1", FunctionStatus.active);
        car.zonedSupport.put(Hvac.SEAT_POSITION_BUTTON + "@1", FunctionStatus.active);
        assertFalse(link.carFunction("SEAT_MEMORY"));
        assertTrue(car.sets.isEmpty());
    }

    @Test
    public void newSeatMemorySlotSurvivesANewLink() {
        newSeatMemory();
        connect().carFunction("SEAT_MEMORY");
        connect().carFunction("SEAT_MEMORY");
        assertEquals(Hvac.SEAT_POSITION_SET + "@1=2", car.sets.get(2));
    }

    @Test
    public void signatureRejectionUsesCarImplForReadsWritesAndWatchers() {
        Car.createError = new SecurityException("signature rejected");
        car.values.put(SEAT + "@1", 2);
        car.sensors.put(Hvac.SENSOR_TEMPERATURE_INDOOR, 21.4f);
        Ecarx link = connect();
        link.requestProperty(SEAT, 1, false);
        link.requestSensor(Hvac.SENSOR_TEMPERATURE_INDOOR);
        link.setInt(SEAT, 1, 3);
        link.listenProperty(SEAT, 1, false);
        link.listenSensor(Hvac.SENSOR_TEMPERATURE_INDOOR);
        assertEquals(List.of(SEAT + "@1=2.0",
                "s" + Hvac.SENSOR_TEMPERATURE_INDOOR + "=21.4"), answers);
        assertEquals(List.of(SEAT + "@1=3"), car.sets);
        assertTrue(car.watchers.containsKey(SEAT));
        assertTrue(car.listeners.containsKey(Hvac.SENSOR_TEMPERATURE_INDOOR));
        assertEquals(1, CarImpl.creations);
    }

    @Test
    public void normalFactoryDoesNotUseCarImpl() {
        connect();
        assertEquals(0, CarImpl.creations);
    }

    @Test
    public void otherFactoryErrorsDoNotUseCarImpl() {
        Car.createError = new IllegalStateException("car service is down");
        Ecarx link = connect();
        link.requestProperty(SEAT, 1, false);
        assertTrue(answers.isEmpty());
        assertEquals(0, CarImpl.creations);
    }

    @Test
    public void failedCarImplCreationCanBeRetried() {
        Car.createError = new SecurityException("signature rejected");
        CarImpl.createError = new IllegalStateException("car service is down");
        Ecarx link = connect();
        assertTrue(answers.isEmpty());
        CarImpl.createError = null;
        car.values.put(SEAT + "@1", 2);
        link.requestProperty(SEAT, 1, false);
        assertEquals(List.of(SEAT + "@1=2.0"), answers);
        assertEquals(2, CarImpl.creations);
    }

    @Test
    public void carThatComesUpLaterIsAskedForAgain() {
        Car.instance = null;
        Ecarx link = connect();
        link.requestProperty(SEAT, 1, false);
        assertTrue(answers.isEmpty());

        Car.instance = car;
        car.values.put(SEAT + "@1", 2);
        link.requestProperty(SEAT, 1, false);
        assertEquals(List.of(SEAT + "@1=2.0"), answers);
    }

    @Test
    public void globalAreaUsesZonelessCallsAndZonesTheZonedOnes() {
        car.values.put(SEAT + "@g", 2);
        car.values.put(SEAT + "@1", 3);
        car.values.put(TEMP + "@1", 22.5f);
        Ecarx link = connect();
        link.requestProperty(SEAT, Gib.AREA_GLOBAL, false);
        link.requestProperty(SEAT, 1, false);
        link.requestProperty(TEMP, 1, true);
        assertEquals(List.of(SEAT + "@" + Gib.AREA_GLOBAL + "=2.0", SEAT + "@1=3.0",
                TEMP + "@1=22.5"), answers);

        link.setInt(SEAT, Gib.AREA_GLOBAL, 1);
        link.setFloat(TEMP, 4, 21f);
        assertEquals(List.of(SEAT + "@g=1", TEMP + "@4=21.0"), car.sets);
    }

    @Test
    public void unsupportedFunctionAnswersLikeTheBridge() {
        Ecarx link = connect();
        link.requestProperty(SEAT, 1, false);
        assertEquals(List.of(SEAT + "@1=-1.0"), answers);
    }

    @Test
    public void watcherWaitsForAnAnswerAndReregistersAfterAFailure() {
        car.down = true;
        Ecarx link = connect();
        link.listenProperty(SEAT, 1, false);
        link.requestProperty(SEAT, 1, false);
        assertTrue(car.watchers.isEmpty());

        car.down = false;
        car.values.put(SEAT + "@1", 1);
        link.requestProperty(SEAT, 1, false);
        assertTrue(car.watchers.isEmpty());
        link.listenProperty(SEAT, 1, false);
        assertTrue(car.watchers.containsKey(SEAT));

        car.watchers.clear();
        link.listenProperty(SEAT, 1, false);
        assertTrue(car.watchers.isEmpty());
        car.down = true;
        link.requestProperty(SEAT, 1, false);
        car.down = false;
        link.requestProperty(SEAT, 1, false);
        link.listenProperty(SEAT, 1, false);
        assertTrue(car.watchers.containsKey(SEAT));
    }

    @Test
    public void changeRereadsEveryWatchedArea() {
        car.values.put(SEAT + "@1", 0);
        car.values.put(SEAT + "@g", 0);
        Ecarx link = connect();
        link.requestProperty(SEAT, 1, false);
        link.requestProperty(SEAT, Gib.AREA_GLOBAL, false);
        link.listenProperty(SEAT, 1, false);
        link.listenProperty(SEAT, Gib.AREA_GLOBAL, false);
        answers.clear();

        car.values.put(SEAT + "@1", 3);
        car.values.put(SEAT + "@g", 3);
        // A late callback of an earlier change must not win over the car's current value.
        car.watchers.get(SEAT).onFunctionValueChanged(SEAT, 1, 1);
        ShadowLooper.idleMainLooper();
        assertTrue(answers.toString(), answers.contains(SEAT + "@1=3.0"));
        assertTrue(answers.toString(), answers.contains(SEAT + "@" + Gib.AREA_GLOBAL + "=3.0"));
        assertEquals(2, answers.size());
    }

    @Test
    public void sensorsAreReadAndWatched() {
        car.sensors.put(Hvac.SENSOR_TEMPERATURE_INDOOR, 21.4f);
        Ecarx link = connect();
        link.requestSensor(Hvac.SENSOR_TEMPERATURE_INDOOR);
        link.listenSensor(Hvac.SENSOR_TEMPERATURE_INDOOR);
        assertEquals(List.of("s" + Hvac.SENSOR_TEMPERATURE_INDOOR + "=21.4"), answers);
        assertTrue(car.listeners.containsKey(Hvac.SENSOR_TEMPERATURE_INDOOR));

        car.listeners.get(Hvac.SENSOR_TEMPERATURE_INDOOR)
                .onSensorValueChanged(Hvac.SENSOR_TEMPERATURE_INDOOR, 22f);
        ShadowLooper.idleMainLooper();
        assertEquals("s" + Hvac.SENSOR_TEMPERATURE_INDOOR + "=22.0", answers.get(1));

        link.close();
        assertTrue(car.listeners.isEmpty());
        assertFalse(car.watchers.containsKey(Hvac.SENSOR_TEMPERATURE_INDOOR));
    }

    @Test
    public void serviceLossRecreatesCarOnNextRead() {
        car.values.put(Hvac.STEERING_WHEEL_HEAT + "@g", 1);
        Ecarx link = connect();
        link.requestProperty(Hvac.STEERING_WHEEL_HEAT, Gib.AREA_GLOBAL, false);
        assertEquals(1, Car.creations);

        car.down = true;
        link.requestProperty(Hvac.STEERING_WHEEL_HEAT, Gib.AREA_GLOBAL, false);

        Car restarted = new Car();
        restarted.values.put(Hvac.STEERING_WHEEL_HEAT + "@g", 0);
        Car.instance = restarted;
        link.requestProperty(Hvac.STEERING_WHEEL_HEAT, Gib.AREA_GLOBAL, false);
        assertEquals(2, Car.creations);
        assertEquals(List.of(
                Hvac.STEERING_WHEEL_HEAT + "@" + Gib.AREA_GLOBAL + "=1.0",
                Hvac.STEERING_WHEEL_HEAT + "@" + Gib.AREA_GLOBAL + "=0.0"), answers);
    }

    @Test
    public void failedWriteReconnectsAndRetriesOnce() {
        Ecarx link = connect();
        assertEquals(1, Car.creations);

        car.down = true;
        Car restarted = new Car();
        Car.instance = restarted;
        link.setInt(Hvac.STEERING_WHEEL_HEAT, Gib.AREA_GLOBAL, 0);
        assertEquals(2, Car.creations);
        assertTrue(car.sets.isEmpty());
        assertEquals(List.of(Hvac.STEERING_WHEEL_HEAT + "@g=0"), restarted.sets);

        restarted.down = true;
        Car restartedAgain = new Car();
        Car.instance = restartedAgain;
        link.setFloat(TEMP, Hvac.ZONE_DRIVER, 22f);
        assertEquals(3, Car.creations);
        assertEquals(List.of(TEMP + "@1=22.0"), restartedAgain.sets);
    }

    @Test
    public void rejectedWriteDoesNotDropConnection() {
        car.rejectedFunction = Hvac.STEERING_WHEEL_HEAT;
        Ecarx link = connect();
        link.setInt(Hvac.STEERING_WHEEL_HEAT, Gib.AREA_GLOBAL, 0);
        assertEquals(1, Car.creations);
        assertEquals(List.of(Hvac.STEERING_WHEEL_HEAT + "@g=0"), car.sets);
    }
}
