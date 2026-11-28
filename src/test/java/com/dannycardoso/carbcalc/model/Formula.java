package com.dannycardoso.carbcalc.model;

/** BMR estimation formula in the Settings section. */
public enum Formula {
    MIFFLIN_ST_JEOR("cformula1"),
    KATCH_MCARDLE("cformula2");

    /** id of the radio input on the page */
    public final String radioId;

    Formula(String radioId) {
        this.radioId = radioId;
    }
}
