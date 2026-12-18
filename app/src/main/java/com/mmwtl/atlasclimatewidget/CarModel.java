package com.mmwtl.atlasclimatewidget;

/** Car family; only the heated windscreen property differs between them. */
enum CarModel {
    /** Source rectangles exclude the transparent margins in the nodpi WebPs. */
    ATLAS(R.string.car_model_atlas, Hvac.WINDSHIELD_HEAT_ATLAS, R.drawable.car_atlas,
            34, 139, 830, 352),
    PREFACE(R.string.car_model_preface, Hvac.WINDSHIELD_HEAT_PREFACE, R.drawable.car_preface,
            25, 139, 675, 270),
    CITYRAY(R.string.car_model_cityray, Hvac.WINDSHIELD_HEAT_CITYRAY, R.drawable.car_cityray,
            22, 144, 794, 345);

    final int titleRes;
    final int windshieldHeatId;
    /** Drawable for the sensor-line vehicle card. */
    final int headerDrawableRes;
    final int headerLeft, headerTop, headerWidth, headerHeight;
    final float headerAspect;

    CarModel(int titleRes, int windshieldHeatId, int headerDrawableRes,
            int left, int top, int width, int height) {
        this.titleRes = titleRes;
        this.windshieldHeatId = windshieldHeatId;
        this.headerDrawableRes = headerDrawableRes;
        headerLeft = left;
        headerTop = top;
        headerWidth = width;
        headerHeight = height;
        headerAspect = width / (float) height;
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
