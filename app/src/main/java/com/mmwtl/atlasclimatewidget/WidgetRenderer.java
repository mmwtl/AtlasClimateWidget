package com.mmwtl.atlasclimatewidget;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.text.TextPaint;
import android.text.TextUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Draws the widget strips planned by {@link WidgetGeometry}. */
final class WidgetRenderer {
    static final int TEMP_COLD = 0xFF4E86F2;
    static final int TEMP_WARM = 0xFFE8793B;

    private static final float GLYPH_RATIO = 44f / 86f;
    private static final float GAP_RATIO = 7f / 86f;
    private static final float BAR_HEIGHT_RATIO = 4f / 86f;
    private static final float BAR_WIDTH_RATIO = 14f / 86f;
    private static final float BAR_SPACING_RATIO = 5f / 86f;
    private static final float TOGGLE_WIDTH_RATIO = 36f / 86f;
    private static final float UNKNOWN_ALPHA = 0.4f;
    /** Content of controls the car ignores in the current mode, see TileState.dormant. */
    private static final int DORMANT_ALPHA = 90;
    private static final int DORMANT_KEPT_ALPHA = 200;

    private static final Typeface MEDIUM = Typeface.create("sans-serif-medium",
            Typeface.NORMAL);

    private final Context context;
    private final WidgetConfig config;
    private final ClimateState state;
    private final CarModel model;
    private final WidgetGeometry.Plan plan;
    /** Theme of the content on the card, which a custom card colour may override. */
    private final WidgetTheme theme;
    private final boolean themedCard;
    private final int cardColor;
    private final int cardOpacityPercent;
    private final Palette palette;
    private final boolean semanticTileColors;
    private final ClimateCommands.TempRange range;
    private final float dp;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    /** Opaque filtered paint for car bitmaps — never reuse {@link #paint} after reflection. */
    private final Paint carPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final TextPaint textPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Rect bounds = new Rect();
    /** Studio webps keep empty canvas around the car; draw only the opaque box. */
    private Bitmap headerCarBitmap;
    private final Rect headerCarSrc = new Rect();
    private static int cachedCarRes;
    private static Bitmap cachedCarBitmap;
    private static final Rect cachedCarSrc = new Rect();
    /** Console zone whose bar is being dragged; its large value gives way to the drag bubble. */
    private int draggedZone = -1;
    private int previewZone;
    private int previewStep;
    private boolean previewFanPresets;
    private int previewFanLevel;

    WidgetRenderer(Context context, WidgetConfig config, ClimateState state, CarModel model,
            WidgetGeometry.Plan plan) {
        this.context = context;
        this.config = config;
        this.state = state;
        this.model = model;
        this.plan = plan;
        WidgetTheme mode = WidgetTheme.of(context);
        this.theme = WidgetTheme.forCard(config, mode);
        this.themedCard = config.themedCard(mode.night);
        this.cardColor = WidgetTheme.cardColor(config, mode);
        this.cardOpacityPercent = LauncherThemeSync.resolveOpacity(context, new Prefs(context),
                config, mode.night);
        this.palette = config.palette(mode.night);
        this.semanticTileColors = config.semanticTileColors || this.palette == Palette.SEMANTIC;
        this.range = ClimateCommands.tempRange(state);
        this.dp = plan.density;
    }

    /** Hides the console value of the zone whose bar is under the scrubber. */
    WidgetRenderer withDraggedBar(String stripKey) {
        for (int zone = 0; zone < 2; zone++) {
            if ((WidgetGeometry.RowKind.TEMPERATURE + ":" + zone).equals(stripKey)) {
                draggedZone = zone;
            }
        }
        return this;
    }

    /** Shows a local selection while the panel waits for the finger to lift. */
    WidgetRenderer withBarPreview(WidgetGeometry.Strip strip, int step) {
        return withBarPreview(strip, step, false);
    }

    WidgetRenderer withBarPreview(WidgetGeometry.Strip strip, int step, boolean presets) {
        if (strip.row.kind == WidgetGeometry.RowKind.TEMPERATURE) {
            previewZone = strip.row.index == 0 ? Hvac.ZONE_DRIVER : Hvac.ZONE_PASSENGER;
            previewStep = step;
        } else {
            previewFanLevel = step + 1;
            previewFanPresets = presets;
        }
        return this;
    }

    private Float barTemperature(int zone) {
        if (zone == previewZone) {
            return range.valueAt(previewStep);
        }
        return ClimateCommands.temperature(state, zone);
    }

    Bitmap render(WidgetGeometry.Strip strip) {
        return render(strip, true, true);
    }

    /**
     * While a bar is dragged, the widget keeps only the strip's card and the scrubber window
     * draws only its content, so a translucent card is never drawn twice.
     */
    Bitmap render(WidgetGeometry.Strip strip, boolean card, boolean content) {
        int width = Math.max(1, Math.round(plan.fullWidth));
        int height = plan.pixelHeight(strip);
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        // The bitmap starts on a whole pixel; draw at the strip's exact position inside it.
        float top = plan.stripTop(strip);
        canvas.translate(plan.offsetX(), top - Math.round(top));
        if (card) {
            drawCard(canvas, strip);
        }
        // Tiles, bars, text and icons fade together over the card, never through each other.
        int restore = config.contentOpacityPercent < 100
                ? canvas.saveLayerAlpha(null, Math.round(config.contentOpacityPercent * 2.55f))
                : canvas.save();
        canvas.translate(0f, strip.contentTop);
        if (!content) {
            // The AUTO column spans the fan block's rows, so it stays with the widget: drawn
            // by the scrubber window, its slice would not line up with the row above.
            if (isFanBar(strip)) {
                drawFanAuto(canvas, strip);
            }
            canvas.restoreToCount(restore);
            return bitmap;
        }
        switch (strip.row.kind) {
            case HEADER:
                drawHeader(canvas, strip);
                break;
            case TEMP_VALUE:
                drawConsoleValue(canvas, strip);
                break;
            case TEMP_BUTTONS:
                drawTemperatureButtons(canvas, strip);
                break;
            case TEMPERATURE:
                drawTemperature(canvas, strip);
                break;
            case FAN_TOP:
                drawFanBar(canvas, strip, true);
                break;
            case FAN:
                if (isFanBar(strip)) {
                    drawFanBar(canvas, strip, card);
                } else {
                    drawFan(canvas, strip);
                }
                break;
            case FAN_CONTROLS:
                drawFanControls(canvas, strip);
                break;
            case TILES:
                drawTiles(canvas, strip);
                break;
            default:
                break;
        }
        canvas.restoreToCount(restore);
        return bitmap;
    }

    // ---- card --------------------------------------------------------------------------------

    private void drawCard(Canvas canvas, WidgetGeometry.Strip strip) {
        int alpha = Math.round(cardOpacityPercent * 2.55f);
        boolean drawStroke = themedCard && theme.strokeAlpha > 0;
        if (alpha <= 0 && !drawStroke) {
            return;
        }
        float radius = plan.cardRadius;
        rect.set(0f, -strip.cardOffset, plan.width, strip.cardHeight - strip.cardOffset);
        canvas.save();
        // Inside a card the fill runs to the bitmap edge so snapped strips never leave a seam.
        canvas.clipRect(0f, -1f, plan.width,
                strip.lastInCard ? strip.height : strip.height + 1f);
        if (alpha > 0) {
            paint.setShader(null);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(withAlpha(cardColor, alpha));
            canvas.drawRoundRect(rect, radius, radius, paint);
        }
        if (drawStroke) {
            float strokeWidth = Math.max(1f, dp);
            paint.setShader(null);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(strokeWidth);
            paint.setColor(withAlpha(theme.stroke, theme.strokeAlpha));
            rect.inset(strokeWidth / 2f, strokeWidth / 2f);
            canvas.drawRoundRect(rect, Math.max(0f, radius - strokeWidth / 2f),
                    Math.max(0f, radius - strokeWidth / 2f), paint);
            paint.setStyle(Paint.Style.FILL);
        }
        canvas.restore();
    }

    // ---- temperature -------------------------------------------------------------------------

    /**
     * Sensor readings as one line, or — with a car image — an OEM-style side card: silhouette on
     * one side, model title and stacked metrics on the other.
     */
    private void drawHeader(Canvas canvas, WidgetGeometry.Strip strip) {
        List<String[]> parts = headerMetricParts();
        String status = state.isConnected() ? null
                : context.getString(ClimateService.isDirect() ? R.string.header_no_car
                        : R.string.header_no_bridge);
        if (config.headerShowsCar()) {
            drawHeaderCarCard(canvas, strip, parts, status);
            return;
        }
        drawHeaderLine(canvas, strip, parts, status);
    }

    private List<String[]> headerMetricParts() {
        List<String[]> parts = new ArrayList<>();
        if (config.headerCabin) {
            parts.add(new String[] {context.getString(R.string.header_inside),
                    formatWhole(state.sensor(Hvac.SENSOR_TEMPERATURE_INDOOR))});
        }
        if (config.headerOutside) {
            parts.add(new String[] {context.getString(R.string.header_outside),
                    formatWhole(state.sensor(Hvac.SENSOR_TEMPERATURE_AMBIENT))});
        }
        if (config.headerShowsFuel()) {
            Double sensor = state.sensor(Hvac.SENSOR_FUEL_PERCENTAGE);
            Fuel fuel = Fuel.of(sensor, config.fuelMultiplier, config.fuelOffset);
            if (!config.headerFuelBar && (config.headerFuel || config.headerFuelPercent)) {
                parts.add(new String[] {context.getString(R.string.header_fuel),
                        fuelValue(sensor, fuel)});
            }
            if (config.headerFuelFree) {
                parts.add(new String[] {context.getString(R.string.header_fuel_free),
                        liters(fuel == null ? null : fuel.freeText())});
            }
        }
        if (config.headerRange) {
            parts.add(new String[] {context.getString(R.string.header_range),
                    kilometers(state.sensor(Hvac.SENSOR_RANGE_FUEL))});
        }
        return parts;
    }

    private String fuelValue(Double sensor, Fuel fuel) {
        String percent = Fuel.percentText(sensor);
        if (!config.headerFuel) {
            return percent == null ? "—" : percent;
        }
        String value = liters(fuel == null ? null : fuel.litersText());
        return config.headerFuelPercent && percent != null
                ? context.getString(R.string.header_liters_percent, value, percent) : value;
    }

