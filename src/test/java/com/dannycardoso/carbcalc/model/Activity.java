package com.dannycardoso.carbcalc.model;

/** Activity dropdown: visible label prefix and the multiplier the page uses as option value. */
public enum Activity {
    SEDENTARY("Sedentary", 1.2),
    LIGHT("Light", 1.375),
    MODERATE("Moderate", 1.465),
    ACTIVE("Active", 1.55),
    VERY_ACTIVE("Very Active", 1.725),
    EXTRA_ACTIVE("Extra Active", 1.9);

    public final String label;
    public final double factor;

    Activity(String label, double factor) {
        this.label = label;
        this.factor = factor;
    }
}
