package com.dannycardoso.carbcalc.model;

/** Unit tabs of the calculator. {@code formValue} is what the hidden field "ctype" holds. */
public enum Units {
    US("standard", "US Units"),
    METRIC("metric", "Metric Units");

    public final String formValue;
    public final String tabText;

    Units(String formValue, String tabText) {
        this.formValue = formValue;
        this.tabText = tabText;
    }
}
