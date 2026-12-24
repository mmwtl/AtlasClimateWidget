package com.mmwtl.atlasclimatewidget;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Rect;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowActivity;
import org.robolectric.shadows.ShadowAlertDialog;
import org.robolectric.shadows.ShadowLooper;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30)
public final class MainActivityTest {

    @Test
    public void tabsSwitchPagesAndSelectionSurvivesSavedState() {
        ActivityController<MainActivity> controller = open();
        try {
            View root = root(controller);
            for (String tab : new String[]{"Блоки", "Плитки", "Вид", "Система"}) {
                assertTrue(tab, shown(find(root, tab)));
            }
            assertTrue(shown(find(root, "Высота виджета")));
            assertTrue(shown(find(root, "Строка датчиков")));
            assertFalse(shown(find(root, "Сетка плиток")));
            assertTrue("preview on layout tabs", shown(find(root, "Предпросмотр")));

            find(root, "Плитки").performClick();
            assertTrue(shown(find(root, "Сетка плиток")));
            assertTrue(shown(find(root, "Функции")));
            assertFalse(shown(find(root, "Высота виджета")));

            find(root, "Вид").performClick();
            assertTrue(shown(find(root, "Оформление")));
            assertFalse(shown(find(root, "Сетка плиток")));

            find(root, "Система").performClick();
            assertTrue(shown(find(root, "Связь с автомобилем")));
            assertTrue(shown(find(root, "Автомобиль")));
            assertTrue(shown(find(root, "Интерфейс приложения")));
            assertFalse("preview hidden on System", shown(find(root, "Предпросмотр")));

            Bundle state = new Bundle();
            controller.saveInstanceState(state);
            ActivityController<MainActivity> restored =
                    Robolectric.buildActivity(MainActivity.class).create(state);
            try {
                View restoredRoot = root(restored);
                assertTrue(shown(find(restoredRoot, "Связь с автомобилем")));
                assertFalse(shown(find(restoredRoot, "Высота виджета")));
            } finally {
                restored.destroy();
            }
        } finally {
            close(controller);
        }
    }

    @Test
    public void displayModeSwitchKeepsWidgetAndOverlayLayouts() {
        Prefs prefs = new Prefs(RuntimeEnvironment.getApplication());
        WidgetConfig placed = new WidgetConfig();
        placed.temperatureZones = WidgetConfig.TempZones.BOTH;
        prefs.setWidget(42, placed);
        WidgetConfig overlay = new WidgetConfig();
        overlay.temperatureEnabled = false;
        prefs.setWidget(Prefs.OVERLAY_ID, overlay);

        ActivityController<MainActivity> controller = open();
        try {
            find(root(controller), "Система").performClick();
            assertTrue(prefs.isWidgetMode());
            assertTrue(shown(find(root(controller), "Добавить Android-виджет")));

            find(root(controller), "Оверлей").performClick();
            ShadowLooper.runUiThreadTasks();
            assertFalse(prefs.isWidgetMode());
            assertTrue(shown(find(root(controller), "Настроить макет оверлея")));
            assertTrue(shown(find(root(controller), "Запустить оверлей")));
            assertTrue(shown(find(root(controller), "Видимость оверлея")));
            assertFalse(shown(find(root(controller), "Добавить Android-виджет")));

            find(root(controller), "Вид").performClick();
            assertTrue(shown(find(root(controller), "Размер оверлея")));
            assertTrue(shown(find(root(controller), "Положение и перемещение")));

            find(root(controller), "Блоки").performClick();
            assertFalse(shown(find(root(controller), "Высота виджета")));
            assertTrue(find(root(controller), "Применить ко всем") == null);

            find(root(controller), "Система").performClick();
            find(root(controller), "Виджет").performClick();
            ShadowLooper.runUiThreadTasks();
            assertTrue(prefs.isWidgetMode());
            assertTrue(prefs.widget(42).hasPassengerTemperature());
            assertFalse(prefs.widget(Prefs.OVERLAY_ID).temperatureEnabled);
        } finally {
            close(controller);
        }
    }

