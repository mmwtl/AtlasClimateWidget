package com.mmwtl.atlasclimatewidget;

/** Car family; only the heated windscreen property differs between them. */
enum CarModel {
    /** Aspects are the opaque content box inside the studio webp, not the full canvas. */
    ATLAS(R.string.car_model_atlas, Hvac.WINDSHIELD_HEAT_ATLAS, R.drawable.car_atlas,
            830f / 352f),
    PREFACE(R.string.car_model_preface, Hvac.WINDSHIELD_HEAT_PREFACE, R.drawable.car_preface,
            675f / 270f),
    CITYRAY(R.string.car_model_cityray, Hvac.WINDSHIELD_HEAT_CITYRAY, R.drawable.car_cityray,
            794f / 345f);

    final int titleRes;
    final int windshieldHeatId;
    /** Drawable for the sensor-line vehicle card. */
    final int headerDrawableRes;
    /** Width / height of {@link #headerDrawableRes}. */
    final float headerAspect;

    CarModel(int titleRes, int windshieldHeatId, int headerDrawableRes, float headerAspect) {
        this.titleRes = titleRes;
        this.windshieldHeatId = windshieldHeatId;
        this.headerDrawableRes = headerDrawableRes;
        this.headerAspect = headerAspect;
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