    private void drawFuelBar(Canvas canvas, float x, float y, float width, float dp,
            String status) {
        if (width <= 0f) {
            return;
        }
        Double sensor = state.sensor(Hvac.SENSOR_FUEL_PERCENTAGE);
        Float level = Fuel.level(sensor);
        String value = !config.headerFuel && !config.headerFuelPercent && level != null ? ""
                : fuelValue(sensor, Fuel.of(sensor, config.fuelMultiplier, config.fuelOffset));
        String label = status != null ? status : context.getString(R.string.header_fuel);
        textPaint.setTypeface(Typeface.DEFAULT_BOLD);
        textPaint.setTextSize(21f * dp);
        float valueWidth = textPaint.measureText(value);
        textPaint.setTypeface(Typeface.DEFAULT);
        textPaint.setTextSize(14f * dp);
        float scale = Math.min(1f, width / (valueWidth + 12f * dp + textPaint.measureText(label)));
        float baseline = y + 20f * dp;
        textPaint.setTextSize(14f * dp * scale);
        textPaint.setColor(theme.textSecondary);
        canvas.drawText(label, x, baseline, textPaint);
        textPaint.setTypeface(Typeface.DEFAULT_BOLD);
        textPaint.setTextSize(21f * dp * scale);
        textPaint.setColor(theme.text);
        canvas.drawText(value, x + width - textPaint.measureText(value), baseline, textPaint);

        float top = y + 27f * dp;
        float bottom = top + 10f * dp;
        float gap = Math.min(2f * dp, width / 50f);
        float radius = Math.min(2.5f * dp, width / 60f);
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(null);
        paint.setColor(withAlpha(theme.text, level == null ? 32 : 45));
        for (int i = 0; i < 10; i++) {
            float left = x + i * (width + gap) / 10f;
            float right = x + (i + 1) * (width + gap) / 10f - gap;
            canvas.drawRoundRect(left, top, right, bottom, radius, radius, paint);
        }
        if (level == null || level <= 0f) {
            return;
        }
        paint.setColor(Color.WHITE);
        paint.setShader(new LinearGradient(x, top, x + width * level, top,
                theme.night ? 0xff11b981 : 0xff00865f,
                theme.night ? 0xff83f59c : 0xff38bd61, Shader.TileMode.CLAMP));
        for (int i = 0; i < 10 && i < level * 10f; i++) {
            float left = x + i * (width + gap) / 10f;
            float right = left + (width - 9f * gap) / 10f * Math.min(1f, level * 10f - i);
            canvas.drawRoundRect(left, top, right, bottom, radius, radius, paint);
        }
        paint.setShader(null);
    }

    /**
     * OEM vehicle tile: dominant car (facing the text) with a soft floor reflection, model title
     * and evenly sized stacked readings, inset from the card edges.
     */
    private void drawHeaderCarCard(Canvas canvas, WidgetGeometry.Strip strip,
            List<String[]> parts, String status) {
        float height = strip.contentHeight;
        float edge = WidgetGeometry.HEADER_EDGE_INSET_DP * dp;
        float side = plan.padding + edge;
        float available = Math.max(0f, plan.width - 2f * side);
        float gap = WidgetGeometry.HEADER_CAR_TEXT_GAP_DP * dp;
        float carCol = WidgetGeometry.headerCarColumnWidthPx(config, available);
        float aspect = model.headerAspect > 0f ? model.headerAspect
                : WidgetGeometry.headerCarAspect(config);
        // Fit the silhouette into the column with a little vertical air.
        float maxCarHeight = height * 0.92f;
        float carHeight = Math.min(maxCarHeight, carCol / aspect);
        float carWidth = carHeight * aspect;
        if (carWidth > carCol) {
            carWidth = carCol;
            carHeight = carWidth / aspect;
        }
        // Car always sits on the right; assets face left toward the text column.
        float carLeft = plan.width - side - carCol + (carCol - carWidth) / 2f;
        float textLeft = side;
        float textRight = plan.width - side - carCol - gap;
        float textWidth = Math.max(0f, textRight - textLeft);

        Drawable car = context.getDrawable(model.headerDrawableRes);
        if (car != null && ensureHeaderCarBitmap(car)) {
            // Content aspect may differ slightly from the model constant after decode.
            float contentAspect = headerCarSrc.width() / (float) headerCarSrc.height();
            carHeight = Math.min(height - edge, carCol / contentAspect);
            carWidth = carHeight * contentAspect;
            if (carWidth > carCol) {
                carWidth = carCol;
                carHeight = carWidth / contentAspect;
            }
            float carLeftDrawn = plan.width - side - carCol + (carCol - carWidth) / 2f;
            float floor = height - edge * 0.5f;
            float carTop = Math.max(0f, floor - carHeight);
            float carBottom = carTop + carHeight;
            drawCarReflection(canvas, carLeftDrawn, carBottom, carWidth, carHeight);
            bounds.set(Math.round(carLeftDrawn), Math.round(carTop),
                    Math.round(carLeftDrawn + carWidth), Math.round(carBottom));
            int carAlpha = Math.round(255f * config.headerCarOpacityPercent / 100f);
            carPaint.setAlpha(Math.max(0, Math.min(255, carAlpha)));
            canvas.drawBitmap(headerCarBitmap, headerCarSrc, bounds, carPaint);
        } else if (car != null) {
            float floor = height - edge * 0.5f;
            float carTop = Math.max(0f, floor - carHeight);
            float carBottom = carTop + carHeight;
            drawCarReflection(canvas, carLeft, carBottom, carWidth, carHeight);
            car.setBounds(Math.round(carLeft), Math.round(carTop),
                    Math.round(carLeft + carWidth), Math.round(carBottom));
            car.setAlpha(Math.max(0, Math.min(255,
                    Math.round(255f * config.headerCarOpacityPercent / 100f))));
            car.draw(canvas);
            car.setAlpha(255);
        }

        // One size for every metric; title only a step larger so the stack stays even.
        int rows = parts.size() + (status != null ? 1 : 0);
        float blockDp = WidgetGeometry.headerStackHeightDp(config, rows);
        float unit = config.headerFuelBar ? Math.min(dp, height / blockDp) : dp;
        float titleSize = 16f * unit;
        float lineSize = 14f * unit;
        float stackGap = WidgetGeometry.HEADER_STACK_GAP_DP * unit;
        float row = WidgetGeometry.HEADER_STACK_LINE_DP * unit;
        float y = Math.max(config.headerFuelBar ? 0f : edge * 0.5f,
                (height - blockDp * unit) / 2f);

        String title = context.getString(model.titleRes);
        textPaint.setTypeface(Typeface.DEFAULT_BOLD);
        textPaint.setTextSize(titleSize);
        textPaint.setColor(theme.text);
        if (textWidth > 0f && textPaint.measureText(title) > textWidth) {
            textPaint.setTextSize(titleSize * textWidth / textPaint.measureText(title));
        }
        Paint.FontMetrics titleFm = textPaint.getFontMetrics();
        canvas.drawText(title, textLeft, y - titleFm.ascent, textPaint);
        y += (WidgetGeometry.HEADER_TITLE_DP + WidgetGeometry.HEADER_TITLE_GAP_DP) * unit;
        if (config.headerFuelBar) {
            drawFuelBar(canvas, textLeft, y, textWidth, unit, null);
            y += WidgetGeometry.FUEL_BAR_DP * unit;
            for (String[] part : parts) {
                float width = labelValueWidth(part[0], part[1], lineSize);
                if (width > textWidth) {
                    lineSize *= textWidth / width;
                }
            }
        }

        for (String[] part : parts) {
            textPaint.setTextSize(lineSize);
            Paint.FontMetrics fm = textPaint.getFontMetrics();
            drawHeaderLabelValue(canvas, part[0], part[1], textLeft, y - fm.ascent, lineSize);
            y += row + stackGap;
        }
        if (status != null && textWidth > 0f) {
            textPaint.setTypeface(Typeface.DEFAULT);
            textPaint.setTextSize(lineSize);
            textPaint.setColor(theme.textSecondary);
            Paint.FontMetrics fm = textPaint.getFontMetrics();
            if (config.headerFuelBar && textPaint.measureText(status) > textWidth) {
                textPaint.setTextSize(lineSize * textWidth / textPaint.measureText(status));
            }
            canvas.drawText(status, textLeft, y - fm.ascent, textPaint);
        }
    }

    /**
     * Rasterises the studio webp once and records the opaque content box so empty canvas around
     * the car is not drawn or reserved in the strip.
     */
    private boolean ensureHeaderCarBitmap(Drawable car) {
        int res = model.headerDrawableRes;
        if (cachedCarRes == res && cachedCarBitmap != null && !cachedCarBitmap.isRecycled()
                && !cachedCarSrc.isEmpty()) {
            headerCarBitmap = cachedCarBitmap;
            headerCarSrc.set(cachedCarSrc);
            return true;
        }
        if (headerCarBitmap != null && !headerCarBitmap.isRecycled() && !headerCarSrc.isEmpty()) {
            return true;
        }
        int width = car.getIntrinsicWidth();
        int height = car.getIntrinsicHeight();
        if (width <= 0 || height <= 0) {
            return false;
        }
        headerCarBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas raster = new Canvas(headerCarBitmap);
        car.setBounds(0, 0, width, height);
        car.draw(raster);
        int[] pixels = new int[width * height];
        headerCarBitmap.getPixels(pixels, 0, width, 0, 0, width, height);
        int minX = width;
        int minY = height;
        int maxX = -1;
        int maxY = -1;
        boolean solidified = false;
        for (int y = 0; y < height; y++) {
            int row = y * width;
            for (int x = 0; x < width; x++) {
                int index = row + x;
                int pixel = pixels[index];
                int alpha = pixel >>> 24;
                if (alpha <= 10) {
                    if (alpha != 0 || (pixel & 0x00FFFFFF) != 0) {
                        pixels[index] = 0;
                        solidified = true;
                    }
                    continue;
                }
                // Visible car pixels become fully opaque so soft studio edges do not wash out.
                if (alpha < 255) {
                    pixels[index] = (pixel & 0x00FFFFFF) | 0xFF000000;
                    solidified = true;
                }
                if (x < minX) {
                    minX = x;
                }
                if (y < minY) {
                    minY = y;
                }
                if (x > maxX) {
                    maxX = x;
                }
                if (y > maxY) {
                    maxY = y;
                }
            }
        }
        if (maxX < minX || maxY < minY) {
            headerCarSrc.setEmpty();
            return false;
        }
        if (solidified) {
            headerCarBitmap.setPixels(pixels, 0, width, 0, 0, width, height);
        }
        headerCarSrc.set(minX, minY, maxX + 1, maxY + 1);
        cachedCarRes = res;
        cachedCarBitmap = headerCarBitmap;
        cachedCarSrc.set(headerCarSrc);
        return true;
    }

