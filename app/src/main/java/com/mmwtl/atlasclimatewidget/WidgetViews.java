package com.mmwtl.atlasclimatewidget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.view.Gravity;
import android.widget.RemoteViews;

import java.util.List;
import java.util.Locale;

/** Builds the RemoteViews tree of one widget. */
final class WidgetViews {
    /** Keeps the RemoteViews bitmap payload well below host and Binder limits. */
    static final long MAX_BITMAP_BYTES = 6L * 1024L * 1024L;
    static final String CONTROL_SCHEME = "atlasclimate";

    private WidgetViews() {
    }

    static final class Size {
        final int widthPx;
        final int heightPx;

        Size(int widthPx, int heightPx) {
            this.widthPx = widthPx;
            this.heightPx = heightPx;
        }
    }

    /**
     * @param interactive whether touch zones get PendingIntents; the settings preview is inert
     * @param quality 1 for full resolution, smaller values reduce the bitmap payload
     */
    static RemoteViews build(Context context, WidgetConfig config, ClimateState state,
            CarModel model, Size size, boolean interactive, float quality) {
        return build(context, AppWidgetManager.INVALID_APPWIDGET_ID, config, state, model, size,
                interactive, quality, null, null);
    }

    /**
     * @param widgetId widget whose bars open the drag scrubber; invalid for the preview
     * @param scrubbedStrip {@link #stripKey} of the bar under an open scrubber, drawn card-only
     * @param rendered receives the strip bitmaps in order, or {@code null}
     */
    static RemoteViews build(Context context, int widgetId, WidgetConfig config,
            ClimateState state, CarModel model, Size size, boolean interactive, float quality,
            String scrubbedStrip, List<Bitmap> rendered) {
        float density = context.getResources().getDisplayMetrics().density;
        int steps = ClimateCommands.tempRange(state).steps();
        WidgetGeometry.Plan full = WidgetGeometry.plan(config, size.widthPx, size.heightPx,
                density, steps);
        float bytes = full.fullWidth * full.totalHeight() * 4f;
        float scale = quality;
        if (bytes * scale * scale > MAX_BITMAP_BYTES) {
            scale = (float) Math.sqrt(MAX_BITMAP_BYTES / bytes);
        }
        // Upscaled strips round once more in the host, up to a pixel each; leave room for it.
        WidgetGeometry.Plan plan = scale >= 0.999f
                ? full
                : WidgetGeometry.plan(config, size.widthPx * scale,
                Math.max(0f, size.heightPx - full.strips.size()) * scale, density * scale,
                steps);
        return build(context, widgetId, config, state, model, plan, scale, interactive,
                ClimateCommands.fanState(state).auto, scrubbedStrip, rendered);
    }

    /** The panel draws at full resolution and handles drags in its Activity. */
    static RemoteViews buildPanel(Context context, WidgetConfig config, ClimateState state,
            CarModel model, WidgetGeometry.Plan plan, boolean auto, List<Bitmap> rendered) {
        return build(context, AppWidgetManager.INVALID_APPWIDGET_ID, config, state, model, plan,
                1f, true, auto, null, rendered);
    }