    @Test
    public void fanLabelsTogglePersistsAndRendersIconOnlyVariants() {
        ActivityController<MainActivity> controller = open();
        try {
            View root = root(controller);
            View labels = find(root, controller.get().getString(R.string.fan_labels));
            assertTrue(shown(labels));
            assertTrue(new Prefs(controller.get()).template().fanLabels);

            labels.performClick();
            ShadowLooper.runUiThreadTasks();
            assertFalse(new Prefs(controller.get()).template().fanLabels);

            // Render icon-only fan block across BAR/ROWS, CLASSIC/CONSOLE, and manual/AUTO.
            ClimateStore store = new ClimateStore();
            store.putProperty(Hvac.FAN_SPEED, Hvac.ZONE_ROW_1_ALL, Hvac.FAN_SPEED_LEVEL_1 + 2, 1L);
            store.putProperty(Hvac.AUTO_FAN_SETTING, Hvac.ZONE_ROW_1_ALL, Hvac.AUTO_FAN_NORMAL, 1L);
            for (boolean auto : new boolean[]{false, true}) {
                store.putProperty(Hvac.AUTO, Hvac.ZONE_DRIVER,
                        auto ? ClimateFunction.AUTO.onValue : ClimateFunction.AUTO.offValue, 1L);
                ClimateState state = store.snapshot(1L);
                for (WidgetConfig.FanLayout fanLayout : WidgetConfig.FanLayout.values()) {
                    for (WidgetConfig.Style style : WidgetConfig.Style.values()) {
                        WidgetConfig config = new WidgetConfig();
                        config.fanLayout = fanLayout;
                        config.style = style;
                        config.fanLabels = false;
                        WidgetGeometry.Plan plan = WidgetGeometry.plan(config, 900, 0, 2f, 29);
                        WidgetRenderer renderer = new WidgetRenderer(controller.get(), config,
                                state, CarModel.ATLAS, plan);
                        for (WidgetGeometry.Strip strip : plan.strips) {
                            if (strip.block == WidgetConfig.Block.FAN) {
                                android.graphics.Bitmap bitmap = renderer.render(strip);
                                assertNotNull(bitmap);
                                bitmap.recycle();
                            }
                        }
                    }
                }
            }
        } finally {
            close(controller);
        }
    }

    @Test
    public void usagePermissionButtonOpensPackageUsageSettings() {
        android.app.Application app = RuntimeEnvironment.getApplication();
        android.app.AppOpsManager appOps = app.getSystemService(android.app.AppOpsManager.class);
        Shadows.shadowOf(appOps).setMode(android.app.AppOpsManager.OPSTR_GET_USAGE_STATS,
                android.os.Process.myUid(), app.getPackageName(),
                android.app.AppOpsManager.MODE_IGNORED);
        Prefs prefs = new Prefs(app);
        prefs.setWidgetMode(false);
        ActivityController<MainActivity> controller = open();
        try {
            find(root(controller), "Система").performClick();
            View usageButton = find(root(controller),
                    controller.get().getString(R.string.overlay_allow_usage));
            assertTrue(shown(usageButton));
            usageButton.performClick();
            Intent started = Shadows.shadowOf(controller.get()).getNextStartedActivity();
            assertNotNull(started);
            assertEquals(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS, started.getAction());
            assertEquals("package:" + controller.get().getPackageName(),
                    started.getDataString());
        } finally {
            close(controller);
        }
    }

    @Test
    public void overlayGeometryCardsHideForShortcutWindowLayout() {
        Prefs prefs = new Prefs(RuntimeEnvironment.getApplication());
        prefs.setWidgetMode(false);
        ActivityController<MainActivity> controller = open();
        try {
            View root = root(controller);
            find(root, "Вид").performClick();
            assertTrue(shown(find(root, "Размер оверлея")));
            assertTrue(shown(find(root, "Положение и перемещение")));

            find(root, "Система").performClick();
            find(root, "Настроить раскладку окна").performClick();
            find(root, "Вид").performClick();
            assertFalse(shown(find(root, "Размер оверлея")));
            assertFalse(shown(find(root, "Положение и перемещение")));
        } finally {
            close(controller);
        }
    }