    /** Soft oval under the car — reads as a studio floor without needing a new asset. */
    private void drawCarReflection(Canvas canvas, float left, float carBottom, float carWidth,
            float carHeight) {
        float cx = left + carWidth / 2f;
        float ry = Math.max(3f * dp, carHeight * 0.07f);
        float rx = carWidth * 0.38f;
        float cy = carBottom + ry * 0.35f;
        int floorAlpha = Math.round(28f * config.headerCarOpacityPercent / 100f);
        int color = withAlpha(theme.text, Math.max(0, Math.min(255, floorAlpha)));
        paint.setShader(new RadialGradient(cx, cy, Math.max(rx, ry),
                new int[] {color, Color.TRANSPARENT},
                new float[] {0f, 1f}, Shader.TileMode.CLAMP));
        canvas.save();
        canvas.scale(1f, ry / Math.max(rx, 1f), cx, cy);
        canvas.drawCircle(cx, cy, rx, paint);
        canvas.restore();
        paint.setShader(null);
        paint.setAlpha(255);
    }

    private void drawHeaderLine(Canvas canvas, WidgetGeometry.Strip strip, List<String[]> parts,
            String status) {
        float height = strip.contentHeight;
        float side = plan.padding;
        float available = plan.width - 2f * side;
        float offset = 0f;
        if (config.headerFuelBar) {
            float unit = Math.min(dp, height / (WidgetGeometry.FUEL_BAR_DP
                    + (parts.isEmpty() ? 0f : WidgetGeometry.HEADER_HEIGHT_DP)));
            drawFuelBar(canvas, side, 0f, available, unit, parts.isEmpty() ? status : null);
            if (parts.isEmpty()) {
                return;
            }
            offset = WidgetGeometry.FUEL_BAR_DP * unit;
            height -= offset;
        }
        float size = Math.min(14f * dp, height * 0.72f);
        String separator = "•";
        float width = headerWidth(parts, separator, status, size);
        if (width > available && width > 0f) {
            size *= available / width;
            width = headerWidth(parts, separator, status, size);
        }
        textPaint.setTextSize(size);
        Paint.FontMetrics fm = textPaint.getFontMetrics();
        float baseline = offset + (height - fm.ascent - fm.descent) / 2f;
        float free = available - width;
        float x = side;
        if (config.headerAlign == WidgetConfig.HeaderAlign.CENTER) {
            x += Math.max(0f, free / 2f);
        } else if (config.headerAlign == WidgetConfig.HeaderAlign.RIGHT) {
            x += Math.max(0f, free);
        }
        for (int index = 0; index < parts.size(); index++) {
            if (index > 0) {
                x = drawSeparator(canvas, separator, x, baseline, size);
            }
            x = drawHeaderLabelValue(canvas, parts.get(index)[0], parts.get(index)[1], x,
                    baseline, size);
        }
        if (status != null) {
            x = drawSeparator(canvas, separator, x, baseline, size);
            statusWidth(status, size);
            canvas.drawText(status, x, baseline, textPaint);
        }
    }

    /** Range in whole km; the car reports 1 and below when it has no estimate. */
    private String kilometers(Double value) {
        return value == null || !Double.isFinite(value) || value <= 1d ? "—"
                : context.getString(R.string.header_kilometers, (int) Math.floor(value));
    }

    private String liters(String value) {
        return value == null ? "—" : context.getString(R.string.header_liters, value);
    }

    private float headerWidth(List<String[]> parts, String separator, String status,
            float size) {
        float width = 0f;
        for (int index = 0; index < parts.size(); index++) {
            if (index > 0) {
                width += separatorWidth(separator, size);
            }
            width += labelValueWidth(parts.get(index)[0], parts.get(index)[1], size);
        }
        if (status != null) {
            width += separatorWidth(separator, size) + statusWidth(status, size);
        }
        return width;
    }

    private float labelValueWidth(String label, String value, float size) {
        textPaint.setTextSize(size);
        textPaint.setTypeface(Typeface.DEFAULT);
        float width = textPaint.measureText(label + " ");
        textPaint.setTypeface(Typeface.DEFAULT_BOLD);
        return width + textPaint.measureText(value);
    }

    /** Space on each side of a header separator, relative to the text size. */
    private static final float SEPARATOR_GAP = 0.9f;

    private float separatorWidth(String separator, float size) {
        textPaint.setTextSize(size);
        textPaint.setTypeface(Typeface.DEFAULT);
        return textPaint.measureText(separator) + 2f * SEPARATOR_GAP * size;
    }

    private float drawSeparator(Canvas canvas, String separator, float x, float baseline,
            float size) {
        float width = separatorWidth(separator, size);
        textPaint.setColor(withAlpha(theme.textSecondary, 150));
        canvas.drawText(separator, x + SEPARATOR_GAP * size, baseline, textPaint);
        return x + width;
    }

    /** Sets up the paint for the status text and returns its width. */
    private float statusWidth(String status, float size) {
        textPaint.setTypeface(Typeface.DEFAULT);
        textPaint.setTextSize(size * 0.9f);
        textPaint.setColor(theme.textSecondary);
        return textPaint.measureText(status);
    }

    private float drawLabelValue(Canvas canvas, String label, String value, float x,
            float baseline, float size) {
        return drawHeaderLabelValue(canvas, label, value, x, baseline, size);
    }

    /** Muted label, bold value — the sensor line under the car silhouette. */
    private float drawHeaderLabelValue(Canvas canvas, String label, String value, float x,
            float baseline, float size) {
        textPaint.setTextSize(size);
        textPaint.setTypeface(Typeface.DEFAULT);
        textPaint.setColor(withAlpha(theme.textSecondary, 170));
        String prefix = label + " ";
        canvas.drawText(prefix, x, baseline, textPaint);
        x += textPaint.measureText(prefix);
        textPaint.setTypeface(Typeface.DEFAULT_BOLD);
        textPaint.setColor(theme.text);
        canvas.drawText(value, x, baseline, textPaint);
        return x + textPaint.measureText(value);
    }

    private void drawTemperature(Canvas canvas, WidgetGeometry.Strip strip) {
        int zone = strip.row.index == 0 ? Hvac.ZONE_DRIVER : Hvac.ZONE_PASSENGER;
        if (config.style == WidgetConfig.Style.CONSOLE) {
            drawConsoleBar(canvas, strip, zone);
            return;
        }
        float top = 0f;
        float barHeight = strip.contentHeight;
        if (config.hasPassengerTemperature()) {
            float labelHeight = strip.contentHeight * WidgetGeometry.TEMP_LABEL_DP
                    / WidgetGeometry.temperatureRowDp(config);
            textPaint.setTypeface(Typeface.DEFAULT);
            textPaint.setTextSize(Math.min(12f * dp, labelHeight * 0.75f));
            textPaint.setColor(theme.textSecondary);
            canvas.drawText(context.getString(strip.row.index == 0
                            ? R.string.zone_driver : R.string.zone_passenger),
                    plan.padding, labelHeight * 0.72f, textPaint);
            top = labelHeight;
            barHeight -= labelHeight;
        }
        float inner = plan.width - 2f * plan.padding;
        float cell = inner / strip.zoneCount;
        float centerY = top + barHeight / 2f;
        if (strip.buttonCells > 0) {
            float buttonWidth = cell * strip.buttonCells;
            drawRoundButton(canvas, plan.padding + buttonWidth / 2f, centerY,
                    Math.min(buttonWidth, barHeight), false);
            drawRoundButton(canvas, plan.width - plan.padding - buttonWidth / 2f, centerY,
                    Math.min(buttonWidth, barHeight), true);
        }
        float x0 = plan.padding + cell * strip.buttonCells + cell / 2f;
        float x1 = plan.width - plan.padding - cell * strip.buttonCells - cell / 2f;
        float thickness = Math.max(4f * dp, barHeight * 0.2f);
        paint.setShader(null);
        paint.setColor(theme.track);
        rect.set(x0 - thickness / 2f, centerY - thickness / 2f,
                x1 + thickness / 2f, centerY + thickness / 2f);
        canvas.drawRoundRect(rect, thickness / 2f, thickness / 2f, paint);

        Float value = barTemperature(zone);
        float knobX = (x0 + x1) / 2f;
        String label = "--°";
        int knobColor = theme.track;
        int knobText = theme.textSecondary;
        if (value != null) {
            float fraction = range.fraction(value);
            knobX = x0 + fraction * (x1 - x0);
            paint.setShader(new LinearGradient(x0, 0f, x1, 0f,
                    new int[]{TEMP_COLD, Ui.ACCENT, TEMP_WARM}, null, Shader.TileMode.CLAMP));
            rect.set(x0 - thickness / 2f, centerY - thickness / 2f, knobX,
                    centerY + thickness / 2f);
            canvas.drawRoundRect(rect, thickness / 2f, thickness / 2f, paint);
            paint.setShader(null);
            label = formatTemperature(value);
            knobColor = theme.text;
            knobText = theme.onText;
        }
        float knobHeight = Math.min(barHeight * 0.78f, 40f * dp * plan.verticalScale + 8f);
        textPaint.setTypeface(Typeface.DEFAULT_BOLD);
        textPaint.setTextSize(knobHeight * 0.42f);
        float knobWidth = Math.max(knobHeight, textPaint.measureText(label) + knobHeight * 0.7f);
        float left = Math.max(x0 - thickness, Math.min(x1 + thickness - knobWidth,
                knobX - knobWidth / 2f));
        paint.setColor(knobColor);
        rect.set(left, centerY - knobHeight / 2f, left + knobWidth, centerY + knobHeight / 2f);
        canvas.drawRoundRect(rect, knobHeight / 2f, knobHeight / 2f, paint);
        textPaint.setColor(knobText);
        drawCentered(canvas, label, rect.centerX(), centerY);
    }

    /**
     * Console value row: −, the zone's set value centred in large type, +. The buttons sit on
     * the card's content edges, like every other console control.
     */
    private void drawConsoleValue(Canvas canvas, WidgetGeometry.Strip strip) {
        int zone = strip.row.index == 0 ? Hvac.ZONE_DRIVER : Hvac.ZONE_PASSENGER;
        float top = 0f;
        float height = strip.contentHeight;
        float valueHeight = height * WidgetGeometry.CONSOLE_VALUE_ROW_DP
                / WidgetGeometry.consoleValueRowDp(config);
        float cx = plan.width / 2f;
        if (config.hasPassengerTemperature()) {
            float labelHeight = height - valueHeight;
            textPaint.setTypeface(MEDIUM);
            textPaint.setTextSize(Math.min(11f * dp, labelHeight * 0.8f));
            textPaint.setColor(theme.textSecondary);
            drawCenteredLine(canvas, context.getString(strip.row.index == 0
                    ? R.string.zone_driver : R.string.zone_passenger), cx, labelHeight / 2f);
            top = labelHeight;
        }
        float cy = top + valueHeight / 2f;
        if (strip.buttonCells > 0) {
            float diameter = consoleButton();
            drawCircleButton(canvas, plan.padding + diameter / 2f, cy, diameter, false);
            drawCircleButton(canvas, plan.width - plan.padding - diameter / 2f, cy, diameter,
                    true);
        }
        if (strip.row.index == draggedZone) {
            return;
        }
        Float value = barTemperature(zone);
        textPaint.setTypeface(MEDIUM);
        textPaint.setTextSize(valueHeight * 0.74f);
        textPaint.setColor(value == null ? theme.textSecondary : theme.text);
        String label = value == null ? "--°" : formatTemperature(value);
        // Centre the digits; the degree sign hangs to the right so the number stays put.
        String digits = label.endsWith("°") ? label.substring(0, label.length() - 1) : label;
        float width = textPaint.measureText(digits);
        textPaint.getTextBounds("0", 0, 1, bounds);
        float baseline = cy - bounds.exactCenterY();
        canvas.drawText(label, cx - width / 2f, baseline, textPaint);
    }

