package com.dannycardoso.carbcalc.model;

public enum Gender {
    MALE("csex1"),
    FEMALE("csex2");

    /** id of the radio input on the page */
    public final String radioId;

    Gender(String radioId) {
        this.radioId = radioId;
    }
}