    private static RemoteViews build(Context context, int widgetId, WidgetConfig config,
            ClimateState state, CarModel model, WidgetGeometry.Plan plan, float scale,
            boolean interactive, boolean auto, String scrubbedStrip, List<Bitmap> rendered) {
        String packageName = context.getPackageName();
        RemoteViews root = new RemoteViews(packageName, R.layout.widget_root);
        root.removeAllViews(R.id.widget_root);
        root.setInt(R.id.widget_root, "setGravity", Gravity.TOP);
        if (plan.strips.isEmpty()) {
            RemoteViews empty = new RemoteViews(packageName, R.layout.widget_empty);
            WidgetTheme theme = WidgetTheme.of(context);
            if (theme.theme != AtlasTheme.ATLAS) {
                empty.setInt(R.id.widget_empty, "setBackgroundColor", theme.card);
            } else {
                empty.setInt(R.id.widget_empty, "setBackgroundResource",
                        theme.night ? R.drawable.widget_card_night : R.drawable.widget_card_day);
            }
            empty.setTextColor(R.id.widget_empty_text, theme.textSecondary);
            if (interactive) {
                empty.setOnClickPendingIntent(R.id.widget_empty, openSettings(context));
            }
            root.addView(R.id.widget_root, empty);
            return root;
        }
        WidgetRenderer renderer = new WidgetRenderer(context, config, state, model, plan)
                .withDraggedBar(scrubbedStrip);
        int pressed = WidgetTheme.of(context).night
                ? R.drawable.zone_pressed_night : R.drawable.zone_pressed_day;
        for (WidgetGeometry.Strip strip : plan.strips) {
            RemoteViews views = new RemoteViews(packageName, R.layout.widget_strip);
            Bitmap bitmap = renderer.render(strip, true,
                    !stripKey(strip).equals(scrubbedStrip));
            if (rendered != null) {
                rendered.add(bitmap);
            }
            views.setImageViewBitmap(R.id.strip_image, bitmap);
            int padding = Math.round((strip.zonePadding + plan.offsetX()) / scale);
            views.setViewPadding(R.id.strip_zones, padding, 0, padding, 0);
            for (int cell = 0; cell < strip.zoneCount; cell++) {
                String control = interactive ? control(config, strip, cell, auto) : null;
                RemoteViews zone = new RemoteViews(packageName, zoneLayout(control));
                if (pressesTile(strip, control)) {
                    zone.setInt(R.id.zone, "setBackgroundResource", pressed);
                }
                if (control != null) {
                    zone.setOnClickPendingIntent(R.id.zone,
                            widgetId != AppWidgetManager.INVALID_APPWIDGET_ID
                                    && isScrubbable(control)
                                    ? scrubIntent(context, widgetId, cell, control,
                                            config.hasPassengerTemperature())
                                    : controlIntent(context, control));
                }
                views.addView(R.id.strip_zones, zone);
            }
            root.addView(R.id.widget_root, views);
        }
        return root;
    }

    private static int zoneLayout(String control) {
        return control == null ? R.layout.widget_zone_blank : R.layout.widget_zone_plain;
    }

    /**
     * Only a tile's cell is its whole button. A bar button spans several cells, so a pressed
     * cell would light up a narrow stripe of it; bars rely on the redrawn value instead. The
     * pressed shape is set from code: the host would resolve its colour in its own theme.
     */
    private static boolean pressesTile(WidgetGeometry.Strip strip, String control) {
        return control != null && strip.row.kind == WidgetGeometry.RowKind.TILES;
    }

    static String control(WidgetConfig config, WidgetGeometry.Strip strip, int cell) {
        return control(config, strip, cell, false);
    }

    /** Control sent by a long press in the climate window, or {@code null} when none applies. */
    static String longPressControl(WidgetConfig config, WidgetGeometry.Strip strip, int cell,
            boolean auto) {
        String control = control(config, strip, cell, auto);
        if (control == null || !control.startsWith("fn/")) {
            return null;
        }
        int levels = control.indexOf('/', 3);
        String name = levels < 0 ? control.substring(3) : control.substring(3, levels);
        ClimateFunction function = ClimateFunction.fromName(name);
        return function != null && function.canLongPressOff() ? "fnoff/" + function.name() : null;
    }