    @Test
    public void overlayOffsetsMigrateFromLegacyDpToPixels() {
        Prefs prefs = new Prefs(RuntimeEnvironment.getApplication());
        prefs.raw().edit()
                .putInt(Prefs.KEY_OVERLAY_X, 20)
                .putInt(Prefs.KEY_OVERLAY_Y, 124)
                .remove(Prefs.KEY_OVERLAY_X_PX)
                .remove(Prefs.KEY_OVERLAY_Y_PX)
                .apply();
        prefs.migrateOverlayOffsets(2f);
        assertEquals(40, prefs.overlayOffsetXPx(2f));
        assertEquals(248, prefs.overlayOffsetYPx(2f));
        assertEquals(40, prefs.exportBackup(new int[0]).overlayOffsetXPx);
        assertEquals(248, prefs.exportBackup(new int[0]).overlayOffsetYPx);
    }

    @Test
    public void overlayManualHeightUsesSafeDisplayWithoutResizingShortcutWindow() {
        var context = RuntimeEnvironment.getApplication();
        Prefs prefs = new Prefs(context);
        WidgetConfig overlay = prefs.widget(Prefs.OVERLAY_ID);
        Rect bounds = new Rect(0, 24, 1440, 1864);
        WidgetViews.Size auto = ClimateOverlay.size(context, bounds, prefs, overlay, ClimateState.EMPTY);
        assertEquals(1325, auto.widthPx);
        assertTrue(auto.heightPx > 368);
        int shortcutHeight = ClimatePanelActivity.size(context, prefs, ClimateState.EMPTY).heightPx;

        SettingsBackup backup = new SettingsBackup();
        backup.overlayHeightPercent = 20;
        prefs.importBackup(SettingsBackup.parse(backup.toJson("test")), new int[0]);
        WidgetViews.Size manual = ClimateOverlay.size(context, bounds, prefs, overlay, ClimateState.EMPTY);
        assertEquals(auto.widthPx, manual.widthPx);
        assertEquals(368, manual.heightPx);
        assertEquals(shortcutHeight, ClimatePanelActivity.size(context, prefs, ClimateState.EMPTY).heightPx);
        assertEquals(368, prefs.exportBackup(new int[0]).overlayHeightPx);

        prefs.setOverlaySize(960, 480);
        WidgetViews.Size exact = ClimateOverlay.size(context, bounds, prefs, overlay, ClimateState.EMPTY);
        assertEquals(960, exact.widthPx);
        assertEquals(480, exact.heightPx);
        WidgetViews.Size otherDisplay = ClimateOverlay.size(context, new Rect(0, 0, 1280, 720),
                prefs, overlay, ClimateState.EMPTY);
        assertEquals(exact.widthPx, otherDisplay.widthPx);
        assertEquals(exact.heightPx, otherDisplay.heightPx);
    }

    @Test
    public void collapsibleSectionsStartClosedAndOpenFromHeader() {
        ActivityController<MainActivity> controller = open();
        try {
            View root = root(controller);
            find(root, "Вид").performClick();
            assertFalse(shown(find(root, "Внутренний отступ")));
            header(find(root, "Карточки и отступы")).performClick();
            assertTrue(shown(find(root, "Внутренний отступ")));
            header(find(root, "Карточки и отступы")).performClick();
            assertFalse(shown(find(root, "Внутренний отступ")));

            find(root, "Плитки").performClick();
            View available = header(find(root, "Доступные функции"));
            assertNotNull(available);
            assertFalse(shown(find(root, "Ионизатор")));
            available.performClick();
            assertTrue(shown(find(root, "Ионизатор")));
        } finally {
            close(controller);
        }
    }

    @Test
    public void bodyFunctionChoicesFollowModelChanges() {
        ActivityController<MainActivity> controller = open();
        try {
            View root = root(controller);
            for (String model : new String[]{"Geely Atlas", "Geely Preface", "Geely Cityray"}) {
                find(root, model).performClick();
                boolean preface = model.equals("Geely Preface");
                assertEquals(preface, find(root, "Фары") != null);
                assertEquals(!preface, find(root, "Память сидений (GInputBridge)") != null);
            }
        } finally {
            close(controller);
        }
    }

