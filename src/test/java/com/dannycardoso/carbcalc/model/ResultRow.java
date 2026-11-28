package com.dannycardoso.carbcalc.model;

import java.util.List;

/**
 * One row of the result table, e.g. goal "Lose 0.5 kg/week", calories 1707,
 * grams [182, 250, 296, 341] for 40/55/65/75 %, and the raw cell texts (US cells also show oz and lb).
 */
public final class ResultRow {
    public final String goal;
    public final int calories;
    public final List<Integer> grams;
    public final List<String> cellTexts;

    public ResultRow(String goal, int calories, List<Integer> grams, List<String> cellTexts) {
        this.goal = goal;
        this.calories = calories;
        this.grams = grams;
        this.cellTexts = cellTexts;
    }

    @Override
    public String toString() {
        return goal + " " + calories + " kcal " + grams;
    }
}