    /**
     * Button layout: each zone's −, value and + across its share of the row, the zones a gap
     * apart with a thin divider between them. The buttons sit on the outer edges of their
     * touch cells.
     */
    private void drawTemperatureButtons(Canvas canvas, WidgetGeometry.Strip strip) {
        if (config.temperatureLayout == WidgetConfig.TempLayout.EDGES) {
            drawTemperatureEdges(canvas, strip);
            return;
        }
        boolean console = config.style == WidgetConfig.Style.CONSOLE;
        int zones = config.hasPassengerTemperature() ? 2 : 1;
        float height = strip.contentHeight;
        float valueHeight = height * WidgetGeometry.temperatureButtonsValueShare(config);
        float labelHeight = height - valueHeight;
        float inner = plan.width - 2f * plan.padding;
        float cell = inner / strip.zoneCount;
        float halfGap = zones > 1 ? plan.gap / 2f : 0f;
        float diameter = console ? consoleButton() : Math.min(cell, valueHeight) * 0.8f;
        diameter = Math.min(diameter, cell - halfGap);
        float cy = labelHeight + valueHeight / 2f;
        float groupWidth = inner / zones;
        for (int index = 0; index < zones; index++) {
            int zone = index == 0 ? Hvac.ZONE_DRIVER : Hvac.ZONE_PASSENGER;
            float left = plan.padding + groupWidth * index + (index > 0 ? halfGap : 0f);
            float right = plan.padding + groupWidth * (index + 1)
                    - (index < zones - 1 ? halfGap : 0f);
            float cx = (left + right) / 2f;
            if (zones > 1) {
                textPaint.setTypeface(console ? MEDIUM : Typeface.DEFAULT);
                textPaint.setTextSize(Math.min((console ? 11f : 12f) * dp, labelHeight * 0.8f));
                textPaint.setColor(theme.textSecondary);
                drawCenteredLine(canvas, context.getString(index == 0
                        ? R.string.zone_driver : R.string.zone_passenger), cx, labelHeight / 2f);
            }
            drawCircleButton(canvas, left + diameter / 2f, cy, diameter, false);
            drawCircleButton(canvas, right - diameter / 2f, cy, diameter, true);
            Float value = ClimateCommands.temperature(state, zone);
            String label = value == null ? "--°" : formatTemperature(value);
            String digits = label.endsWith("°") ? label.substring(0, label.length() - 1) : label;
            textPaint.setTypeface(console ? MEDIUM : Typeface.DEFAULT_BOLD);
            textPaint.setTextSize(valueHeight * (console ? 0.74f : 0.56f));
            // A narrow zone shrinks the value so it stays clear of the buttons.
            float room = right - left - 2f * diameter - diameter * 0.4f;
            float wide = textPaint.measureText(label);
            if (wide > room && room > 0f) {
                textPaint.setTextSize(textPaint.getTextSize() * room / wide);
            }
            textPaint.setColor(value == null ? theme.textSecondary : theme.text);
            // Centre the digits; the degree sign hangs to the right so the number stays put.
            float width = textPaint.measureText(digits);
            textPaint.getTextBounds("0", 0, 1, bounds);
            canvas.drawText(label, cx - width / 2f, cy - bounds.exactCenterY(), textPaint);
        }
        if (zones > 1) {
            float lineHeight = valueHeight * 0.6f;
            float x = plan.padding + groupWidth;
            paint.setShader(null);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(theme.track);
            float stroke = Math.max(1f, dp);
            rect.set(x - stroke / 2f, cy - lineHeight / 2f, x + stroke / 2f, cy + lineHeight / 2f);
            canvas.drawRoundRect(rect, stroke / 2f, stroke / 2f, paint);
        }
    }

    /**
     * Edge layout: this strip's row of the stacked buttons (+ above −) on the card's edges,
     * the driver's left and the passenger's (or the only zone's) right. The zone names and
     * values span both rows, so each strip draws its slice of them; with two zones the values
     * lean towards the divider in the middle.
     */
    private void drawTemperatureEdges(Canvas canvas, WidgetGeometry.Strip strip) {
        boolean console = config.style == WidgetConfig.Style.CONSOLE;
        boolean dual = config.hasPassengerTemperature();
        float inner = plan.width - 2f * plan.padding;
        float cell = inner / strip.zoneCount;
        float diameter = console ? consoleButton()
                : Math.min(cell, strip.contentHeight) * 0.8f;
        diameter = Math.min(diameter, Math.min(cell, strip.contentHeight));
        float cy = strip.contentHeight / 2f;
        boolean plus = strip.row.index == 0;
        drawCircleButton(canvas, plan.width - plan.padding - diameter / 2f, cy, diameter, plus);
        if (dual) {
            drawCircleButton(canvas, plan.padding + diameter / 2f, cy, diameter, plus);
        }
        // Both rows in this strip's coordinates.
        float top = 0f;
        float bottom = strip.contentHeight;
        float origin = plan.stripTop(strip) + strip.contentTop;
        for (WidgetGeometry.Strip other : plan.strips) {
            if (other.block == strip.block
                    && other.row.kind == WidgetGeometry.RowKind.TEMP_BUTTONS) {
                float offset = plan.stripTop(other) + other.contentTop - origin;
                top = Math.min(top, offset);
                bottom = Math.max(bottom, offset + other.contentHeight);
            }
        }
        float span = bottom - top;
        // The values sit on the buttons' midline, the zone names centred above them.
        float mid = top + span / 2f;
        float middle = plan.width / 2f;
        float margin = Math.max(plan.gap, diameter * 0.5f);
        float edge = diameter + diameter * 0.3f;
        float valueSize = span * (console ? 0.46f : 0.38f);
        for (int index = 0; index < (dual ? 2 : 1); index++) {
            boolean driver = index == 0;
            int zone = driver ? Hvac.ZONE_DRIVER : Hvac.ZONE_PASSENGER;
            // The zone's room between its stack and the middle.
            float left = !dual ? plan.padding + edge
                    : driver ? plan.padding + edge : middle + margin;
            float right = !dual ? plan.width - plan.padding - edge
                    : driver ? middle - margin : plan.width - plan.padding - edge;
            Float value = ClimateCommands.temperature(state, zone);
            String label = value == null ? "--°" : formatTemperature(value);
            String digits = label.endsWith("°") ? label.substring(0, label.length() - 1) : label;
            textPaint.setTypeface(console ? MEDIUM : Typeface.DEFAULT_BOLD);
            textPaint.setTextSize(valueSize);
            float wide = textPaint.measureText(label);
            if (wide > right - left && right > left) {
                textPaint.setTextSize(valueSize * (right - left) / wide);
                wide = right - left;
            }
            float digitsWidth = textPaint.measureText(digits);
            // With two zones the values lean on the middle; one zone centres its digits.
            float x = !dual ? middle - digitsWidth / 2f : driver ? right - wide : left;
            textPaint.getTextBounds("0", 0, 1, bounds);
            float cap = bounds.height();
            float zero = bounds.exactCenterY();
            // One zone puts its value on the buttons' midline; two centre the name and the
            // value together on it.
            float nameSize = Math.min((console ? 11f : 12f) * dp, span * 0.16f);
            float nameGap = nameSize * 0.45f;
            float valueY = dual ? mid + (nameSize + nameGap) / 2f : mid;
            textPaint.setColor(value == null ? theme.textSecondary : theme.text);
            canvas.drawText(label, x, valueY - zero, textPaint);
            if (dual) {
                textPaint.setTypeface(console ? MEDIUM : Typeface.DEFAULT);
                textPaint.setTextSize(nameSize);
                String name = context.getString(driver
                        ? R.string.zone_driver : R.string.zone_passenger);
                float nameWidth = textPaint.measureText(name);
                if (nameWidth > right - left && right > left) {
                    textPaint.setTextSize(nameSize * (right - left) / nameWidth);
                    nameWidth = right - left;
                }
                // Centred over the digits, kept inside the zone's room.
                float nameX = x + digitsWidth / 2f - nameWidth / 2f;
                nameX = Math.max(left, Math.min(right - nameWidth, nameX));
                textPaint.setColor(theme.textSecondary);
                Paint.FontMetrics metrics = textPaint.getFontMetrics();
                float nameCenter = valueY - cap / 2f - nameGap - nameSize / 2f;
                float nameY = nameCenter - (metrics.ascent + metrics.descent) / 2f;
                canvas.drawText(name, nameX, nameY, textPaint);
            }
        }
        if (dual) {
            float lineHeight = span * 0.6f;
            float lineY = mid;
            paint.setShader(null);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(theme.track);
            float stroke = Math.max(1f, dp);
            rect.set(middle - stroke / 2f, lineY - lineHeight / 2f, middle + stroke / 2f,
                    lineY + lineHeight / 2f);
            canvas.drawRoundRect(rect, stroke / 2f, stroke / 2f, paint);
        }
    }

    /** Console bar row: a thin track across the content width with a round knob. */
    private void drawConsoleBar(Canvas canvas, WidgetGeometry.Strip strip, int zone) {
        float height = strip.contentHeight;
        float cy = height / 2f;
        float thickness = Math.max(3f * dp * plan.verticalScale, height * 0.2f);
        float knob = Math.min(height * 0.8f, thickness * 3f);
        // Each step sits at the centre of its touch cell, where a tap sets it and the drag
        // bubble points; the knob still stays inside the content edges.
        float edge = Math.max(knob, (plan.width - 2f * plan.padding) / strip.zoneCount) / 2f;
        float x0 = plan.padding + edge;
        float x1 = plan.width - plan.padding - edge;
        paint.setShader(null);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(theme.track);
        rect.set(plan.padding, cy - thickness / 2f, plan.width - plan.padding,
                cy + thickness / 2f);
        canvas.drawRoundRect(rect, thickness / 2f, thickness / 2f, paint);
        Float value = barTemperature(zone);
        if (value == null) {
            return;
        }
        float knobX = x0 + range.fraction(value) * (x1 - x0);
        paint.setShader(new LinearGradient(plan.padding, 0f, plan.width - plan.padding, 0f,
                new int[]{TEMP_COLD, Ui.ACCENT, TEMP_WARM}, null, Shader.TileMode.CLAMP));
        rect.set(plan.padding, cy - thickness / 2f, knobX, cy + thickness / 2f);
        canvas.drawRoundRect(rect, thickness / 2f, thickness / 2f, paint);
        paint.setShader(null);
        paint.setColor(theme.text);
        canvas.drawCircle(knobX, cy, knob / 2f, paint);
    }

