package com.mmwtl.atlasclimatewidget;

/** First finish of each model is the default for layouts without a matching colour. */
enum CarModel {
    ATLAS(R.string.car_model_atlas, Hvac.WINDSHIELD_HEAT_ATLAS, 0, 0, 900, 372,
            new Finish("Starry Blue", 0xFF7886C7, R.drawable.car_atlas_blue),
            new Finish("Moonlight White", 0xFFF4F4F4, R.drawable.car_atlas_white),
            new Finish("Orion Silver", 0xFFB7BFCB, R.drawable.car_atlas_silver),
            new Finish("Racing Green", 0xFF367668, R.drawable.car_atlas_green),
            new Finish("Unbounded Black", 0xFF161719, R.drawable.car_atlas_black)),
    PREFACE(R.string.car_model_preface, Hvac.WINDSHIELD_HEAT_PREFACE, 26, 56, 392, 161,
            new Finish("Crystal White", 0xFFF4F4F4, R.drawable.car_preface_white),
            new Finish("Light Grey", 0xFFABC0D2, R.drawable.car_preface_blue),
            new Finish("Basalt Grey", 0xFF66676E, R.drawable.car_preface_grey),
            new Finish("Diamond Purple", 0xFF9B9AC1, R.drawable.car_preface_purple),
            new Finish("Moss Green", 0xFF648373, R.drawable.car_preface_green),
            new Finish("Jet Black", 0xFF161719, R.drawable.car_preface_black)),
    CITYRAY(R.string.car_model_cityray, Hvac.WINDSHIELD_HEAT_CITYRAY, 0, 0, 858, 378,
            new Finish("Aurora Blue", 0xFF78AFDF, R.drawable.car_cityray_blue),
            new Finish("Crystal White", 0xFFF4F4F4, R.drawable.car_cityray_white),
            new Finish("Satin Silver", 0xFFB1B6BE, R.drawable.car_cityray_silver),
            new Finish("Magnetic Grey", 0xFF525860, R.drawable.car_cityray_grey));

    static final class Finish {
        final String name;
        final int color;
        final int drawable;

        Finish(String name, int color, int drawable) {
            this.name = name;
            this.color = color;
            this.drawable = drawable;
        }
    }

    final int titleRes;
    final int windshieldHeatId;
    final Finish[] finishes;
    final int headerLeft, headerTop, headerWidth, headerHeight;
    final float headerAspect;

    CarModel(int titleRes, int windshieldHeatId, int left, int top, int width, int height,
            Finish... finishes) {
        this.titleRes = titleRes;
        this.windshieldHeatId = windshieldHeatId;
        this.finishes = finishes;
        headerLeft = left;
        headerTop = top;
        headerWidth = width;
        headerHeight = height;
        headerAspect = width / (float) height;
    }

    Finish finish(String name) {
        for (Finish finish : finishes) {
            if (finish.name.equals(name)) {
                return finish;
            }
        }
        return finishes[0];
    }

    static CarModel fromName(String name) {
        for (CarModel model : values()) {
            if (model.name().equals(name)) {
                return model;
            }
        }
        return ATLAS;
    }
}