    /**
     * Control encoded in the touch cell's URI, or {@code null} for an inert cell.
     *
     * @param auto whether climate AUTO is on; the bar fan layout shows presets then
     */
    static String control(WidgetConfig config, WidgetGeometry.Strip strip, int cell,
            boolean auto) {
        int buttons = strip.buttonCells;
        switch (strip.row.kind) {
            case TEMP_VALUE: {
                int zone = strip.row.index == 0 ? Hvac.ZONE_DRIVER : Hvac.ZONE_PASSENGER;
                if (buttons == 0) {
                    return null;
                }
                if (cell == 0) {
                    return "tempstep/" + zone + "/-1";
                }
                return cell == strip.zoneCount - 1 ? "tempstep/" + zone + "/1" : null;
            }
            case TEMP_BUTTONS: {
                if (config.temperatureLayout == WidgetConfig.TempLayout.EDGES) {
                    // + above −; the driver's stack is first, the passenger's (or the only
                    // zone's) last.
                    String step = strip.row.index == 0 ? "/1" : "/-1";
                    if (cell == strip.zoneCount - 1) {
                        return "tempstep/" + (config.hasPassengerTemperature()
                                ? Hvac.ZONE_PASSENGER : Hvac.ZONE_DRIVER) + step;
                    }
                    return cell == 0 && config.hasPassengerTemperature()
                            ? "tempstep/" + Hvac.ZONE_DRIVER + step : null;
                }
                // Each zone owns its half of the cells: − first, + last.
                int perZone = config.hasPassengerTemperature() ? strip.zoneCount / 2 : strip.zoneCount;
                int zone = cell < perZone ? Hvac.ZONE_DRIVER : Hvac.ZONE_PASSENGER;
                int local = cell % perZone;
                if (local == 0) {
                    return "tempstep/" + zone + "/-1";
                }
                return local == perZone - 1 ? "tempstep/" + zone + "/1" : null;
            }
            case TEMPERATURE: {
                int zone = strip.row.index == 0 ? Hvac.ZONE_DRIVER : Hvac.ZONE_PASSENGER;
                if (cell < buttons) {
                    return "tempstep/" + zone + "/-1";
                }
                if (cell >= strip.zoneCount - buttons) {
                    return "tempstep/" + zone + "/1";
                }
                return "temp/" + zone + "/" + (cell - buttons);
            }
            case FAN_TOP:
                return fanBarControl(config, strip, cell, auto);
            case FAN:
                if (config.fanLayout == WidgetConfig.FanLayout.BAR) {
                    return fanBarControl(config, strip, cell, auto);
                }
                if (cell < buttons) {
                    return "fanstep/-1";
                }
                if (cell >= strip.zoneCount - buttons) {
                    return "fanstep/1";
                }
                return "fan/" + (cell - buttons + 1);
            case FAN_CONTROLS: {
                if (config.style == WidgetConfig.Style.CONSOLE) {
                    return strip.row.index == WidgetConfig.FAN_ROW_DIRECTIONS
                            ? "fn/" + WidgetConfig.FAN_DIRECTIONS[cell].name()
                            : "fanpreset/" + cell;
                }
                int directions = config.fanDirections ? WidgetConfig.FAN_DIRECTIONS.length : 0;
                return cell < directions
                        ? "fn/" + WidgetConfig.FAN_DIRECTIONS[cell].name()
                        : "fanpreset/" + (cell - directions);
            }
            case TILES: {
                List<ClimateFunction[]> rows = config.tileRows();
                ClimateFunction function = strip.row.index < rows.size()
                        ? rows.get(strip.row.index)[cell] : null;
                if (function == ClimateFunction.PRESET) {
                    return config.preset.isEmpty() ? null : "preset/" + config.presetSpec();
                }
                if (function == ClimateFunction.ALL_OFF) {
                    return "off/" + offTargets(config);
                }
                if (function == null) {
                    return null;
                }
                if (config.hasCustomLevels(function)) {
                    return "fn/" + function.name() + "/"
                            + ClimateCommands.formatLevels(config.activeLevels(function));
                }
                return "fn/" + function.name();
            }
            default:
                return null;
        }
    }