    /**
     * Diameter shared by all round console buttons: the design size, unless a value row or the
     * fan bar is too low or its button cell too narrow for it.
     */
    private float consoleButton() {
        float diameter = WidgetGeometry.CONSOLE_BUTTON_DP * dp * plan.verticalScale;
        float inner = plan.width - 2f * plan.padding;
        for (WidgetGeometry.Strip strip : plan.strips) {
            boolean value = strip.row.kind == WidgetGeometry.RowKind.TEMP_VALUE;
            boolean buttons = strip.row.kind == WidgetGeometry.RowKind.TEMP_BUTTONS;
            if (strip.buttonCells == 0
                    || !value && !buttons && strip.row.kind != WidgetGeometry.RowKind.FAN) {
                continue;
            }
            float height = value ? strip.contentHeight * WidgetGeometry.CONSOLE_VALUE_ROW_DP
                    / WidgetGeometry.consoleValueRowDp(config)
                    : buttons && config.temperatureLayout == WidgetConfig.TempLayout.BUTTONS
                    ? strip.contentHeight * WidgetGeometry.temperatureButtonsValueShare(config)
                    : strip.contentHeight;
            diameter = Math.min(diameter, Math.min(height,
                    inner / strip.zoneCount * strip.buttonCells));
        }
        return diameter;
    }

    private void drawRoundButton(Canvas canvas, float cx, float cy, float size, boolean plus) {
        drawCircleButton(canvas, cx, cy, size * 0.8f, plus);
    }

    private void drawCircleButton(Canvas canvas, float cx, float cy, float diameter,
            boolean plus) {
        float radius = diameter / 2f;
        paint.setShader(null);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(theme.raised);
        canvas.drawCircle(cx, cy, radius, paint);
        paint.setColor(theme.text);
        float arm = radius * 0.42f;
        float stroke = Math.max(2f, radius * 0.13f);
        rect.set(cx - arm, cy - stroke / 2f, cx + arm, cy + stroke / 2f);
        canvas.drawRoundRect(rect, stroke / 2f, stroke / 2f, paint);
        if (plus) {
            rect.set(cx - stroke / 2f, cy - arm, cx + stroke / 2f, cy + arm);
            canvas.drawRoundRect(rect, stroke / 2f, stroke / 2f, paint);
        }
    }

    // ---- fan ---------------------------------------------------------------------------------

    /**
     * Speed bar with the −/+ fan buttons. In the bar fan layout it starts after the AUTO column,
     * half a gap away from it, and each speed may span several cells.
     */
    private void drawFan(Canvas canvas, WidgetGeometry.Strip strip) {
        float height = strip.contentHeight;
        float inner = plan.width - 2f * plan.padding;
        float cell = inner / strip.zoneCount;
        float centerY = height / 2f;
        float lead = strip.autoCells > 0 ? barGap() / 2f : 0f;
        float barLeft = plan.padding + cell * strip.autoCells + lead;
        if (strip.buttonCells > 0 && config.style == WidgetConfig.Style.CONSOLE) {
            float diameter = consoleButton();
            drawFanButton(canvas, barLeft + diameter / 2f, centerY, diameter / 0.8f, 0.5f);
            drawFanButton(canvas, plan.width - plan.padding - diameter / 2f, centerY,
                    diameter / 0.8f, 0.72f);
        } else if (strip.buttonCells > 0) {
            float buttonWidth = cell * strip.buttonCells - lead;
            float size = Math.min(buttonWidth, height);
            drawFanButton(canvas, barLeft + buttonWidth / 2f, centerY, size, 0.5f);
            drawFanButton(canvas, plan.width - plan.padding - buttonWidth / 2f, centerY, size,
                    0.72f);
        }
        ClimateCommands.FanState fan = ClimateCommands.fanState(state);
        // The fan does not blow while the climate is off.
        boolean off = ClimateCommands.powerOff(state);
        int lit = palette.tile(ClimateFunction.Tone.NEUTRAL, theme);
        float segmentHeight = Math.max(4f * dp, height * 0.26f);
        float segmentGap = Math.max(2f, 3f * dp);
        float start = plan.padding + cell * strip.stepStart;
        // In AUTO the bar fan layout shows the preset levels in the speeds' place.
        boolean choosing = previewFanLevel > 0;
        boolean presets = choosing ? previewFanPresets
                : fan.auto && config.fanLayout == WidgetConfig.FanLayout.BAR;
        boolean autoBadge = fan.auto && !choosing && !presets;
        int levels = presets ? ClimateCommands.fanPresets(config.fanPresetCount).length
                : Hvac.FAN_SPEED_LEVEL_COUNT;
        int litLevels = choosing ? previewFanLevel : presets
                ? ClimateCommands.fanPreset(state, config.fanPresetCount) + 1 : fan.level;
        boolean known = presets
                ? state.property(Hvac.AUTO_FAN_SETTING, Hvac.ZONE_ROW_1_ALL) != null
                : fan.known && !fan.auto;
        float step = cell * strip.stepSpan * Hvac.FAN_SPEED_LEVEL_COUNT / levels;
        for (int level = 1; level <= levels; level++) {
            float left = start + (level - 1) * step
                    + (level == 1 && strip.buttonCells == 0 ? lead : segmentGap / 2f);
            float right = start + level * step - segmentGap / 2f;
            boolean on = (choosing || (known && !off)) && level <= litLevels;
            int color = on ? lit : theme.track;
            if (autoBadge) {
                color = withAlpha(lit, 90);
            }
            paint.setShader(null);
            paint.setColor(color);
            rect.set(left, centerY - segmentHeight / 2f, right, centerY + segmentHeight / 2f);
            canvas.drawRoundRect(rect, segmentHeight / 2f, segmentHeight / 2f, paint);
        }
        if (autoBadge) {
            textPaint.setTypeface(Typeface.DEFAULT_BOLD);
            textPaint.setTextSize(Math.min(13f * dp, height * 0.36f));
            String text = "AUTO";
            float badgeHeight = textPaint.getTextSize() * 1.7f;
            float badgeWidth = textPaint.measureText(text) + badgeHeight;
            float cx = start + step * levels / 2f;
            paint.setColor(off ? withAlpha(lit, DORMANT_ALPHA) : lit);
            rect.set(cx - badgeWidth / 2f, centerY - badgeHeight / 2f, cx + badgeWidth / 2f,
                    centerY + badgeHeight / 2f);
            canvas.drawRoundRect(rect, badgeHeight / 2f, badgeHeight / 2f, paint);
            textPaint.setColor(palette.onTile(ClimateFunction.Tone.NEUTRAL, theme));
            drawCentered(canvas, text, cx, centerY);
        }
    }

    /**
     * A button of the fan bar: an icon with its name when there is room, or the name. A resting
     * button never lights up; the choice the car keeps is outlined.
     */
    private static final class BarButton {
        final int icon;
        final float iconScale;
        final String label;
        final boolean on;
        final boolean kept;
        final boolean dormant;
        final boolean known;

        BarButton(int icon, String label, boolean active, boolean known, boolean dormant,
                float iconScale) {
            this.icon = icon;
            this.iconScale = iconScale;
            this.label = label;
            this.on = active && !dormant;
            this.kept = active && dormant;
            this.dormant = dormant;
            this.known = known;
        }
    }

    /** Relative icon size of an auto-fan preset when drawn icon-only, growing with strength. */
    private static float presetIconScale(int index, int count) {
        float grow = count <= 1 ? 1f : index / (float) (count - 1);
        return 0.62f + 0.38f * grow;
    }

    /**
     * One row of the bar fan layout. The AUTO column keeps its place in both modes and is drawn
     * the full height of the block, each row drawing its slice. In manual mode the top row holds
     * the directions above the speed bar; in AUTO the bar shows the preset levels and the top
     * row their names across its width, so directions the car ignores are not shown.
     */
    private void drawFanBar(Canvas canvas, WidgetGeometry.Strip strip, boolean withAuto) {
        if (withAuto) {
            drawFanAuto(canvas, strip);
        }
        if (strip.row.kind == WidgetGeometry.RowKind.FAN) {
            drawFan(canvas, strip);
            return;
        }
        float cell = (plan.width - 2f * plan.padding) / strip.zoneCount;
        ClimateCommands.FanState fan = ClimateCommands.fanState(state);
        boolean off = ClimateCommands.powerOff(state);
        boolean showKept = keptShown();
        if (fan.auto) {
            int active = ClimateCommands.fanPreset(state, config.fanPresetCount);
            boolean known = state.property(Hvac.AUTO_FAN_SETTING, Hvac.ZONE_ROW_1_ALL) != null;
            int[] labels = presetLabels();
            int count = ClimateCommands.fanPresets(config.fanPresetCount).length;
            ClimateFunction preset = ClimateFunction.FAN_SOFT;
            int icon = config.fanLabels ? 0 : preset.icon(config.iconSet, 0);
            float iconScale = preset.iconScale(config.iconSet);
            List<BarButton> presets = new ArrayList<>();
            for (int index = 0; index < count; index++) {
                presets.add(new BarButton(icon,
                        context.getString(labels[Math.min(index, labels.length - 1)]),
                        index == active && showKept, known, off,
                        iconScale * presetIconScale(index, count)));
            }
            drawBarButtons(canvas, partEdges(strip, count, cell), 0f, strip.contentHeight,
                    presets, false, strip.contentHeight, config.bareButtons());
            return;
        }
        List<BarButton> directions = new ArrayList<>();
        for (ClimateFunction direction : WidgetConfig.FAN_DIRECTIONS) {
            ClimateCommands.TileState tileState = ClimateCommands.tileState(direction, state,
                    model);
            directions.add(new BarButton(direction.icon(config.iconSet, 0),
                    context.getString(direction.shortRes), tileState.active && showKept,
                    tileState.known, tileState.dormant, direction.iconScale(config.iconSet)));
        }
        drawBarButtons(canvas, partEdges(strip, directions.size(), cell), 0f,
                strip.contentHeight, directions, false, strip.contentHeight,
                config.bareButtons());
    }

