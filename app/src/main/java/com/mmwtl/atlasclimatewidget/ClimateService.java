package com.mmwtl.atlasclimatewidget;

import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.appwidget.AppWidgetManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ServiceInfo;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.widget.RemoteViews;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Keeps the GInputBridge subscription alive while widgets exist, executes widget controls and
 * redraws the widgets. The bridge answers with implicit broadcasts, which only a registered
 * receiver in a running process can get. With the experimental direct mode the car is read
 * through {@link Ecarx} instead, the bridge's own functions still going through the bridge,
 * except seat memory on head units with the newer seat-position API.
 */
public final class ClimateService extends Service {
    static final String ACTION_START = "com.mmwtl.atlasclimatewidget.START";
    static final String ACTION_REFRESH = "com.mmwtl.atlasclimatewidget.REFRESH";
    static final String ACTION_CONTROL = "com.mmwtl.atlasclimatewidget.CONTROL";
    static final String ACTION_RENDER = "com.mmwtl.atlasclimatewidget.RENDER";
    static final String EXTRA_PANEL_CONTROL = "panelControl";

    static final ClimateStore STORE = new ClimateStore();

    private static final String CHANNEL_ID = "climate_bridge";
    private static final int NOTIFICATION_ID = 17;
    private static final long POLL_INTERVAL_MS = 60_000L;
    /**
     * GInputBridge drops requests that arrive before it reaches the car, which takes a while
     * after boot, so the service asks again this often until the first answer.
     */
    private static final long POLL_RETRY_MS = 2_000L;
    /** How long after the service start a silent bridge is asked at the retry pace. */
    private static final long POLL_RETRY_WINDOW_MS = 3 * 60_000L;
    /**
     * The first answers may come while earlier requests were still being dropped, so the
     * whole watch list, subscriptions included, is requested once more after this delay.
     */
    private static final long REPOLL_AFTER_CONNECT_MS = 1_500L;
    private static final long RENDER_DELAY_MS = 120L;
    /**
     * Every push replaces the touch cells in the host and cancels a tap in progress. The first
     * answers after connecting trickle in for a few seconds, so meanwhile the widget waits for a
     * longer pause before it is drawn, and never longer than RENDER_MAX_DELAY_MS overall.
     */
    private static final long LOAD_WINDOW_MS = 4_000L;
    private static final long LOAD_RENDER_DELAY_MS = 400L;
    private static final long RENDER_MAX_DELAY_MS = 1_000L;
    private static final long CONFIRM_FIRST_MS = 800L;
    private static final long CONFIRM_SECOND_MS = 2_500L;
    /**
     * The car confirms a set in 300–450 ms and silently drops another set of the same property
     * that follows within about that time, even right after the confirmation. Later taps wait
     * and only the last value is sent.
     */
    private static final long SET_SPACING_MS = 700L;
    /**
     * A moving roof glass, tailgate or mirror is read once more this long after its last
     * reported change: a quick run of changes may end with an earlier value, the final one lost.
     */
    private static final long MOVE_SETTLE_MS = 1_500L;
    /** An unconfirmed set is sent once more after this delay. */
    private static final long SET_RETRY_MS = 1_000L;
    /** The settings screen keeps the service alive for its preview without widgets. */
    private static final long PREVIEW_KEEP_ALIVE_MS = 10 * 60_000L;

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static volatile Runnable stateListener;
    private static volatile boolean running;
    /** Content last pushed to each widget, see {@link #update}. */
    private static final Map<Integer, Frame> FRAMES = new HashMap<>();
    /** Widget id and strip key of the bar under an open scrubber. */
    record ScrubbedBar(int widgetId, String strip, boolean showPassenger) {}

    private static volatile ScrubbedBar scrubbedBar;
    private static volatile boolean directActive;
    private static volatile boolean firstPushLogged;
    private static volatile Panel panel;
    private static volatile Panel overlay;
    private ClimateOverlay homeOverlay;
    /** Main-thread sequence shared by successive panel instances. */
    private static long nextPanelControl;

    private record Panel(PanelHost host, WidgetViews.Size size) {}

    record PanelFrame(RemoteViews views, WidgetConfig config, CarModel model,
            WidgetGeometry.Plan plan, boolean auto, long appliedControl) {}

    /** The climate window, which applies the views drawn here on the main thread. */
    interface PanelHost {
        void show(PanelFrame frame);
    }

    private HandlerThread workerThread;
    private Handler worker;
    private Prefs prefs;
    private volatile long keepAliveUntil;
    private long startedAt;
    private boolean polling;
    private boolean receiverRegistered;
    private boolean lastConnected;
    /** Last panel selection processed on the worker thread. */
    private long appliedPanelControl;
    /** Worker-thread only: the end of the load window and when the pending render was asked. */
    private long loadingUntil;
    private long renderAskedAt;
    /** Night mode the widgets were last drawn in, see onConfigurationChanged. */
    private boolean lastNight;
    /** Worker-thread only: the current link and whether it was chosen for the direct mode. */
    private CarLink link;
    private boolean linkForDirect;
    /** Worker-thread only: the last set, sent or retried, and the set waiting for it. */
    private final Map<String, Sent> lastSets = new HashMap<>();
    private final Map<String, ClimateCommands.Command> queued = new HashMap<>();
    /** Worker-thread only: the last poll's watch list and the pending rereads of moving parts. */
    private WatchList watching;
    private final Map<String, Runnable> settles = new HashMap<>();