    /**
     * Both rows of the bar fan layout: AUTO, the directions above, and below −, the speeds and
     * +. In AUTO the preset levels take the speeds' place and their names the directions' place.
     */
    private static String fanBarControl(WidgetConfig config, WidgetGeometry.Strip strip,
            int cell, boolean auto) {
        if (cell < strip.autoCells) {
            return "fn/" + ClimateFunction.AUTO.name();
        }
        int presets = ClimateCommands.fanPresets(config.fanPresetCount).length;
        if (strip.row.kind == WidgetGeometry.RowKind.FAN_TOP) {
            int directions = WidgetConfig.FAN_DIRECTIONS.length;
            return auto ? "fanpreset/" + strip.partAt(cell, presets)
                    : "fn/" + WidgetConfig.FAN_DIRECTIONS[strip.partAt(cell, directions)].name();
        }
        if (cell < strip.stepStart) {
            return "fanstep/-1";
        }
        int levels = auto ? presets : Hvac.FAN_SPEED_LEVEL_COUNT;
        int level = (cell - strip.stepStart) * levels
                / (Hvac.FAN_SPEED_LEVEL_COUNT * strip.stepSpan);
        if (level >= levels) {
            return "fanstep/1";
        }
        return auto ? "fanpreset/" + level : "fan/" + (level + 1);
    }

    /** The widget's own targets travel in the URI, as the service gets no widget id. */
    private static String offTargets(WidgetConfig config) {
        StringBuilder names = new StringBuilder();
        for (ClimateFunction function : config.offTargets) {
            if (names.length() > 0) {
                names.append(',');
            }
            names.append(function.name());
        }
        return names.toString();
    }

    static String stripKey(WidgetGeometry.Strip strip) {
        return strip.row.kind + ":" + strip.row.index;
    }

    /** Temperature steps and fan levels open the scrubber; −/+ buttons and presets do not. */
    static boolean isScrubbable(String control) {
        return control.startsWith("temp/") || control.startsWith("fan/");
    }

    /**
     * Opens the drag scrubber over the bar. The host adds the tapped cell's screen bounds as a
     * fill-in, which an immutable PendingIntent would drop; the explicit component, data and
     * extras cannot be replaced by the host. The tapped cell places the window, since a step
     * may span several cells.
     */
    private static PendingIntent scrubIntent(Context context, int widgetId, int cell,
            String control, boolean showPassenger) {
        Intent intent = new Intent(context, ScrubActivity.class)
                .setAction(Intent.ACTION_VIEW)
                .setData(Uri.parse(CONTROL_SCHEME + "://scrub/" + widgetId + "/" + cell + "/"
                        + control + "?passenger=" + showPassenger))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION);
        return PendingIntent.getActivity(context, widgetId, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE);
    }

    static PendingIntent controlIntent(Context context, String control) {
        return PendingIntent.getForegroundService(context, 0, controlServiceIntent(context, control),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static Intent controlServiceIntent(Context context, String control) {
        return new Intent(context, ClimateService.class).setAction(ClimateService.ACTION_CONTROL)
                .setData(Uri.parse(CONTROL_SCHEME + "://control/" + control));
    }

    static PendingIntent openSettings(Context context) {
        Intent intent = new Intent(context, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return PendingIntent.getActivity(context, 1, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static RemoteViews inactive(Context context) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_empty);
        WidgetTheme theme = WidgetTheme.of(context);
        if (theme.theme != AtlasTheme.ATLAS) {
            views.setInt(R.id.widget_empty, "setBackgroundColor", theme.card);
        } else {
            views.setInt(R.id.widget_empty, "setBackgroundResource",
                    theme.night ? R.drawable.widget_card_night : R.drawable.widget_card_day);
        }
        views.setTextColor(R.id.widget_empty_text, theme.textSecondary);
        views.setTextViewText(R.id.widget_empty_text, context.getText(R.string.widget_overlay_inactive));
        Intent intent = new Intent(context, MainActivity.class)
                .putExtra(MainActivity.EXTRA_DISPLAY_SETTINGS, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        views.setOnClickPendingIntent(R.id.widget_empty, PendingIntent.getActivity(context, 2,
                intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        return views;
    }

    static String describe(Size size, float density) {
        return String.format(Locale.US, "%d×%d dp", Math.round(size.widthPx / density),
                Math.round(size.heightPx / density));
    }
}