    private boolean isFanBar(WidgetGeometry.Strip strip) {
        return strip.row.kind == WidgetGeometry.RowKind.FAN
                && config.fanLayout == WidgetConfig.FanLayout.BAR;
    }

    /** This strip's slice of the bar layout's AUTO column, drawn the block's full height. */
    private void drawFanAuto(Canvas canvas, WidgetGeometry.Strip strip) {
        if (strip.autoCells == 0) {
            return;
        }
        float cell = (plan.width - 2f * plan.padding) / strip.zoneCount;
        // The block's rows in this strip's coordinates.
        float top = 0f;
        float bottom = strip.contentHeight;
        float origin = plan.stripTop(strip) + strip.contentTop;
        for (WidgetGeometry.Strip other : plan.strips) {
            if (other.block == strip.block) {
                float offset = plan.stripTop(other) + other.contentTop - origin;
                top = Math.min(top, offset);
                bottom = Math.max(bottom, offset + other.contentHeight);
            }
        }
        float textHeight = WidgetGeometry.FAN_ROW_DP * dp * plan.verticalScale;
        List<BarButton> auto = new ArrayList<>();
        auto.add(new BarButton(ClimateFunction.AUTO.icon(config.iconSet, 0),
                ClimateFunction.AUTO.glyph,
                ClimateCommands.fanState(state).auto && keptShown(),
                ClimateCommands.shownAutoMode(state) != null, ClimateCommands.powerOff(state),
                ClimateFunction.AUTO.iconScale(config.iconSet)));
        drawBarButtons(canvas, new float[]{plan.padding,
                plan.padding + strip.autoCells * cell}, top, bottom, auto, true, textHeight,
                config.bareButtons());
    }

    /**
     * Whether resting controls outline the choice the car keeps. With the climate off that is
     * a setting, as nothing is in use then.
     */
    private boolean keptShown() {
        return config.keptWhenOff || !ClimateCommands.powerOff(state);
    }

    private float[] partEdges(WidgetGeometry.Strip strip, int parts, float cell) {
        float[] edges = new float[parts + 1];
        for (int part = 0; part <= parts; part++) {
            edges[part] = plan.padding + strip.partStart(part, parts) * cell;
        }
        return edges;
    }

    private float barGap() {
        return Math.max(4f, 8f * dp);
    }

    /**
     * Buttons between the {@code edges}: separate pills in the classic style, one segmented
     * pill in the console. Inner edges keep half a gap to the neighbouring part.
     *
     * @param glyph whether the labels are bold tile glyphs such as AUTO rather than names
     * @param textHeight row height the labels are sized for
     * @param bare whether the buttons are bare icons or names without pills, see
     *         {@link #bareContent}
     */
    private void drawBarButtons(Canvas canvas, float[] edges, float top, float bottom,
            List<BarButton> buttons, boolean glyph, float textHeight, boolean bare) {
        boolean console = config.style == WidgetConfig.Style.CONSOLE;
        float half = barGap() / 2f;
        float left = edges[0];
        float right = edges[edges.length - 1];
        float groupLeft = left + (left > plan.padding + 0.5f ? half : 0f);
        float groupRight = right - (right < plan.width - plan.padding - 0.5f ? half : 0f);
        float height = bottom - top;
        float cy = (top + bottom) / 2f;
        float inset = console ? Math.max(2f, 3f * dp) : 0f;
        float narrowest = Float.MAX_VALUE;
        for (int index = 0; index < buttons.size(); index++) {
            narrowest = Math.min(narrowest, edges[index + 1] - edges[index]);
        }
        float shape = Math.min(textHeight, console ? height : Math.min(narrowest, height));
        float radius = Math.min(height / 2f, shape * config.tileRadiusPercent / 100f * 1.4f);
        float innerRadius = Math.max(0f, radius - inset);
        paint.setShader(null);
        paint.setStyle(Paint.Style.FILL);
        if (console && !bare) {
            paint.setColor(theme.raised);
            rect.set(groupLeft, top, groupRight, bottom);
            canvas.drawRoundRect(rect, radius, radius, paint);
        }
        // Edge buttons lose half a gap to the neighbouring part, inner pills half a gap a side.
        float room = narrowest - (console ? 2f * inset + half : 2f * half)
                - textHeight * 0.1f;
        if (glyph && !bare) {
            // A word such as AUTO needs air on both sides of its pill.
            room *= 0.78f;
        }
        // A glyph icon such as the stock AUTO is a word, so it takes the button's width.
        float icon = glyph ? Math.min(textHeight, room)
                : Math.min(textHeight * (console ? 0.62f : 0.72f), narrowest * 0.8f);
        float iconGap = textHeight * 0.12f;
        // Labels share one size, fitted to the widest of them; icons get names on all buttons
        // or on none.
        textPaint.setTypeface(glyph ? Typeface.DEFAULT_BOLD : MEDIUM);
        textPaint.setTextSize(glyph ? textHeight * 0.36f
                : Math.min(16f * dp * plan.verticalScale, textHeight * 0.4f));
        float widest = 0f;
        boolean icons = false;
        for (BarButton button : buttons) {
            widest = Math.max(widest, textPaint.measureText(button.label));
            icons |= button.icon != 0;
        }
        float textRoom = icons ? room - icon - iconGap : room;
        boolean named = !icons || glyph;
        if (icons && !glyph && config.fanLabels && textRoom > 0f) {
            float size = textPaint.getTextSize() * Math.min(1f, textRoom / widest);
            named = size >= 10f * dp * plan.verticalScale;
        }
        if (named && widest > textRoom && textRoom > 0f) {
            textPaint.setTextSize(textPaint.getTextSize() * textRoom / widest);
        }
        boolean previousOn = false;
        for (int index = 0; index < buttons.size(); index++) {
            BarButton button = buttons.get(index);
            float start = index == 0 ? groupLeft : edges[index] + (console ? 0f : half);
            float end = index == buttons.size() - 1 ? groupRight
                    : edges[index + 1] - (console ? 0f : half);
            float cx = (start + end) / 2f;
            if (bare) {
                // A glyph such as AUTO spans the whole block, so it keeps the pill's size.
                float bareSize = glyph ? icon : bareIcon(end - start, height);
                drawBarContent(canvas, button, bareContent(button.on, button.kept,
                        button.dormant, button.known), cx, cy,
                        bareSize, iconGap, false, glyph);
                continue;
            }
            int content = theme.text;
            if (button.on) {
                paint.setColor(config.filledActive
                        ? palette.tile(ClimateFunction.Tone.NEUTRAL, theme)
                        : theme.softTile(palette, ClimateFunction.Tone.NEUTRAL));
                content = config.filledActive
                        ? palette.onTile(ClimateFunction.Tone.NEUTRAL, theme)
                        : theme.softContent(palette, ClimateFunction.Tone.NEUTRAL);
            } else {
                paint.setColor(theme.raised);
            }
            rect.set(start + inset, top + inset, end - inset, bottom - inset);
            float r = console ? innerRadius : radius;
            if (button.on || !console) {
                canvas.drawRoundRect(rect, r, r, paint);
            }
            if (button.kept) {
                drawKeptOutline(canvas, rect, r, ClimateFunction.Tone.NEUTRAL);
                content = withAlpha(theme.text, DORMANT_KEPT_ALPHA);
            } else if (button.dormant) {
                content = withAlpha(theme.text, DORMANT_ALPHA);
            }
            if (console && !button.on && !button.kept && index > 0 && !previousOn) {
                paint.setColor(withAlpha(theme.text, 22));
                float thickness = Math.max(1f, dp);
                canvas.drawRect(start - thickness / 2f, top + height * 0.28f,
                        start + thickness / 2f, bottom - height * 0.28f, paint);
            }
            previousOn = button.on || button.kept;
            if (!button.known) {
                content = withAlpha(content, Math.round(255 * UNKNOWN_ALPHA));
            }
            drawBarContent(canvas, button, content, cx, cy, icon, iconGap, named, glyph);
        }
    }

    private void drawBarContent(Canvas canvas, BarButton button, int content, float cx,
            float cy, float icon, float iconGap, boolean named, boolean glyph) {
        textPaint.setColor(content);
        if (button.icon == 0) {
            drawCenteredLine(canvas, button.label, cx, cy);
        } else if (!named || glyph) {
            drawIcon(canvas, button.icon, cx, cy, icon * button.iconScale, content);
        } else {
            float width = textPaint.measureText(button.label);
            float x = cx - (icon + iconGap + width) / 2f;
            drawIcon(canvas, button.icon, x + icon / 2f, cy, icon * button.iconScale, content);
            drawCenteredLine(canvas, button.label, x + icon + iconGap + width / 2f, cy);
        }
    }

    /** Size of a bare fan icon, the same in every fan layout and style. */
    private static float bareIcon(float width, float height) {
        return Math.min(width * 0.8f, height * 0.72f);
    }

    /**
     * Colour of a bare fan button, lit like an {@link WidgetConfig.TileStyle#ICON} tile:
     * the accent when on, a faded accent for the kept choice of a resting row.
     */
    private int bareContent(boolean on, boolean kept, boolean dormant, boolean known) {
        int lit = theme.litIcon(palette, ClimateFunction.Tone.NEUTRAL);
        int content = on ? lit : theme.text;
        if (kept) {
            content = withAlpha(lit, DORMANT_KEPT_ALPHA);
        } else if (dormant) {
            content = withAlpha(theme.text, DORMANT_ALPHA);
        }
        return known ? content : withAlpha(content, Math.round(255 * UNKNOWN_ALPHA));
    }

