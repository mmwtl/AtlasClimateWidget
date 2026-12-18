package com.mmwtl.atlasclimatewidget;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;

/**
 * The climate window: a large climate panel over whatever app is open, meant for a steering
 * wheel button (GInputBridge «Запуск ярлыка» → «Окно климата», see {@link PanelShortcutActivity}).
 *
 * <p>The window is a widget with its own layout ({@link Prefs#PANEL_ID}): the service draws it
 * with the same {@link WidgetViews}. This activity handles bar drags in place and keeps the
 * released value visible until the service has processed the selection; a long press on an
 * option switches it off directly. While focused it also listens for steering wheel keys from
 * OneOS. Another start while the window is open closes it, so one button toggles it. The window
 * closes on Back, on a tap outside, when another app comes up and after inactivity.
 */
public final class ClimatePanelActivity extends Activity {
    /** Public action for launchers and key mappers; the shortcut starts the same component. */
    static final String ACTION_SHOW = "com.mmwtl.atlasclimatewidget.action.CLIMATE_WINDOW";
    /** The window never covers the whole height, so a tap outside can still close it. */
    private static final float MAX_HEIGHT_SHARE = 0.9f;
    /** Repeat interval while holding a steering arrow, matching FX11's accelerating hold. */
    private static final long HOLD_INITIAL_MS = 400L;
    private static final long HOLD_MIN_MS = 180L;
    private static final float HOLD_FACTOR = 0.8f;
    /** Keep-alive lease for GInputBridge's temporary media-control lock while steering is active. */
    static final int MEDIA_LOCK_DURATION_SEC = 4;
    static final long MEDIA_LOCK_REFRESH_MS = 2000L;
    static final int MEDIA_LOCK_RELEASE_SEC = 1;

    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable idleClose = this::finish;
    private final ClimateService.PanelHost host = this::show;
    private InteractiveClimateView content;
    private Prefs prefs;
    private WidgetViews.Size renderSize;
    private boolean resumed;
    private OneOsPanelKeys steering;
    private boolean steeringSubscribed;
    private boolean mediaLockActive;
    private WidgetConfig.Block steeringTarget;
    private int heldKey;
    private long holdDelayMs;

    private final Runnable mediaLockRefresh = new Runnable() {
        @Override
        public void run() {
            if (!mediaLockActive || !steeringSubscribed || !resumed || !hasWindowFocus()
                    || isFinishing()) {
                releaseMediaLock();
                return;
            }
            Gib.temporaryDisableMediaControl(ClimatePanelActivity.this, MEDIA_LOCK_DURATION_SEC);
            main.postDelayed(this, MEDIA_LOCK_REFRESH_MS);
        }
    };

    private final Runnable holdRepeat = new Runnable() {
        @Override
        public void run() {
            if (heldKey == 0 || !resumed || !hasWindowFocus() || isFinishing()
                    || content.isDragging()) {
                stopHold();
                return;
            }
            if (!stepActiveTarget(heldKey == OneOsPanelKeys.MEDIA_NEXT ? 1 : -1)) {
                stopHold();
                return;
            }
            holdDelayMs = Math.max(HOLD_MIN_MS, Math.round(holdDelayMs * HOLD_FACTOR));
            main.postDelayed(this, holdDelayMs);
        }
    };

    private final OneOsPanelKeys.Listener steeringListener = new OneOsPanelKeys.Listener() {
        @Override
        public void onShortClick(int keyCode) {
            onSteeringClick(keyCode);
        }

        @Override
        public void onLongPress(int keyCode) {
            onSteeringLongPress(keyCode);
        }

        @Override
        public void onHoldStop(int keyCode) {
            onSteeringHoldStop(keyCode);
        }

        @Override
        public void onSubscriptionChanged(boolean active) {
            steeringSubscribed = active;
            if (active && resumed && hasWindowFocus() && !isFinishing()) {
                startMediaLock();
            } else {
                stopHold();
                releaseMediaLock();
            }
            updateSteeringFocus();
        }
    };

    static Intent intent(Context context) {
        return new Intent(ACTION_SHOW).setClass(context, ClimatePanelActivity.class);
    }

    /**
     * Window size in the application's pixels, which the widget renderer uses: the configured
     * share of the screen width and the layout's natural height, capped below the screen
     * height (the layout then squeezes as in a short widget cell).
     */
    static WidgetViews.Size size(Context context, Prefs prefs, ClimateState state) {
        return size(context, prefs, prefs.widget(Prefs.PANEL_ID), state);
    }

    static WidgetViews.Size size(Context context, Prefs prefs, WidgetConfig config,
            ClimateState state) {
        Context app = context.getApplicationContext();
        DisplayMetrics metrics = app.getResources().getDisplayMetrics();
        boolean manual = manualOffset(prefs);
        Rect safe = ClimateOverlay.availableBounds(app.getSystemService(WindowManager.class), !manual);
        int width = Math.round(safe.width() * prefs.panelWidthPercent() / 100f);
        int offset = manual ? Ui.dp(app, prefs.panelOffsetDp()) : 0;
        int maxHeight = Math.min(Math.round(safe.height() * MAX_HEIGHT_SHARE),
                safe.height() - offset);
        WidgetGeometry.Plan natural = WidgetGeometry.plan(config.forClimate(state), width, 0f,
                metrics.density, ClimateCommands.tempRange(state).steps());
        int height = (int) Math.ceil(natural.totalHeight());
        return new WidgetViews.Size(width, Math.max(1, Math.min(maxHeight, height)));
    }