    @Test
    public void changingModelKeepsSavedUnsupportedTilesRemovable() {
        Prefs prefs = new Prefs(RuntimeEnvironment.getApplication());
        WidgetConfig config = new WidgetConfig();
        config.setFunctionEnabled(ClimateFunction.HEADLIGHTS, true);
        prefs.setCarModel(CarModel.PREFACE);
        prefs.setTemplate(config);
        ActivityController<MainActivity> controller = open();
        try {
            View root = root(controller);
            find(root, "Geely Atlas").performClick();
            String title = "Фары (недоступно для выбранной модели)";
            assertNotNull(find(root, title));
            assertTrue(prefs.template().functions.contains(ClimateFunction.HEADLIGHTS));
            find(root, title).performClick();
            ShadowLooper.runUiThreadTasks();
            assertFalse(prefs.template().functions.contains(ClimateFunction.HEADLIGHTS));
            assertTrue(find(root, title) == null);
        } finally {
            close(controller);
        }
    }

    @Test
    public void importButtonPicksFileAndImportsAfterConfirmation() throws Exception {
        SettingsBackup backup = new SettingsBackup();
        backup.carModel = CarModel.CITYRAY.name();
        backup.levelsFromMax = true;
        backup.template.columns = 4;
        java.io.File file = java.io.File.createTempFile("backup", ".json");
        file.deleteOnExit();
        java.nio.file.Files.write(file.toPath(),
                backup.toJson("test").getBytes(java.nio.charset.StandardCharsets.UTF_8));
        ActivityController<MainActivity> controller = open();
        try {
            View root = root(controller);
            find(root, "Система").performClick();
            find(root, "Импортировать настройки из JSON").performClick();
            ShadowActivity shadow = Shadows.shadowOf(controller.get());
            Intent picker = shadow.getNextStartedActivityForResult().intent;
            assertEquals(Intent.ACTION_OPEN_DOCUMENT, picker.getAction());
            shadow.receiveResult(picker, android.app.Activity.RESULT_OK,
                    new Intent().setData(android.net.Uri.fromFile(file)));

            AlertDialog dialog = (AlertDialog) ShadowAlertDialog.getLatestDialog();
            assertNotNull(dialog);
            assertTrue(dialog.isShowing());
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
            ShadowLooper.runUiThreadTasks();
            Prefs prefs = new Prefs(controller.get());
            assertEquals(CarModel.CITYRAY, prefs.carModel());
            assertTrue(prefs.levelsFromMax());
            assertEquals(4, prefs.template().columns);
        } finally {
            close(controller);
        }
    }

    @Test
    @SuppressWarnings("deprecation")
    public void exportButtonSharesJsonFile() {
        ActivityController<MainActivity> controller = open();
        try {
            View root = root(controller);
            find(root, "Система").performClick();
            find(root, "Экспортировать настройки в JSON").performClick();
            Intent chooser = Shadows.shadowOf(controller.get()).getNextStartedActivity();
            assertEquals(Intent.ACTION_CHOOSER, chooser.getAction());
            Intent send = chooser.getParcelableExtra(Intent.EXTRA_INTENT);
            assertEquals(Intent.ACTION_SEND, send.getAction());
            assertEquals("application/json", send.getType());
            android.net.Uri uri = send.getParcelableExtra(Intent.EXTRA_STREAM);
            assertTrue(uri.getLastPathSegment().endsWith("_AtlasClimateWidget-settings.json"));
        } finally {
            close(controller);
        }
    }

    @Test
    public void androidInsetCheckboxPreservesManualOffset() {
        Prefs prefs = new Prefs(RuntimeEnvironment.getApplication());
        prefs.setPanelOffsetDp(96);
        ActivityController<MainActivity> controller = open();
        try {
            View root = root(controller);
            find(root, "Система").performClick();
            View androidInset = find(root, "Андроид отступ");
            assertFalse(shown(androidInset));
            find(root, "Внизу").performClick();
            View offset = find(root, "Отступ снизу");
            assertTrue(shown(offset));
            androidInset.performClick();
            assertTrue(prefs.panelAndroidInset());
            assertFalse(shown(offset));
            androidInset.performClick();
            assertFalse(prefs.panelAndroidInset());
            assertTrue(shown(offset));
            assertEquals(96, prefs.panelOffsetDp());
        } finally {
            close(controller);
        }
    }