    /**
     * FX11-style button row of the fan block: blowing directions, then auto-fan presets. Beside
     * the directions the presets are fans of growing size; alone they also carry their names.
     */
    private void drawFanControls(Canvas canvas, WidgetGeometry.Strip strip) {
        if (config.style == WidgetConfig.Style.CONSOLE) {
            drawSegmented(canvas, strip, strip.row.index == WidgetConfig.FAN_ROW_DIRECTIONS);
            return;
        }
        int directions = config.fanDirections ? WidgetConfig.FAN_DIRECTIONS.length : 0;
        int presets = strip.zoneCount - directions;
        int[] labels = presetLabels();
        int activePreset = ClimateCommands.fanPreset(state, config.fanPresetCount);
        boolean presetsKnown = state.property(Hvac.AUTO_FAN_SETTING, Hvac.ZONE_ROW_1_ALL) != null;
        boolean presetsDormant = ClimateCommands.presetsResting(state);
        boolean withLabels = directions == 0 && config.fanLabels;
        boolean bare = config.bareButtons();

        float height = strip.contentHeight;
        float inner = plan.width - 2f * plan.padding;
        float cell = inner / strip.zoneCount;
        float gap = Math.max(4f, 8f * dp);
        float pillHeight = height * 0.9f;
        float top = (height - pillHeight) / 2f;
        float radius = Math.min(pillHeight / 2f,
                Math.min(cell, pillHeight) * config.tileRadiusPercent / 100f * 1.4f);
        for (int index = 0; index < strip.zoneCount; index++) {
            boolean direction = index < directions;
            boolean on;
            boolean known;
            boolean dormant;
            if (direction) {
                ClimateCommands.TileState tileState = ClimateCommands.tileState(
                        WidgetConfig.FAN_DIRECTIONS[index], state, model);
                on = tileState.active;
                known = tileState.known;
                dormant = tileState.dormant;
            } else {
                on = index - directions == activePreset;
                known = presetsKnown;
                dormant = presetsDormant;
            }
            boolean kept = dormant && on && keptShown();
            on &= !dormant;
            float left = plan.padding + index * cell + (index == 0 ? 0f : gap / 2f);
            float right = plan.padding + (index + 1) * cell
                    - (index == strip.zoneCount - 1 ? 0f : gap / 2f);
            if (bare && direction) {
                drawFunctionIcon(canvas, WidgetConfig.FAN_DIRECTIONS[index],
                        (left + right) / 2f, height / 2f, bareIcon(right - left, height),
                        bareContent(on, kept, dormant, known));
                continue;
            }
            int background;
            int content;
            if (on && config.filledActive) {
                background = palette.tile(ClimateFunction.Tone.NEUTRAL, theme);
                content = palette.onTile(ClimateFunction.Tone.NEUTRAL, theme);
            } else if (on) {
                background = theme.softTile(palette, ClimateFunction.Tone.NEUTRAL);
                content = theme.softContent(palette, ClimateFunction.Tone.NEUTRAL);
            } else {
                background = theme.raised;
                content = theme.text;
            }
            if (dormant) {
                content = withAlpha(theme.text, kept ? DORMANT_KEPT_ALPHA : DORMANT_ALPHA);
            }
            if (!known) {
                content = withAlpha(content, Math.round(255 * UNKNOWN_ALPHA));
            }
            rect.set(left, top, right, top + pillHeight);
            if (bare) {
                content = bareContent(on, kept, dormant, known);
            } else {
                paint.setShader(null);
                paint.setColor(background);
                canvas.drawRoundRect(rect, radius, radius, paint);
                if (kept) {
                    drawKeptOutline(canvas, rect, radius, ClimateFunction.Tone.NEUTRAL);
                }
            }
            float cx = (left + right) / 2f;
            float cy = top + pillHeight / 2f;
            float iconMax = Math.min(right - left, pillHeight);
            if (direction) {
                drawFunctionIcon(canvas, WidgetConfig.FAN_DIRECTIONS[index], cx, cy,
                        iconMax * 0.92f, content);
                continue;
            }
            int preset = index - directions;
            float grow = presets <= 1 ? 1f : preset / (float) (presets - 1);
            float icon = iconMax * (0.52f + 0.34f * grow);
            if (!withLabels) {
                drawFanIcon(canvas, cx, cy, icon, content);
                continue;
            }
            textPaint.setTypeface(Typeface.DEFAULT_BOLD);
            textPaint.setTextSize(Math.min(15f * dp, pillHeight * 0.34f));
            textPaint.setColor(content);
            String label = context.getString(labels[Math.min(preset, labels.length - 1)]);
            float iconSlot = pillHeight * 0.66f;
            float iconGap = pillHeight * 0.14f;
            float textWidth = textPaint.measureText(label);
            if (iconSlot + iconGap + textWidth > (right - left) * 0.9f) {
                // Narrow cells keep only the label, shrunk to fit if needed.
                float room = (right - left) * 0.9f;
                if (textWidth > room) {
                    textPaint.setTextSize(textPaint.getTextSize() * room / textWidth);
                }
                drawCentered(canvas, label, cx, cy);
                continue;
            }
            float start = cx - (iconSlot + iconGap + textWidth) / 2f;
            drawFanIcon(canvas, start + iconSlot / 2f, cy,
                    pillHeight * (0.44f + 0.22f * grow), content);
            canvas.drawText(label, start + iconSlot + iconGap,
                    cy - textBounds(label).exactCenterY(), textPaint);
        }
    }

    private int[] presetLabels() {
        return config.fanPresetCount >= ClimateCommands.FAN_PRESETS_FIVE.length
                ? new int[]{R.string.fan_preset_quiet, R.string.fn_fan_soft_short,
                R.string.fn_fan_normal_short, R.string.fan_preset_strong,
                R.string.fan_preset_max}
                : new int[]{R.string.fn_fan_soft_short, R.string.fn_fan_normal_short,
                R.string.fn_fan_strong_short};
    }

    /**
     * Console fan row: one pill split into segments, the blowing directions with icon and name,
     * or the auto-fan presets by name so they never read as fan speeds.
     */
    private void drawSegmented(Canvas canvas, WidgetGeometry.Strip strip, boolean directions) {
        int[] labels = presetLabels();
        int activePreset = ClimateCommands.fanPreset(state, config.fanPresetCount);
        boolean presetsKnown = state.property(Hvac.AUTO_FAN_SETTING, Hvac.ZONE_ROW_1_ALL) != null;
        boolean presetsDormant = ClimateCommands.presetsResting(state);
        float height = strip.contentHeight;
        float inner = plan.width - 2f * plan.padding;
        float cell = inner / strip.zoneCount;
        float radius = Math.min(height / 2f,
                height * config.tileRadiusPercent / 100f * 1.4f);
        boolean bare = config.bareButtons();
        paint.setShader(null);
        paint.setStyle(Paint.Style.FILL);
        if (!bare) {
            paint.setColor(theme.raised);
            rect.set(plan.padding, 0f, plan.width - plan.padding, height);
            canvas.drawRoundRect(rect, radius, radius, paint);
        }

        float inset = Math.max(2f, 3f * dp);
        // One text size for the whole row, and direction names on all segments or on none.
        String[] names = new String[strip.zoneCount];
        for (int index = 0; index < names.length; index++) {
            names[index] = context.getString(directions
                    ? WidgetConfig.FAN_DIRECTIONS[index].shortRes
                    : labels[Math.min(index, labels.length - 1)]);
        }
        float icon = directions ? height * 0.62f : 0f;
        float iconGap = directions ? height * 0.14f : 0f;
        float room = cell - 2f * inset - height * 0.3f - icon - iconGap;
        textPaint.setTypeface(MEDIUM);
        textPaint.setTextSize(Math.min(14f * dp * plan.verticalScale, height * 0.36f));
        float widest = 0f;
        for (String name : names) {
            widest = Math.max(widest, textPaint.measureText(name));
        }
        boolean withNames = config.fanLabels;
        if (withNames && widest > room && directions) {
            withNames = textPaint.getTextSize() * room / widest >= 10f * dp * plan.verticalScale;
        }
        if (withNames && widest > room) {
            textPaint.setTextSize(textPaint.getTextSize() * room / widest);
        }
        boolean previousOn = false;
        for (int index = 0; index < strip.zoneCount; index++) {
            boolean on;
            boolean known;
            boolean dormant;
            if (directions) {
                ClimateCommands.TileState tileState = ClimateCommands.tileState(
                        WidgetConfig.FAN_DIRECTIONS[index], state, model);
                on = tileState.active;
                known = tileState.known;
                dormant = tileState.dormant;
            } else {
                on = index == activePreset;
                known = presetsKnown;
                dormant = presetsDormant;
            }
            boolean kept = dormant && on && keptShown();
            on &= !dormant;
            float left = plan.padding + index * cell;
            float right = left + cell;
            int content = theme.text;
            if (bare) {
                content = bareContent(on, kept, dormant, known);
            } else if (kept) {
                content = withAlpha(theme.text, DORMANT_KEPT_ALPHA);
                float innerRadius = Math.max(0f, radius - inset);
                rect.set(left + inset, inset, right - inset, height - inset);
                drawKeptOutline(canvas, rect, innerRadius, ClimateFunction.Tone.NEUTRAL);
            } else if (dormant) {
                content = withAlpha(theme.text, DORMANT_ALPHA);
            }
            if (on && !bare) {
                paint.setColor(config.filledActive
                        ? palette.tile(ClimateFunction.Tone.NEUTRAL, theme)
                        : theme.softTile(palette, ClimateFunction.Tone.NEUTRAL));
                content = config.filledActive
                        ? palette.onTile(ClimateFunction.Tone.NEUTRAL, theme)
                        : theme.softContent(palette, ClimateFunction.Tone.NEUTRAL);
                float innerRadius = Math.max(0f, radius - inset);
                rect.set(left + inset, inset, right - inset, height - inset);
                canvas.drawRoundRect(rect, innerRadius, innerRadius, paint);
            } else if (index > 0 && !previousOn && !kept && !bare) {
                paint.setColor(withAlpha(theme.text, 22));
                float thickness = Math.max(1f, dp);
                canvas.drawRect(left - thickness / 2f, height * 0.28f, left + thickness / 2f,
                        height * 0.72f, paint);
            }
            previousOn = on || kept;
            if (!known && !bare) {
                content = withAlpha(content, Math.round(255 * UNKNOWN_ALPHA));
            }
            float cx = (left + right) / 2f;
            float cy = height / 2f;
            textPaint.setColor(content);
            if (!directions) {
                if (config.fanLabels) {
                    drawCenteredLine(canvas, names[index], cx, cy);
                } else {
                    float iconMax = bare ? bareIcon(cell, height)
                            : Math.min(cell * 0.8f, height * 0.72f);
                    drawFanIcon(canvas, cx, cy,
                            iconMax * presetIconScale(index, strip.zoneCount), content);
                }
                continue;
            }
            ClimateFunction direction = WidgetConfig.FAN_DIRECTIONS[index];
            if (bare) {
                drawFunctionIcon(canvas, direction, cx, cy, bareIcon(cell, height), content);
                continue;
            }
            if (!withNames) {
                drawFunctionIcon(canvas, direction, cx, cy, icon, content);
                continue;
            }
            float width = textPaint.measureText(names[index]);
            float start = cx - (icon + iconGap + width) / 2f;
            drawFunctionIcon(canvas, direction, start + icon / 2f, cy, icon, content);
            drawCenteredLine(canvas, names[index], start + icon + iconGap + width / 2f, cy);
        }
    }

    private Rect textBounds(String text) {
        textPaint.getTextBounds(text, 0, text.length(), bounds);
        return bounds;
    }

    private void drawFanButton(Canvas canvas, float cx, float cy, float size, float iconRatio) {
        if (!config.bareButtons()) {
            paint.setShader(null);
            paint.setColor(theme.raised);
            canvas.drawCircle(cx, cy, size * 0.4f, paint);
        }
        drawFanIcon(canvas, cx, cy, size * iconRatio, theme.text);
    }