    private static boolean manualOffset(Prefs prefs) {
        return prefs.panelBottom() && !prefs.panelAndroidInset();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = new Prefs(this);
        content = new InteractiveClimateView(this, this::updateIdleTimer, prefs.panelShowOutline());
        setContentView(content);
        // An OEM window manager can grant less room than requested. Refit all strips
        // together before the last wrap_content row absorbs the entire difference.
        content.addOnLayoutChangeListener((view, left, top, right, bottom, l, t, r, b) -> {
            int width = Math.round((right - left) / windowScale());
            int height = Math.round((bottom - top) / windowScale());
            if (renderSize != null && width > 0 && height > 0
                    && (width != renderSize.widthPx || height != renderSize.heightPx)) {
                render(new WidgetViews.Size(width, height),
                        ClimateService.STORE.snapshot(SystemClock.elapsedRealtime()));
            }
        });
        Window window = getWindow();
        window.setGravity(prefs.panelBottom()
                ? Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL : Gravity.CENTER);
        WindowManager.LayoutParams params = window.getAttributes();
        if (manualOffset(prefs)) {
            // Measure the slider distance from the display edge, without adding the navbar.
            params.setFitInsetsSides(params.getFitInsetsSides() & ~WindowInsets.Side.BOTTOM);
            params.y = Ui.dp(this, prefs.panelOffsetDp());
        }
        params.alpha = prefs.panelOpacityPercent() / 100f;
        window.setAttributes(params);
        window.setDimAmount(prefs.panelDimPercent() / 100f);
    }