    @Test
    public void steeringSwitchHidesOutlineWithoutResettingItsChoice() {
        Prefs prefs = new Prefs(RuntimeEnvironment.getApplication());
        prefs.setPanelShowOutline(true);
        ActivityController<MainActivity> controller = open();
        try {
            View root = root(controller);
            find(root, "Система").performClick();
            View steering = find(root, "Управление климатом с руля");
            View outline = find(root, "Показывать обводку выбранного блока");
            assertTrue(shown(outline));
            steering.performClick();
            assertFalse(prefs.panelSteeringEnabled());
            assertFalse(shown(outline));
            steering.performClick();
            assertTrue(prefs.panelSteeringEnabled());
            assertTrue(shown(outline));
            assertTrue(((android.widget.Switch) outline).isChecked());
        } finally {
            close(controller);
        }
    }

    @Test
    public void exportedBackupRestoresWidgetsByPosition() {
        MainActivity activity = Robolectric.buildActivity(MainActivity.class).create().get();
        Prefs prefs = new Prefs(activity);
        WidgetConfig first = new WidgetConfig();
        first.columns = 3;
        WidgetConfig second = new WidgetConfig();
        second.style = WidgetConfig.Style.CONSOLE;
        prefs.setWidget(12, second);
        prefs.setWidget(5, first);
        prefs.setFanPresets(Prefs.FanPresets.FIVE);
        prefs.setDirectCar(true);
        prefs.setPanelSteeringEnabled(false);
        prefs.setPanelShowOutline(true);
        String json = prefs.exportBackup(new int[]{12, 5}).toJson("test");
        prefs.raw().edit().clear().commit();

        prefs.importBackup(SettingsBackup.parse(json), new int[]{40, 31, 50});
        assertEquals(Prefs.FanPresets.FIVE, prefs.fanPresets());
        assertTrue(prefs.directCar());
        assertFalse(prefs.panelSteeringEnabled());
        assertTrue(prefs.panelShowOutline());
        assertEquals(3, prefs.widget(31).columns);
        assertEquals(WidgetConfig.Style.CONSOLE, prefs.widget(40).style);
        assertTrue("extra widget gets the template", prefs.hasWidget(50));
        assertEquals(new WidgetConfig().columns, prefs.widget(50).columns);
    }

    @Test
    public void tileLevelsCollapseExpandToggleAndPersist() {
        ActivityController<MainActivity> controller = open();
        try {
            View root = root(controller);
            find(root, "Плитки").performClick();

            View level2 = findByDescription(root, "Подогрев водителя: 2");
            assertNotNull(level2);
            assertFalse(shown(level2));

            header(find(root, "Уровни плиток")).performClick();
            assertTrue(shown(level2));

            View level1 = findByDescription(root, "Подогрев водителя: 1");
            View level3 = findByDescription(root, "Подогрев водителя: 3");
            level1.performClick();
            level3.performClick();
            Prefs prefs = new Prefs(controller.get());
            assertTrue(java.util.Arrays.equals(new int[]{2},
                    prefs.template().activeLevels(ClimateFunction.DRIVER_HEAT)));
            assertFalse(level1.isSelected());
            assertTrue(level2.isSelected());
            assertFalse(level3.isSelected());

            // Clicking the last remaining level leaves it selected.
            level2.performClick();
            assertTrue(level2.isSelected());
            assertTrue(java.util.Arrays.equals(new int[]{2},
                    prefs.template().activeLevels(ClimateFunction.DRIVER_HEAT)));

            level3.performClick();
            assertTrue(level3.isSelected());
            assertTrue(java.util.Arrays.equals(new int[]{2, 3},
                    prefs.template().activeLevels(ClimateFunction.DRIVER_HEAT)));

            // Adding Sunroof reveals its position level labels in the expanded section.
            header(find(root, "Доступные функции")).performClick();
            find(root, "Люк").performClick();
            ShadowLooper.runUiThreadTasks();
            assertTrue(shown(findByDescription(root, "Люк: Проветр.")));
            assertTrue(shown(findByDescription(root, "Люк: 20%")));
            assertTrue(shown(findByDescription(root, "Люк: 100%")));
        } finally {
            close(controller);
        }
    }