    // ---- tiles -------------------------------------------------------------------------------

    private void drawTiles(Canvas canvas, WidgetGeometry.Strip strip) {
        int columns = config.columns;
        float cellWidth = plan.tileCellWidth(columns);
        float tileWidth = cellWidth - plan.gap;
        List<ClimateFunction[]> rows = config.tileRows();
        if (strip.row.index >= rows.size()) {
            return;
        }
        ClimateFunction[] row = rows.get(strip.row.index);
        for (int column = 0; column < columns; column++) {
            ClimateFunction function = row[column];
            if (function == null) {
                continue;
            }
            float left = plan.padding + column * cellWidth;
            rect.set(left, 0f, left + tileWidth, strip.contentHeight);
            drawTile(canvas, new RectF(rect), function, function == ClimateFunction.ALL_OFF
                    ? ClimateCommands.offState(config.offTargets, state, model)
                    : ClimateCommands.tileState(function, state, model));
        }
    }

    private void drawTile(Canvas canvas, RectF tile, ClimateFunction function,
            ClimateCommands.TileState tileState) {
        boolean iconStyle = config.tileStyle == WidgetConfig.TileStyle.ICON;
        boolean withLabel = config.tileStyle == WidgetConfig.TileStyle.TILE_LABEL;
        boolean dormant = tileState.dormant;
        boolean kept = dormant && tileState.active && keptShown();
        if (dormant) {
            // A resting control never lights up; its kept choice is only outlined.
            tileState = new ClimateCommands.TileState(tileState.known, false,
                    function.kind == ClimateFunction.Kind.SELECT ? tileState.level : 0);
        }
        boolean active = tileState.active;
        float size = Math.min(tile.width(), tile.height());
        // Flattened console tiles have spare width; the glyph stack still fits their height.
        float glyphSize = config.style == WidgetConfig.Style.CONSOLE
                ? Math.min(tile.width(), tile.height() * 1.2f) : size;
        int content;
        int unlit;
        if (iconStyle) {
            content = active ? theme.litIcon(palette, function.tone, semanticTileColors)
                    : theme.text;
            unlit = withAlpha(theme.text, 56);
        } else {
            int background;
            if (active && config.filledActive) {
                background = palette.tile(function.tone, theme, semanticTileColors);
                content = palette.onTile(function.tone, theme, semanticTileColors);
                unlit = withAlpha(content, 90);
            } else if (active) {
                background = theme.softTile(palette, function.tone, semanticTileColors);
                content = theme.softContent(palette, function.tone, semanticTileColors);
                unlit = withAlpha(theme.text, 56);
            } else {
                background = theme.raised;
                content = theme.text;
                unlit = withAlpha(theme.text, 56);
            }
            float radius = size * config.tileRadiusPercent / 100f;
            paint.setShader(null);
            paint.setColor(background);
            canvas.drawRoundRect(tile, radius, radius, paint);
            if (kept) {
                drawKeptOutline(canvas, tile, radius, function.tone);
            }
        }
        if (kept && iconStyle) {
            content = withAlpha(theme.litIcon(palette, function.tone, semanticTileColors),
                    DORMANT_KEPT_ALPHA);
        } else if (kept) {
            content = withAlpha(theme.text, DORMANT_KEPT_ALPHA);
        } else if (dormant) {
            content = withAlpha(content, DORMANT_ALPHA);
        }
        if (!tileState.known) {
            content = withAlpha(content, Math.round(255 * UNKNOWN_ALPHA));
        }

        boolean indicator = function.indicatorCount() > 0;
        float glyph = glyphSize * GLYPH_RATIO * (withLabel ? 0.82f : 1f);
        float gap = glyphSize * GAP_RATIO;
        float barHeight = Math.max(2f * dp * 0.75f, glyphSize * BAR_HEIGHT_RATIO);
        float labelSize = Math.max(9f * dp, Math.min(13f * dp, size * 0.13f));
        float labelGap = size * 0.06f;
        float total = glyph + (indicator ? gap + barHeight : 0f)
                + (withLabel ? labelGap + labelSize : 0f);
        float top = tile.centerY() - total / 2f;
        float cx = tile.centerX();
        float glyphCy = top + glyph / 2f;

        int icon = function.icon(config.iconSet, tileState.level);
        if (icon == 0) {
            textPaint.setTypeface(Typeface.DEFAULT_BOLD);
            textPaint.setColor(content);
            // A glyph may hold several lines, such as ALL above OFF.
            String[] lines = function.glyph.split("\n");
            int longest = 0;
            for (String line : lines) {
                longest = Math.max(longest, line.length());
            }
            // The console sets every text glyph in one size, so MAX and AUTO match.
            boolean small = longest > 3 || config.style == WidgetConfig.Style.CONSOLE;
            textPaint.setTextSize(glyph * (lines.length > 1 ? 0.46f : small ? 0.40f : 0.48f));
            float maxWidth = tile.width() * 0.84f;
            float measured = 0f;
            for (String line : lines) {
                measured = Math.max(measured, textPaint.measureText(line));
            }
            if (measured > maxWidth) {
                textPaint.setTextSize(textPaint.getTextSize() * maxWidth / measured);
            }
            float pitch = textPaint.getTextSize() * 1.4f;
            float firstCy = glyphCy - pitch * (lines.length - 1) / 2f;
            for (int i = 0; i < lines.length; i++) {
                drawCentered(canvas, lines[i], cx, firstCy + pitch * i);
            }
        } else {
            drawIcon(canvas, icon, cx, glyphCy, glyph * function.iconScale(config.iconSet),
                    content);
        }

        float y = top + glyph;
        if (indicator) {
            y += gap;
            drawIndicator(canvas, function, tileState, cx, y, barHeight, glyphSize, content,
                    unlit);
            y += barHeight;
        }
        if (withLabel) {
            y += labelGap;
            textPaint.setTypeface(Typeface.DEFAULT);
            textPaint.setTextSize(labelSize);
            textPaint.setColor(active && !iconStyle ? content
                    : withAlpha(theme.textSecondary, tileState.known ? 255 : 110));
            String label = TextUtils.ellipsize(context.getString(function.shortRes), textPaint,
                    tile.width() * 0.92f, TextUtils.TruncateAt.END).toString();
            float width = textPaint.measureText(label);
            canvas.drawText(label, cx - width / 2f, y + labelSize * 0.8f, textPaint);
        }
    }

    private void drawIndicator(Canvas canvas, ClimateFunction function,
            ClimateCommands.TileState tileState, float cx, float top, float barHeight,
            float size, int lit, int unlit) {
        paint.setShader(null);
        if (function.kind == ClimateFunction.Kind.TOGGLE
                || function.kind == ClimateFunction.Kind.BLOW) {
            float width = size * TOGGLE_WIDTH_RATIO;
            paint.setColor(tileState.active ? lit : unlit);
            rect.set(cx - width / 2f, top, cx + width / 2f, top + barHeight);
            canvas.drawRoundRect(rect, barHeight / 2f, barHeight / 2f, paint);
            return;
        }
        int count = function.indicatorCount();
        float width = size * BAR_WIDTH_RATIO;
        float spacing = size * BAR_SPACING_RATIO;
        float total = count * width + (count - 1) * spacing;
        float left = cx - total / 2f;
        for (int index = 0; index < count; index++) {
            boolean on = index < tileState.level;
            int color = unlit;
            if (on && function.kind == ClimateFunction.Kind.SELECT) {
                color = tileState.active ? lit : withAlpha(lit, 120);
            } else if (on) {
                color = lit;
            }
            paint.setColor(color);
            rect.set(left, top, left + width, top + barHeight);
            canvas.drawRoundRect(rect, barHeight / 2f, barHeight / 2f, paint);
            left += width + spacing;
        }
    }

    // ---- helpers -----------------------------------------------------------------------------

    /** Marks the choice a resting control keeps for when its mode returns. */
    private void drawKeptOutline(Canvas canvas, RectF shape, float radius,
            ClimateFunction.Tone tone) {
        float stroke = Math.max(1.5f, 1.5f * dp);
        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(stroke);
        paint.setColor(withAlpha(palette.tile(tone, theme, semanticTileColors), 170));
        RectF inset = new RectF(shape);
        inset.inset(stroke / 2f, stroke / 2f);
        float r = Math.max(0f, radius - stroke / 2f);
        canvas.drawRoundRect(inset, r, r, paint);
        paint.setStyle(Paint.Style.FILL);
    }

    private void drawFanIcon(Canvas canvas, float cx, float cy, float size, int color) {
        drawFunctionIcon(canvas, ClimateFunction.FAN_SOFT, cx, cy, size, color);
    }

    private void drawFunctionIcon(Canvas canvas, ClimateFunction function,
            float cx, float cy, float size, int color) {
        drawIcon(canvas, function.icon(config.iconSet, 0), cx, cy,
                size * function.iconScale(config.iconSet), color);
    }

    private void drawIcon(Canvas canvas, int res, float cx, float cy, float size, int color) {
        Drawable drawable = context.getDrawable(res);
        if (drawable == null) {
            return;
        }
        drawable = drawable.mutate();
        drawable.setTint(color);
        int half = Math.round(size / 2f);
        drawable.setBounds(Math.round(cx) - half, Math.round(cy) - half,
                Math.round(cx) + half, Math.round(cy) + half);
        drawable.draw(canvas);
    }

    /** Centres a word by the font's metrics, so labels with and without descenders align. */
    private void drawCenteredLine(Canvas canvas, String text, float cx, float cy) {
        Paint.FontMetrics metrics = textPaint.getFontMetrics();
        float width = textPaint.measureText(text);
        canvas.drawText(text, cx - width / 2f, cy - (metrics.ascent + metrics.descent) / 2f,
                textPaint);
    }

    private void drawCentered(Canvas canvas, String text, float cx, float cy) {
        textPaint.getTextBounds(text, 0, text.length(), bounds);
        float width = textPaint.measureText(text);
        canvas.drawText(text, cx - width / 2f, cy - bounds.exactCenterY(), textPaint);
    }

    String formatTemperature(float value) {
        return formatTemperature(value, range);
    }

    static String formatTemperature(float value, ClimateCommands.TempRange range) {
        if (value <= range.min) {
            return "LO";
        }
        if (value >= range.max) {
            return "HI";
        }
        return String.format(Locale.US, "%.1f°", value);
    }

    private static String formatWhole(Double value) {
        return value == null ? "—" : Math.round(value) + "°";
    }

    static int withAlpha(int color, int alpha) {
        int base = Color.alpha(color) * Math.max(0, Math.min(255, alpha)) / 255;
        return (color & 0x00FFFFFF) | (base << 24);
    }
}