    private final Runnable pollTask = new Runnable() {
        @Override
        public void run() {
            poll();
            // A direct read answers during the poll and may already have rescheduled it.
            if (!worker.hasCallbacks(this)) {
                worker.postDelayed(this, nextPollDelay());
            }
        }
    };

    private final Runnable renderTask = () -> renderWidgets(false);

    private final BroadcastReceiver bridgeReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            onBridgeResult(intent);
        }
    };

    static void start(Context context, String action) {
        start(context, new Intent(context, ClimateService.class).setAction(action));
    }

    static long sendPanelControl(Context context, String control) {
        long id = ++nextPanelControl;
        Intent intent = WidgetViews.controlServiceIntent(context, control)
                .putExtra(EXTRA_PANEL_CONTROL, id);
        return start(context, intent) ? id : 0;
    }

    private static boolean start(Context context, Intent intent) {
        try {
            context.startForegroundService(intent);
            return true;
        } catch (RuntimeException error) {
            AppLog.warn("Cannot start climate service", error);
            return false;
        }
    }

    /** Marks a bar as covered by the scrubber, or clears it with a null key, and redraws. */
    static void setScrubbed(Context context, ScrubbedBar bar) {
        scrubbedBar = bar;
        start(context, ACTION_RENDER);
    }

    static boolean isRunning() {
        return running;
    }

    /** Whether the car is read through the ECarX API rather than GInputBridge. */
    static boolean isDirect() {
        return directActive;
    }

    /** Called on the main thread after every state change while the listener is set. */
    static void setStateListener(Runnable listener) {
        stateListener = listener;
    }

    /**
     * Attaches the open climate window, or detaches its host when size is null. While attached the
     * service keeps running, watches the window's functions and draws it with the widgets.
     */
    static void setPanel(Context context, PanelHost host, WidgetViews.Size size) {
        setSurface(Prefs.PANEL_ID, host, size);
        if (size != null) {
            start(context, ACTION_REFRESH);
        }
    }

    void setOverlay(PanelHost host, WidgetViews.Size size) {
        setSurface(Prefs.OVERLAY_ID, host, size);
        if (size != null) {
            worker.post(() -> {
                renderWidgets(true);
                poll();
            });
        }
    }

    void updateNotification() {
        startInForeground();
    }

    private static void setSurface(int id, PanelHost host, WidgetViews.Size size) {
        synchronized (FRAMES) {
            Panel current = surface(id);
            if (size == null && (current == null || current.host != host)) {
                return;
            }
            Panel next = size == null ? null : new Panel(host, size);
            if (id == Prefs.PANEL_ID) {
                panel = next;
            } else {
                overlay = next;
            }
            FRAMES.remove(id);
        }
    }

    private static Panel surface(int id) {
        return id == Prefs.PANEL_ID ? panel : overlay;
    }

    /** Draws the climate window; {@code null} after a failure. */
    static PanelFrame buildPanel(Context context, Prefs prefs, ClimateState state,
            WidgetViews.Size size, List<Bitmap> rendered, long appliedControl) {
        return buildSurface(context, prefs, Prefs.PANEL_ID, state, size, rendered, appliedControl);
    }

    /** Draws the HOME overlay; {@code null} after a failure. */
    static PanelFrame buildOverlay(Context context, Prefs prefs, ClimateState state,
            WidgetViews.Size size, List<Bitmap> rendered, long appliedControl) {
        return buildSurface(context, prefs, Prefs.OVERLAY_ID, state, size, rendered, appliedControl);
    }

    private static PanelFrame buildSurface(Context context, Prefs prefs, int id, ClimateState state,
            WidgetViews.Size size, List<Bitmap> rendered, long appliedControl) {
        try {
            WidgetConfig config = prefs.widget(id).forClimate(state);
            CarModel model = prefs.carModel();
            WidgetGeometry.Plan plan = WidgetGeometry.plan(config, size.widthPx, size.heightPx,
                    context.getResources().getDisplayMetrics().density,
                    ClimateCommands.tempRange(state).steps());
            boolean auto = ClimateCommands.fanState(state).auto;
            return new PanelFrame(WidgetViews.buildPanel(context, config, state, model, plan,
                    auto, rendered), config, model, plan, auto, appliedControl);
        } catch (RuntimeException error) {
            AppLog.warn("Climate window render failed", error);
            return null;
        }
    }

    static int[] widgetIds(Context context) {
        try {
            return AppWidgetManager.getInstance(context).getAppWidgetIds(
                    new ComponentName(context, ClimateWidgetProvider.class));
        } catch (RuntimeException error) {
            return new int[0];
        }
    }

    static WidgetViews.Size widgetSize(Context context, int widgetId) {
        float density = context.getResources().getDisplayMetrics().density;
        Bundle options = AppWidgetManager.getInstance(context).getAppWidgetOptions(widgetId);
        int widthDp = options == null ? 0
                : options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0);
        int heightDp = options == null ? 0
                : options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0);
        if (widthDp <= 0) {
            widthDp = WidgetGeometry.DEFAULT_WIDTH_DP;
        }
        // Hosts report the content area, already without the default widget padding.
        return new WidgetViews.Size(Math.round(widthDp * density),
                Math.round(Math.max(0, heightDp) * density));
    }

    @Override
    public void onCreate() {
        super.onCreate();
        running = true;
        startedAt = SystemClock.elapsedRealtime();
        prefs = new Prefs(this);
        LauncherThemeSync.pull(this);
        lastNight = WidgetTheme.of(WidgetTheme.themed(this)).night;
        startInForeground();
        workerThread = new HandlerThread("climate-bridge");
        workerThread.start();
        worker = new Handler(workerThread.getLooper());
        registerBridgeReceiver();
        homeOverlay = new ClimateOverlay(this, prefs);
        AppLog.startup("service created");
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        startInForeground();
        String action = intent == null ? null : intent.getAction();
        if (ACTION_START.equals(action)) {
            keepAliveUntil = SystemClock.elapsedRealtime() + PREVIEW_KEEP_ALIVE_MS;
        }
        homeOverlay.syncMode();
        boolean firstPoll = !polling;
        if (firstPoll) {
            // The first poll decides whether to stop, so it runs after keepAliveUntil is set.
            polling = true;
            worker.post(pollTask);
        }
        if (ACTION_CONTROL.equals(action)) {
            Uri data = intent.getData();
            long panelControl = intent.getLongExtra(EXTRA_PANEL_CONTROL, 0);
            worker.post(() -> {
                handleControl(data);
                appliedPanelControl = Math.max(appliedPanelControl, panelControl);
                renderWidgets(false);
            });
        } else if (ACTION_RENDER.equals(action)) {
            worker.post(renderTask);
        } else if (ACTION_REFRESH.equals(action) || ACTION_START.equals(action)) {
            worker.post(() -> {
                // The poll just posted already asks for everything.
                if (!firstPoll) {
                    poll();
                }
                renderWidgets(true);
            });
        }
        return START_STICKY;
    }

    /**
     * OneOS switches the night mode with the headlights. The host recreates the widget views
     * then, but the strips are bitmaps drawn here, so they are drawn again in the new theme.
     * A theme fixed in the settings ignores the switch.
     */
    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        homeOverlay.onConfigurationChanged();
        boolean night = WidgetTheme.of(WidgetTheme.themed(this)).night;
        if (night != lastNight && worker != null) {
            lastNight = night;
            AppLog.info("Night mode " + (night ? "on" : "off"));
            worker.post(() -> renderWidgets(true));
        }
    }

    @Override
    public void onDestroy() {
        running = false;
        homeOverlay.destroy();
        if (receiverRegistered) {
            try {
                unregisterReceiver(bridgeReceiver);
            } catch (IllegalArgumentException ignored) {
                // Already detached during process teardown.
            }
            receiverRegistered = false;
        }
        if (worker != null) {
            worker.removeCallbacksAndMessages(null);
            worker.post(() -> {
                if (link != null) {
                    link.close();
                }
            });
        }
        if (workerThread != null) {
            workerThread.quitSafely();
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    // ---- bridge ------------------------------------------------------------------------------

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    private void registerBridgeReceiver() {
        IntentFilter filter = new IntentFilter();
        filter.addAction(Gib.PROPERTY_INT_RESULT);
        filter.addAction(Gib.PROPERTY_INT_CHANGED);
        filter.addAction(Gib.PROPERTY_FLOAT_RESULT);
        filter.addAction(Gib.PROPERTY_FLOAT_CHANGED);
        filter.addAction(Gib.SENSOR_FLOAT_RESULT);
        filter.addAction(Gib.SENSOR_FLOAT_CHANGED);
        try {
            if (Build.VERSION.SDK_INT >= 33) {
                registerReceiver(bridgeReceiver, filter, null, worker,
                        Context.RECEIVER_EXPORTED);
            } else {
                registerReceiver(bridgeReceiver, filter, null, worker);
            }
            receiverRegistered = true;
        } catch (RuntimeException error) {
            AppLog.warn("Cannot register GInputBridge receiver", error);
        }
    }

    private void onBridgeResult(Intent intent) {
        String action = intent.getAction();
        if (action == null) {
            return;
        }
        Integer id = Gib.parseInt(Gib.extra(intent, Gib.EXTRA_ID));
        String rawValue = Gib.extra(intent, Gib.EXTRA_VALUE);
        if (id == null) {
            return;
        }
        if (AppLog.debugEnabled()) {
            AppLog.debug("<- " + action.substring(action.lastIndexOf('.') + 1) + " id=" + id
                    + " area=" + Gib.extra(intent, Gib.EXTRA_AREA) + " value=" + rawValue);
        }
        if (link != null && link.isDirect()) {
            // The bridge may still serve subscriptions made before the switch.
            return;
        }
        Float value = Gib.parseFloat(rawValue);
        if (value == null) {
            return;
        }
        if (action.equals(Gib.SENSOR_FLOAT_RESULT) || action.equals(Gib.SENSOR_FLOAT_CHANGED)) {
            onSensor(id, value);
            return;
        }
        Integer area = Gib.parseInt(Gib.extra(intent, Gib.EXTRA_AREA));
        boolean floatAction = action.equals(Gib.PROPERTY_FLOAT_RESULT)
                || action.equals(Gib.PROPERTY_FLOAT_CHANGED);
        // Integer ids exceed float precision, so parse them as integers.
        double parsed = floatAction ? value : integerValue(rawValue, value);
        onProperty(id, area == null ? Gib.AREA_GLOBAL : area, parsed);
    }

    private final CarLink.Sink sink = new CarLink.Sink() {
        @Override
        public void onProperty(int id, int area, double value) {
            ClimateService.this.onProperty(id, area, value);
        }

        @Override
        public void onSensor(int id, float value) {
            ClimateService.this.onSensor(id, value);
        }
    };

    private void onSensor(int id, float value) {
        if (id != Hvac.SENSOR_TEMPERATURE_INDOOR && id != Hvac.SENSOR_TEMPERATURE_AMBIENT
                && id != Hvac.SENSOR_FUEL_PERCENTAGE && id != Hvac.SENSOR_RANGE_FUEL) {
            return;
        }
        long now = SystemClock.elapsedRealtime();
        onAnswer(now);
        Double before = shownSensor(id, STORE.snapshot(now).sensor(id));
        STORE.putSensor(id, value, now);
        rendered(!Objects.equals(before, shownSensor(id, STORE.snapshot(now).sensor(id))));
    }

    private void onProperty(int id, int zone, double value) {
        long now = SystemClock.elapsedRealtime();
        onAnswer(now);
        Double before = STORE.snapshot(now).property(id, zone);
        Double reported = STORE.reported(id, zone);
        STORE.putProperty(id, zone, value, now);
        boolean changed = !Objects.equals(before, STORE.snapshot(now).property(id, zone));
        Sent sent = lastSets.get(ClimateStore.propertyKey(id, zone));
        if (sent != null && sent.command.value == value) {
            sent.confirmed = true;
        }
        // The shown value may be a pending one, so the car's own values decide.
        if (Hvac.movesPart(id) && !Objects.equals(reported, STORE.reported(id, zone))) {
            settle(id, zone);
        }
        rendered(changed);
    }

    /** Rereads a moving part once its changes stop; an unchanged answer ends the rereads. */
    private void settle(int id, int zone) {
        WatchList.Key key = watching == null ? null : watching.find(id, zone);
        if (key == null) {
            return;
        }
        String name = ClimateStore.propertyKey(id, zone);
        Runnable previous = settles.remove(name);
        if (previous != null) {
            worker.removeCallbacks(previous);
        }
        Runnable reread = () -> {
            settles.remove(name);
            request(id, zone, key.isFloat);
        };
        settles.put(name, reread);
        worker.postDelayed(reread, MOVE_SETTLE_MS);
    }

    private void onAnswer(long now) {
        if (STORE.snapshot(now).isConnected()) {
            return;
        }
        loadingUntil = now + LOAD_WINDOW_MS;
        // The bridge drops requests until it reaches the car; direct reads are not dropped.
        if (!link().isDirect()) {
            worker.removeCallbacks(pollTask);
            worker.postDelayed(pollTask, REPOLL_AFTER_CONNECT_MS);
        }
    }

    private void rendered(boolean changed) {
        // The bridge repeats unchanged values and the cabin sensor reports tenths several times
        // a second; drawing every strip for each of them costs a steady few percent of CPU.
        if (changed || !lastConnected) {
            scheduleRender();
        }
    }

    /** The sensor value as the widget shows it: temperatures and range in whole units. */
    private static Double shownSensor(int id, Double value) {
        if (value == null || id == Hvac.SENSOR_FUEL_PERCENTAGE) {
            return value;
        }
        if (id == Hvac.SENSOR_RANGE_FUEL) {
            return Math.floor(value);
        }
        return (double) Math.round(value);
    }

    private static double integerValue(String raw, float fallback) {
        Integer exact = Gib.parseInt(raw);
        return exact == null ? fallback : exact;
    }

    private void poll() {
        if (shouldStop()) {
            stopSelf();
            return;
        }
        CarLink link = link();
        WatchList watch = WatchList.of(configs(), prefs.carModel());
        watching = watch;
        if (link.isDirect()) {
            pollDirect(link, watch);
            return;
        }
        for (WatchList.Key key : watch.properties) {
            link.listenProperty(key.id, key.area, key.isFloat);
            request(key.id, key.area, key.isFloat);
        }
        for (Integer sensor : watch.sensors) {
            link.listenSensor(sensor);
            link.requestSensor(sensor);
        }
        scheduleRender();
    }

    /**
     * Direct reads answer at once on this thread, so the widget is drawn right after them;
     * the watchers follow one per message, letting renders and controls in between.
     */
    private void pollDirect(CarLink link, WatchList watch) {
        long started = SystemClock.elapsedRealtime();
        boolean first = !firstPushLogged;
        for (WatchList.Key key : watch.properties) {
            link.requestProperty(key.id, key.area, key.isFloat);
        }
        for (Integer sensor : watch.sensors) {
            link.requestSensor(sensor);
        }
        if (first) {
            AppLog.startup(watch.properties.size() + watch.sensors.size() + " direct reads in "
                    + (SystemClock.elapsedRealtime() - started) + " ms");
        }
        renderWidgets(false);
        for (WatchList.Key key : watch.properties) {
            worker.post(() -> {
                if (this.link == link) {
                    link.listenProperty(key.id, key.area, key.isFloat);
                }
            });
        }
        for (Integer sensor : watch.sensors) {
            worker.post(() -> {
                if (this.link == link) {
                    link.listenSensor(sensor);
                }
            });
        }
        if (first) {
            worker.post(() -> AppLog.startup("direct watchers registered"));
        }
    }

    /** The link the settings ask for; without the ECarX API the direct mode uses the bridge. */
    private CarLink link() {
        boolean direct = prefs.directCar();
        if (link != null && linkForDirect == direct) {
            return link;
        }
        if (link != null) {
            link.close();
            // Values of the other link must not pass for this one's answers.
            STORE.clear();
            lastSets.clear();
            queued.clear();
        }
        long started = SystemClock.elapsedRealtime();
        CarLink next = direct ? Ecarx.connect(this, worker, sink) : null;
        if (next != null) {
            AppLog.startup("ECarX link in " + (SystemClock.elapsedRealtime() - started) + " ms");
        }
        if (direct && next == null) {
            AppLog.warn("Direct mode without the ECarX API, using GInputBridge", null);
        }
        AppLog.info("Car link: " + (next != null ? "ECarX" : "GInputBridge"));
        link = next != null ? next : CarLink.bridge(this);
        linkForDirect = direct;
        directActive = link.isDirect();
        return link;
    }

    private long nextPollDelay() {
        long now = SystemClock.elapsedRealtime();
        boolean retry = !STORE.snapshot(now).isConnected()
                && now - startedAt < POLL_RETRY_WINDOW_MS;
        return retry ? POLL_RETRY_MS : POLL_INTERVAL_MS;
    }

    private void request(int id, int area, boolean isFloat) {
        link().requestProperty(id, area, isFloat);
    }

    private boolean shouldStop() {
        boolean overlayWanted = !prefs.isWidgetMode() && prefs.overlayEnabled();
        return !overlayWanted && widgetIds(this).length == 0 && panel == null
                && SystemClock.elapsedRealtime() > keepAliveUntil;
    }

    private List<WidgetConfig> configs() {
        List<WidgetConfig> configs = new ArrayList<>();
        boolean settingsOpen = SystemClock.elapsedRealtime() <= keepAliveUntil;
        if (prefs.isWidgetMode()) {
            for (int id : widgetIds(this)) {
                configs.add(prefs.widget(id));
            }
        } else if (prefs.overlayEnabled() || overlay != null || settingsOpen) {
            configs.add(prefs.widget(Prefs.OVERLAY_ID));
        }
        if (settingsOpen) {
            configs.add(prefs.template());
        }
        if (settingsOpen || panel != null) {
            configs.add(prefs.widget(Prefs.PANEL_ID));
        }
        return configs;
    }

    // ---- controls ----------------------------------------------------------------------------

    private void handleControl(Uri data) {
        if (data == null || !WidgetViews.CONTROL_SCHEME.equals(data.getScheme())) {
            return;
        }
        AppLog.info("Control " + data.getPath());
        List<String> parts = data.getPathSegments();
        if (parts.isEmpty()) {
            return;
        }
        long now = SystemClock.elapsedRealtime();
        ClimateState state = STORE.snapshot(now);
        CarModel model = prefs.carModel();
        List<ClimateCommands.Command> commands;
        try {
            commands = commands(parts, state, model);
        } catch (RuntimeException error) {
            AppLog.warn("Ignoring malformed control " + data, error);
            return;
        }
        long delay = 0L;
        for (ClimateCommands.Command command : commands) {
            delay += command.delayMs;
            if (delay == 0L) {
                execute(command, now);
                continue;
            }
            if (command.isOptimistic()) {
                // The widget shows the whole press at once, not step by step.
                STORE.setPending(command.id, command.area, command.value, now);
            }
            worker.postDelayed(() -> execute(command, SystemClock.elapsedRealtime()), delay);
        }
    }

    private List<ClimateCommands.Command> commands(List<String> parts, ClimateState state,
            CarModel model) {
        String type = parts.get(0);
        switch (type) {
            case "fn": {
                ClimateFunction function = ClimateFunction.fromName(parts.get(1));
                if (function == null) {
                    return new ArrayList<>();
                }
                int[] levels = parts.size() > 2
                        ? ClimateCommands.parseLevels(function, parts.get(2)) : null;
                return ClimateCommands.press(function, state, model, prefs.levelsFromMax(), levels);
            }
            case "fnoff": {
                ClimateFunction function = ClimateFunction.fromName(parts.get(1));
                if (function == null) {
                    return new ArrayList<>();
                }
                return ClimateCommands.switchOff(function, state, model);
            }
            case "preset": {
                WidgetConfig config = new WidgetConfig();
                config.readPreset(parts.get(1));
                return ClimateCommands.togglePreset(config, state, model);
            }
            case "off": {
                List<ClimateFunction> targets = new ArrayList<>();
                for (String name : parts.get(1).split(",")) {
                    ClimateFunction function = ClimateFunction.fromName(name);
                    if (function != null) {
                        targets.add(function);
                    }
                }
                return ClimateCommands.switchOff(targets, state, model);
            }
            case "temp": {
                int zone = Integer.parseInt(parts.get(1));
                int step = Integer.parseInt(parts.get(2));
                float value = ClimateCommands.tempRange(state).valueAt(step);
                return ClimateCommands.setTemperature(state, zone, value);
            }
            case "tempstep":
                return ClimateCommands.stepTemperature(state, Integer.parseInt(parts.get(1)),
                        Integer.parseInt(parts.get(2)), prefs.temperatureStep());
            case "fan":
                return ClimateCommands.setFan(state, Integer.parseInt(parts.get(1)));
            case "fanpreset":
                return ClimateCommands.setFanPreset(state, Integer.parseInt(parts.get(1)),
                        prefs.fanPresetCount());
            case "fanstep":
                return ClimateCommands.stepFan(state,
                        link().fanBlower(model != CarModel.ATLAS), Integer.parseInt(parts.get(1)),
                        prefs.fanPresetCount());
            default:
                return new ArrayList<>();
        }
    }

    private void execute(ClimateCommands.Command command, long now) {
        if (command.type == ClimateCommands.Command.Type.CAR_FUNCTION) {
            if (ClimateFunction.SEAT_SETTINGS2.carFunction.equals(command.function)) {
                try {
                    startActivity(new Intent("com.geely.seatsettings2.action.OPEN")
                            .setPackage("com.geely.seatsettings2")
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                } catch (ActivityNotFoundException | SecurityException error) {
                    AppLog.warn("Cannot open SeatSettings2", error);
                    MAIN.post(() -> android.widget.Toast.makeText(this,
                            R.string.seat_settings2_unavailable, android.widget.Toast.LENGTH_SHORT)
                            .show());
                }
            } else if (!link().carFunction(command.function)) {
                Gib.carFunction(this, command.function);
            }
            return;
        }
        if (!command.isOptimistic()) {
            Integer speed = ClimateCommands.nudgedFanSpeed(STORE.snapshot(now), command);
            if (speed != null) {
                // The preview counts from the shown speed, so quick nudges add up on screen too.
                STORE.setPending(Hvac.FAN_SPEED, Hvac.ZONE_ROW_1_ALL, speed, now);
            }
            // Blower nudges add up, so none of them may be replaced by a later one.
            send(command, now);
            return;
        }
        STORE.setPending(command.id, command.area, command.value, now);
        String key = ClimateStore.propertyKey(command.id, command.area);
        if (queued.containsKey(key) || isSpacing(key, now)) {
            queued.put(key, command);
            worker.postDelayed(() -> sendQueued(key), SET_SPACING_MS);
            return;
        }
        send(command, now);
    }

    private void send(ClimateCommands.Command command, long now) {
        if (command.type == ClimateCommands.Command.Type.FLOAT) {
            link().setFloat(command.id, command.area, (float) command.value);
        } else {
            link().setInt(command.id, command.area, (int) command.value);
        }
        if (command.isOptimistic()) {
            // Restart the optimistic window: a queued value leaves later than it was chosen.
            STORE.setPending(command.id, command.area, command.value, now);
            String key = ClimateStore.propertyKey(command.id, command.area);
            Sent previous = lastSets.get(key);
            boolean retry = previous != null && previous.command == command;
            Sent sent = new Sent(command, now);
            lastSets.put(key, sent);
            // A moving roof, tailgate or mirror reports values short of its target, and the same
            // target sent again while it moves may stop it.
            if (!retry && !Hvac.movesPart(command.id)) {
                worker.postDelayed(() -> retry(key, sent), SET_RETRY_MS);
            }
        }
        boolean isFloat = command.type == ClimateCommands.Command.Type.FLOAT;
        int id = command.id == ClimateCommands.FAN_BLOWER ? Hvac.FAN_SPEED : command.id;
        Runnable confirm = () -> {
            request(id, command.area, isFloat);
            if (ClimateStore.hasGlobalFallback(id, command.area)) {
                request(id, Gib.AREA_GLOBAL, isFloat);
            }
        };
        worker.postDelayed(confirm, CONFIRM_FIRST_MS);
        worker.postDelayed(confirm, CONFIRM_SECOND_MS);
        // An unconfirmed optimistic value must disappear when it expires, not at the next poll.
        worker.postDelayed(this::scheduleRender, ClimateStore.PENDING_TIMEOUT_MS + 50L);
    }

    private boolean isSpacing(String key, long now) {
        Sent sent = lastSets.get(key);
        return sent != null && now - sent.at < SET_SPACING_MS;
    }

    private void sendQueued(String key) {
        long now = SystemClock.elapsedRealtime();
        if (!queued.containsKey(key) || isSpacing(key, now)) {
            return;
        }
        send(queued.remove(key), now);
    }

    /** Sends a set the car has not confirmed once more, unless a newer one replaced it. */
    private void retry(String key, Sent sent) {
        if (lastSets.get(key) != sent || sent.confirmed || queued.containsKey(key)) {
            return;
        }
        AppLog.info("Resending unconfirmed " + key);
        send(sent.command, SystemClock.elapsedRealtime());
    }

    // ---- rendering ---------------------------------------------------------------------------

    private void scheduleRender() {
        long now = SystemClock.elapsedRealtime();
        if (!worker.hasCallbacks(renderTask)) {
            renderAskedAt = now;
        }
        long quiet = now < loadingUntil ? LOAD_RENDER_DELAY_MS : RENDER_DELAY_MS;
        long delay = Math.min(quiet, renderAskedAt + RENDER_MAX_DELAY_MS - now);
        worker.removeCallbacks(renderTask);
        worker.postDelayed(renderTask, Math.max(0L, delay));
    }

    /** @param force push even unchanged content, as after a settings change */
    private void renderWidgets(boolean force) {
        worker.removeCallbacks(renderTask);
        ClimateState state = STORE.snapshot(SystemClock.elapsedRealtime());
        AppWidgetManager manager = AppWidgetManager.getInstance(this);
        for (int widgetId : widgetIds(this)) {
            update(this, manager, prefs, state, widgetId, force);
        }
        renderSurface(Prefs.PANEL_ID, state, force);
        renderSurface(Prefs.OVERLAY_ID, state, force);
        if (state.isConnected() != lastConnected) {
            lastConnected = state.isConnected();
            startInForeground();
        }
        Runnable listener = stateListener;
        if (listener != null) {
            MAIN.post(listener);
        }
    }

    static void update(Context context, AppWidgetManager manager, Prefs prefs,
            ClimateState state, int widgetId) {
        update(context, manager, prefs, state, widgetId, true);
    }

    /**
     * Draws the open climate window like a widget. Unchanged content is skipped for the same
     * reason as there: replacing the views cancels a tap in progress.
     */
    private void renderSurface(int id, ClimateState state, boolean force) {
        Panel open = surface(id);
        if (open == null) {
            return;
        }
        WidgetViews.Size size = open.size;
        Context context = WidgetTheme.themed(this);
        List<Bitmap> bitmaps = new ArrayList<>();
        PanelFrame rendered = buildSurface(context, prefs, id, state, size, bitmaps, appliedPanelControl);
        if (rendered == null) {
            return;
        }
        WidgetTheme activeTheme = WidgetTheme.of(context);
        int opacity = LauncherThemeSync.resolveOpacity(context, prefs, rendered.config, activeTheme.night);
        String key = rendered.config.toJson() + "|" + activeTheme.theme.id + "|" + activeTheme.night
                + "|" + opacity + "|" + size.widthPx + "x" + size.heightPx + "|" + rendered.auto
                + "|" + rendered.appliedControl;
        Frame frame = new Frame(key, bitmaps);
        synchronized (FRAMES) {
            if (surface(id) != open || (!force && frame.sameAs(FRAMES.get(id)))) {
                return;
            }
            FRAMES.put(id, frame);
        }
        MAIN.post(() -> {
            // The window may have closed or been replaced meanwhile.
            if (surface(id) == open) {
                open.host.show(rendered);
            }
        });
    }

    /**
     * Pushes the widget's views unless they match the last push. The cabin sensor reports
     * tenths several times a second while the widget shows whole degrees, and every push
     * replaces the touch cells in the host, which cancels a tap in progress.
     */
    static void update(Context context, AppWidgetManager manager, Prefs prefs,
            ClimateState state, int widgetId, boolean force) {
        context = WidgetTheme.themed(context);
        if (!prefs.isWidgetMode()) {
            synchronized (FRAMES) {
                if (force || FRAMES.containsKey(widgetId)) {
                    manager.updateAppWidget(widgetId, WidgetViews.inactive(context));
                    FRAMES.remove(widgetId);
                }
            }
            return;
        }
        ScrubbedBar bar = scrubbedBar;
        boolean scrubbing = bar != null && bar.widgetId == widgetId;
        WidgetConfig saved = prefs.widget(widgetId);
        WidgetConfig config = scrubbing ? saved.forTemperatureZones(bar.showPassenger)
                : saved.forClimate(state);
        WidgetViews.Size size = widgetSize(context, widgetId);
        String scrubbed = scrubbing ? bar.strip : null;
        WidgetTheme activeTheme = WidgetTheme.of(context);
        int opacity = LauncherThemeSync.resolveOpacity(context, prefs, config, activeTheme.night);
        String key = config.toJson() + "|" + activeTheme.theme.id + "|" + activeTheme.night
                + "|" + opacity + "|" + size.widthPx + "x" + size.heightPx + "|" + scrubbed;
        float quality = 1f;
        for (int attempt = 0; attempt < 3; attempt++) {
            try {
                List<Bitmap> bitmaps = new ArrayList<>();
                RemoteViews views = WidgetViews.build(context, widgetId, config, state,
                        prefs.carModel(), size, true, quality, scrubbed, bitmaps);
                Frame frame = new Frame(key, bitmaps);
                synchronized (FRAMES) {
                    if (!force && frame.sameAs(FRAMES.get(widgetId))) {
                        return;
                    }
                }
                if (AppLog.debugEnabled()) {
                    AppLog.debug("push widget " + widgetId + (force ? " (forced)" : ""));
                }
                manager.updateAppWidget(widgetId, views);
                if (!firstPushLogged) {
                    firstPushLogged = true;
                    AppLog.startup("first widget push, " + (state.isConnected()
                            ? "with car values" : "without car values"));
                }
                synchronized (FRAMES) {
                    FRAMES.put(widgetId, frame);
                }
                return;
            } catch (RuntimeException error) {
                AppLog.warn("Widget " + widgetId + " update failed at quality " + quality, error);
                quality *= 0.6f;
            }
        }
    }

    static void forget(int widgetId) {
        synchronized (FRAMES) {
            FRAMES.remove(widgetId);
        }
    }

    private static final class Frame {
        final String key;
        final List<Bitmap> bitmaps;

        Frame(String key, List<Bitmap> bitmaps) {
            this.key = key;
            this.bitmaps = bitmaps;
        }

        boolean sameAs(Frame other) {
            if (other == null || !key.equals(other.key)
                    || bitmaps.size() != other.bitmaps.size()) {
                return false;
            }
            for (int index = 0; index < bitmaps.size(); index++) {
                if (!bitmaps.get(index).sameAs(other.bitmaps.get(index))) {
                    return false;
                }
            }
            return true;
        }
    }

    private static final class Sent {
        final ClimateCommands.Command command;
        final long at;
        boolean confirmed;

        Sent(ClimateCommands.Command command, long at) {
            this.command = command;
            this.at = at;
        }
    }

    // ---- notification ------------------------------------------------------------------------

    private void startInForeground() {
        NotificationManager manager = getSystemService(NotificationManager.class);
        if (manager != null && manager.getNotificationChannel(CHANNEL_ID) == null) {
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                    getString(R.string.notification_channel), NotificationManager.IMPORTANCE_MIN);
            channel.setShowBadge(false);
            manager.createNotificationChannel(channel);
        }
        PendingIntent open = PendingIntent.getActivity(this, 0,
                new Intent(this, MainActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        boolean connected = STORE.snapshot(SystemClock.elapsedRealtime()).isConnected();
        boolean overlayActive = prefs != null && !prefs.isWidgetMode() && prefs.overlayEnabled();
        int textRes;
        if (overlayActive && !ClimateOverlay.hasPermissions(this)) {
            textRes = R.string.notification_overlay_permissions;
        } else if (connected) {
            textRes = overlayActive ? R.string.notification_overlay_connected
                    : R.string.notification_connected;
        } else {
            textRes = directActive ? R.string.notification_waiting_direct
                    : R.string.notification_waiting;
        }
        Notification notification = new Notification.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(getString(R.string.app_name))
                .setContentText(getString(textRes))
                .setContentIntent(open)
                .setOngoing(true)
                .setShowWhen(false)
                .build();
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(NOTIFICATION_ID, notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            } else {
                startForeground(NOTIFICATION_ID, notification);
            }
        } catch (RuntimeException error) {
            AppLog.warn("Cannot enter foreground", error);
        }
    }
}