    @Test
    public void largeIconTileStyleAndSensorTextSizePersistAndRender() {
        ActivityController<MainActivity> controller = open();
        try {
            View root = root(controller);
            assertTrue(shown(find(root, controller.get().getString(R.string.header_text_size))));

            find(root, "Вид").performClick();
            View largeIcons = find(root,
                    controller.get().getString(R.string.tile_style_icon_large));
            assertTrue(shown(largeIcons));
            largeIcons.performClick();
            ShadowLooper.runUiThreadTasks();
            assertEquals(WidgetConfig.TileStyle.ICON_LARGE,
                    new Prefs(controller.get()).template().tileStyle);

            for (WidgetConfig.IconSet icons : WidgetConfig.IconSet.values()) {
                for (boolean car : new boolean[]{false, true}) {
                    for (int textScale : new int[]{75, 100, 160}) {
                        WidgetConfig config = new WidgetConfig();
                        config.tileStyle = WidgetConfig.TileStyle.ICON_LARGE;
                        config.iconSet = icons;
                        config.headerCar = car;
                        config.headerFuelBar = true;
                        config.headerTextScalePercent = textScale;
                        config.columns = 4;
                        config.functions.clear();
                        config.functions.addAll(java.util.Arrays.asList(
                                ClimateFunction.DRIVER_HEAT, ClimateFunction.WINDSHIELD_HEAT,
                                ClimateFunction.AUTO, ClimateFunction.SUNROOF));
                        WidgetGeometry.Plan plan = WidgetGeometry.plan(config, 900, 0, 2f, 29);
                        WidgetRenderer renderer = new WidgetRenderer(controller.get(), config,
                                DemoState.INSTANCE, CarModel.ATLAS, plan);
                        for (WidgetGeometry.Strip strip : plan.strips) {
                            android.graphics.Bitmap bitmap = renderer.render(strip);
                            assertNotNull(bitmap);
                            bitmap.recycle();
                        }
                    }
                }
            }
        } finally {
            close(controller);
        }
    }

    @Test
    public void tileLevelsShowsEmptyHintWhenNoMultiLevelTilesAreSelected() {
        Prefs prefs = new Prefs(RuntimeEnvironment.getApplication());
        WidgetConfig config = new WidgetConfig();
        config.functions.clear();
        config.functions.add(ClimateFunction.AC);
        prefs.setTemplate(config);
        ActivityController<MainActivity> controller = open();
        try {
            View root = root(controller);
            find(root, "Плитки").performClick();
            header(find(root, "Уровни плиток")).performClick();
            assertTrue(shown(find(root,
                    "На виджете нет плиток с несколькими уровнями — добавьте их в списке выше.")));
        } finally {
            close(controller);
        }
    }

    private static ActivityController<MainActivity> open() {
        return Robolectric.buildActivity(MainActivity.class).create().start().resume().visible();
    }

    private static void close(ActivityController<MainActivity> controller) {
        controller.pause().stop().destroy();
        ShadowLooper.runUiThreadTasks();
    }

    private static View root(ActivityController<MainActivity> controller) {
        return controller.get().findViewById(android.R.id.content);
    }

    /** The collapsible header is the grandparent of its title: header → title row → title. */
    private static View header(View title) {
        return (View) title.getParent().getParent();
    }

    private static View findByDescription(View view, String description) {
        CharSequence contentDescription = view.getContentDescription();
        if (contentDescription != null && description.contentEquals(contentDescription)) {
            return view;
        }
        if (view instanceof ViewGroup group) {
            for (int index = 0; index < group.getChildCount(); index++) {
                View match = findByDescription(group.getChildAt(index), description);
                if (match != null) {
                    return match;
                }
            }
        }
        return null;
    }

    private static View find(View view, String text) {
        if (view instanceof TextView label && text.contentEquals(label.getText())) {
            return view;
        }
        if (view instanceof ViewGroup group) {
            for (int index = 0; index < group.getChildCount(); index++) {
                View match = find(group.getChildAt(index), text);
                if (match != null) {
                    return match;
                }
            }
        }
        return null;
    }

    /** Visible on screen only if the view and every ancestor are VISIBLE. */
    private static boolean shown(View view) {
        if (view == null) {
            return false;
        }
        for (View current = view; current != null;
                current = current.getParent() instanceof View parent ? parent : null) {
            if (current.getVisibility() != View.VISIBLE) {
                return false;
            }
        }
        return true;
    }
}