    /** A second start (the same steering wheel button) closes the window. */
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        finish();
    }

    @Override
    protected void onStart() {
        super.onStart();
        content.resumeControls();
        ClimateState state = ClimateService.STORE.snapshot(SystemClock.elapsedRealtime());
        WidgetViews.Size size = size(this, prefs, state);
        // The application's pixels may differ from this window's; size it in its own.
        float toWindow = windowScale();
        getWindow().setLayout(Math.round(size.widthPx * toWindow),
                Math.round(size.heightPx * toWindow));
        render(size, state);
    }

    private float windowScale() {
        return getResources().getDisplayMetrics().density
                / getApplicationContext().getResources().getDisplayMetrics().density;
    }

    private void render(WidgetViews.Size size, ClimateState state) {
        renderSize = size;
        // Draw at once from the last known values; the service follows with fresh ones.
        ClimateService.PanelFrame first = ClimateService.buildPanel(
                WidgetTheme.themed(this), prefs, state, size, null, 0);
        if (first != null) {
            show(first);
        }
        ClimateService.setPanel(this, host, size);
    }

    @Override
    protected void onResume() {
        super.onResume();
        resumed = true;
        content.resumeControls();
        restartIdleTimer();
        updateSteering(hasWindowFocus());
    }

    @Override
    protected void onPause() {
        resumed = false;
        updateSteering(false);
        main.removeCallbacks(idleClose);
        content.pauseControls();
        super.onPause();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        updateSteering(hasFocus);
    }

    private void updateSteering(boolean focused) {
        if (focused && resumed && !isFinishing() && prefs.panelSteeringEnabled()) {
            WidgetConfig config = prefs.widget(Prefs.PANEL_ID);
            boolean tempEnabled = config.isEnabled(WidgetConfig.Block.TEMPERATURE);
            boolean fanEnabled = config.isEnabled(WidgetConfig.Block.FAN);
            steeringTarget = resolveSteeringTarget(steeringTarget, tempEnabled, fanEnabled);
            if (steering == null) {
                int[] keys = OneOsPanelKeys.keys(tempEnabled || fanEnabled,
                        tempEnabled && fanEnabled);
                if (keys.length > 0) {
                    steering = new OneOsPanelKeys(this, keys, steeringListener);
                    steering.open();
                }
            } else if (steeringSubscribed && !mediaLockActive) {
                startMediaLock();
            }
            updateSteeringFocus();
        } else {
            stopHold();
            steeringSubscribed = false;
            releaseMediaLock();
            if (steering != null) {
                steering.close();
                steering = null;
            }
            updateSteeringFocus();
        }
    }

    private void startMediaLock() {
        main.removeCallbacks(mediaLockRefresh);
        mediaLockActive = true;
        Gib.temporaryDisableMediaControl(this, MEDIA_LOCK_DURATION_SEC);
        main.postDelayed(mediaLockRefresh, MEDIA_LOCK_REFRESH_MS);
    }

    private void releaseMediaLock() {
        main.removeCallbacks(mediaLockRefresh);
        if (mediaLockActive) {
            mediaLockActive = false;
            Gib.temporaryDisableMediaControl(this, MEDIA_LOCK_RELEASE_SEC);
        }
    }

    private static WidgetConfig.Block resolveSteeringTarget(WidgetConfig.Block current,
            boolean tempEnabled, boolean fanEnabled) {
        if (current == WidgetConfig.Block.TEMPERATURE && tempEnabled) {
            return current;
        }
        if (current == WidgetConfig.Block.FAN && fanEnabled) {
            return current;
        }
        if (tempEnabled) {
            return WidgetConfig.Block.TEMPERATURE;
        }
        if (fanEnabled) {
            return WidgetConfig.Block.FAN;
        }
        return null;
    }

    private void updateSteeringFocus() {
        if (content != null) {
            content.setSteeringFocus(steeringSubscribed ? steeringTarget : null);
        }
    }

    private void stopHold() {
        heldKey = 0;
        main.removeCallbacks(holdRepeat);
    }

    private void onSteeringClick(int keyCode) {
        if (!resumed || !hasWindowFocus() || isFinishing() || content.isDragging()) {
            return;
        }
        stopHold();
        if (keyCode == OneOsPanelKeys.MEDIA_PLAY_PAUSE) {
            toggleSteeringTarget();
            return;
        }
        int direction = switch (keyCode) {
            case OneOsPanelKeys.MEDIA_NEXT -> 1;
            case OneOsPanelKeys.MEDIA_PREVIOUS -> -1;
            default -> 0;
        };
        if (direction != 0) {
            stepActiveTarget(direction);
        }
    }

    private void onSteeringLongPress(int keyCode) {
        if (!resumed || !hasWindowFocus() || isFinishing() || content.isDragging()) {
            return;
        }
        if (keyCode != OneOsPanelKeys.MEDIA_NEXT && keyCode != OneOsPanelKeys.MEDIA_PREVIOUS) {
            return;
        }
        stopHold();
        if (!stepActiveTarget(keyCode == OneOsPanelKeys.MEDIA_NEXT ? 1 : -1)) {
            return;
        }
        heldKey = keyCode;
        holdDelayMs = HOLD_INITIAL_MS;
        main.postDelayed(holdRepeat, holdDelayMs);
    }

    private void onSteeringHoldStop(int keyCode) {
        if (heldKey == keyCode) {
            stopHold();
        }
    }

    private void toggleSteeringTarget() {
        WidgetConfig config = prefs.widget(Prefs.PANEL_ID);
        boolean tempEnabled = config.isEnabled(WidgetConfig.Block.TEMPERATURE);
        boolean fanEnabled = config.isEnabled(WidgetConfig.Block.FAN);
        if (!tempEnabled || !fanEnabled) {
            return;
        }
        steeringTarget = steeringTarget == WidgetConfig.Block.FAN
                ? WidgetConfig.Block.TEMPERATURE : WidgetConfig.Block.FAN;
        updateSteeringFocus();
        restartIdleTimer();
        if (AppLog.debugEnabled()) {
            AppLog.debug("OneOS panel target=" + steeringTarget);
        }
    }

    private boolean stepActiveTarget(int direction) {
        WidgetConfig config = prefs.widget(Prefs.PANEL_ID);
        boolean tempEnabled = config.isEnabled(WidgetConfig.Block.TEMPERATURE);
        boolean fanEnabled = config.isEnabled(WidgetConfig.Block.FAN);
        steeringTarget = resolveSteeringTarget(steeringTarget, tempEnabled, fanEnabled);
        updateSteeringFocus();
        String control;
        if (steeringTarget == WidgetConfig.Block.TEMPERATURE) {
            control = "tempstep/" + Hvac.ZONE_DRIVER + "/" + direction;
        } else if (steeringTarget == WidgetConfig.Block.FAN) {
            control = "fanstep/" + direction;
        } else {
            return false;
        }
        if (AppLog.debugEnabled()) {
            AppLog.debug("OneOS panel step target=" + steeringTarget + " control=" + control);
        }
        ClimateService.sendPanelControl(this, control);
        restartIdleTimer();
        return true;
    }

    /** Another app or HOME came up: the window is a quick control, not a place to return to. */
    @Override
    protected void onStop() {
        renderSize = null;
        ClimateService.setPanel(this, host, null);
        super.onStop();
        if (!isChangingConfigurations() && !isFinishing()) {
            finish();
        }
    }

    private void updateIdleTimer() {
        main.removeCallbacks(idleClose);
        if (!content.isDragging() && !isFinishing()) {
            restartIdleTimer();
        }
    }

    private void restartIdleTimer() {
        main.removeCallbacks(idleClose);
        int seconds = prefs.panelCloseSeconds();
        if (seconds > 0) {
            main.postDelayed(idleClose, seconds * 1000L);
        }
    }

    void show(ClimateService.PanelFrame frame) {
        if (!isFinishing() && !isDestroyed()) {
            content.show(frame);
        }
    }

    /** The window has its own task; skip the task close slide. */
    @Override
    @SuppressWarnings("deprecation") // overrideActivityTransition needs API 34.
    public void finish() {
        main.removeCallbacks(idleClose);
        updateSteering(false);
        super.finish();
        overridePendingTransition(0, 0);
    }
}
