package com.dannycardoso.carbcalc.oracle;

import com.dannycardoso.carbcalc.model.Activity;
import com.dannycardoso.carbcalc.model.Gender;

/**
 * Independent source of expected values (same formulas as the "Expected-Value Oracle" tab in the Excel file).
 * Tests compare the site against this class instead of against numbers copied from the site.
 */
public final class CalorieOracle {

    public static final double CM_PER_INCH = 2.54;
    public static final double KG_PER_POUND = 0.45359237;

    private CalorieOracle() {
    }

    /** Mifflin-St Jeor: 10 W + 6.25 H - 5 A + 5 (male) / -161 (female). */
    public static double bmrMifflin(double age, Gender gender, double heightCm, double weightKg) {
        return 10 * weightKg + 6.25 * heightCm - 5 * age + (gender == Gender.MALE ? 5 : -161);
    }

    /** Katch-McArdle: 370 + 21.6 x lean body mass (kg). Age and gender are not used. */
    public static double bmrKatch(double weightKg, double bodyFatPercent) {
        return 370 + 21.6 * weightKg * (1 - bodyFatPercent / 100);
    }

    /** Daily calories to maintain weight, rounded like the site (half up). */
    public static int maintenance(double bmr, Activity activity) {
        // small epsilon so 3049.4999999 (floating point) rounds the same way as 3049.5
        return (int) Math.round(bmr * activity.factor + 1e-9);
    }

    public static double toCm(int feet, int inches) {
        return (feet * 12 + inches) * CM_PER_INCH;
    }

    public static double toKg(double pounds) {
        return pounds * KG_PER_POUND;
    }
}
