package com.dannycardoso.carbcalc;

import com.dannycardoso.carbcalc.model.Activity;
import com.dannycardoso.carbcalc.model.Formula;
import com.dannycardoso.carbcalc.model.Gender;
import com.dannycardoso.carbcalc.model.ResultRow;
import com.dannycardoso.carbcalc.model.Units;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static com.dannycardoso.carbcalc.oracle.CalorieOracle.bmrKatch;
import static com.dannycardoso.carbcalc.oracle.CalorieOracle.bmrMifflin;
import static com.dannycardoso.carbcalc.oracle.CalorieOracle.maintenance;
import static com.dannycardoso.carbcalc.oracle.CalorieOracle.toCm;
import static com.dannycardoso.carbcalc.oracle.CalorieOracle.toKg;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * End-to-end tests for https://www.calculator.net/carbohydrate-calculator.html
 * Test case IDs refer to the "Test Cases" tab of the Excel test document.
 * Expected calories come from {@link com.dannycardoso.carbcalc.oracle.CalorieOracle}, not from the site.
 */
class CarbCalculatorTest extends BaseTest {

    private static final double[] CARB_SHARES = {0.40, 0.55, 0.65, 0.75};
    /**
     * kcal per gram the site uses to turn calories into grams. NOT published on the page: inferred from the
     * results (2,207 kcal x 40 % / 3.75 = 235 g) and raised as question OBS-03 in the Excel.
     */
    private static final double KCAL_PER_GRAM = 3.75;
    private static final double G_PER_OZ = 28.3495;
    private static final double G_PER_LB = 453.592;
    /** 0.5 g of gram rounding + half of the last shown digit (oz shown with 2 decimals, lb with 3). */
    private static final double OZ_TOLERANCE = 0.5 / G_PER_OZ + 0.005;
    private static final double LB_TOLERANCE = 0.5 / G_PER_LB + 0.0005;
    private static final String AGE_ERROR = "Please provide an age between 18 and 80.";

    private static final List<String> METRIC_GOALS = List.of("Weight Maintenance", "Lose 0.5 kg/week",
            "Lose 1 kg/week", "Gain 0.5 kg/week", "Gain 1 kg/week");
    private static final List<String> US_GOALS = List.of("Weight Maintenance", "Lose 1 lb/week",
            "Lose 2 lb/week", "Gain 1 lb/week", "Gain 2 lb/week");

    // ------------------------------------------------------------------ E2E 1
    @ParameterizedTest(name = "[{index}] {0} y, {1}, {2} cm, {3} kg, {4}")
    @DisplayName("E2E 1 - Metric calculation for different profiles (TC-001, 002, 004, 007)")
    @CsvSource({
            // age, gender, cm, kg, activity, hand-calculated maintenance (checks the oracle itself)
            "25, MALE,   180, 60, LIGHT,        2207",
            "25, FEMALE, 180, 60, LIGHT,        1979",
            "25, MALE,   180, 60, SEDENTARY,    1926",
            "25, MALE,   180, 60, EXTRA_ACTIVE, 3050",
    })
    void metricCalculation(int age, Gender gender, int cm, int kg, Activity activity, int handCalculated) {
        int expected = maintenance(bmrMifflin(age, gender, cm, kg), activity);
        assertEquals(handCalculated, expected, "oracle self-check");

        page.selectUnits(Units.METRIC);
        page.enterAge(String.valueOf(age));
        page.selectGender(gender);
        page.enterMetric(String.valueOf(cm), String.valueOf(kg));
        page.selectActivity(activity);
        page.calculate();

        List<ResultRow> table = page.resultTable();
        assertEquals(METRIC_GOALS, goals(table));
        assertEquals(expected, table.get(0).calories, "Weight Maintenance calories");
        assertGoalRowsAreConsistent(table);
    }

    // ------------------------------------------------------------------ E2E 2
    @Test
    @DisplayName("E2E 2 - US units use pound goals, show oz/lb and match the metric equivalent (TC-003, 018, 019, 020)")
    void usUnitsMatchMetricEquivalent() {
        int expected = maintenance(bmrMifflin(25, Gender.MALE, toCm(5, 10), toKg(160)), Activity.LIGHT);

        page.selectUnits(Units.US);
        page.enterAge("25");
        page.selectGender(Gender.MALE);
        page.enterUs("5", "10", "160");
        page.calculate();

        List<ResultRow> us = page.resultTable();
        assertEquals(US_GOALS, goals(us));
        assertEquals(expected, us.get(0).calories, "US Weight Maintenance calories");
        assertGoalRowsAreConsistent(us);
        assertOunceAndPoundConversions(us);

        // Same person in metric: 5 ft 10 in = 177.8 cm, 160 lb = 72.57 kg
        page.selectUnits(Units.METRIC);
        page.enterAge("25");
        page.selectGender(Gender.MALE);
        page.enterMetric("177.8", "72.57");
        page.calculate();

        assertEquals(us.get(0).calories, page.resultTable().get(0).calories, "US and metric results should match");
    }

    // ------------------------------------------------------------------ E2E 3
    @Test
    @DisplayName("E2E 3 - Katch-McArdle formula via Settings uses body fat % (TC-005, 022)")
    void katchMcArdleFormula() {
        int expected = maintenance(bmrKatch(60, 20), Activity.LIGHT);   // 370 + 21.6 x 48 kg = 1406.8 -> 1934

        page.selectUnits(Units.METRIC);
        page.enterAge("25");
        page.selectGender(Gender.MALE);
        page.enterMetric("180", "60");
        page.openSettings();
        page.chooseFormula(Formula.KATCH_MCARDLE, "20");
        page.calculate();

        List<ResultRow> table = page.resultTable();
        assertEquals(expected, table.get(0).calories);
        assertTrue(page.isFormulaSelected(Formula.KATCH_MCARDLE), "Katch-McArdle should stay selected");
        assertGoalRowsAreConsistent(table);
    }

    // ------------------------------------------------------------------ extra: boundaries
    @ParameterizedTest(name = "age {0} -> valid = {1}")
    @DisplayName("Age must be between 18 and 80 (TC-008 to TC-011, TC-033)")
    @CsvSource({"17, false", "17.9, false", "18, true", "80, true", "80.5, false", "81, false"})
    void ageBoundaries(String age, boolean valid) {
        page.enterAge(age);
        page.calculate();

        if (valid) {
            assertEquals("", page.errorText(), "Unexpected validation error");
            assertTrue(page.hasResultTable(), "Result table should be shown");
        } else {
            assertEquals(AGE_ERROR, page.errorText());
            assertFalse(page.hasResultTable(), "No result should be shown for an invalid age");
        }
    }

    // ------------------------------------------------------------------ extra: UI
    @Test
    @DisplayName("Clear empties the form, so Calculate shows the age error (TC-023)")
    void clearButton() {
        page.clear();

        assertAll(
                () -> assertEquals("", page.ageValue(), "age"),
                () -> assertEquals("", page.heightCmValue(), "height"),
                () -> assertEquals("", page.weightKgValue(), "weight"));

        page.calculate();
        assertEquals(AGE_ERROR, page.errorText());
    }

    @Test
    @DisplayName("'other units' opens the unit converter (TC-021)")
    void otherUnitsOpensConverter() {
        assertTrue(page.openOtherUnitsConverter(), "Unit converter frame should be displayed");
    }

    // ------------------------------------------------------------------ known defect
    @Test
    @Disabled("DEF-01: site shows -263 Calories/day for 'lose 1 kg per week'. Enable when the fix is released.")
    @DisplayName("No goal ever recommends zero or negative calories (TC-025, DEF-01)")
    void lowEnergyProfileNeverGetsNegativeCalories() {
        page.enterAge("80");
        page.selectGender(Gender.FEMALE);
        page.enterMetric("140", "30");
        page.selectActivity(Activity.SEDENTARY);
        page.calculate();

        List<Integer> calories = page.caloriesInSentenceResult();
        assertFalse(calories.isEmpty(), "Expected the sentence-style result");
        assertTrue(calories.stream().allMatch(c -> c > 0), "Calorie targets: " + calories);
    }

    // ================================================================== helpers

    private static List<String> goals(List<ResultRow> table) {
        return table.stream().map(r -> r.goal).collect(Collectors.toList());
    }

    /**
     * For every row: calories are positive, each goal is maintenance -500/-1000/+500/+1000 kcal, and
     * grams = calories x share / 3.75 (1 g tolerance because the site rounds the calories it shows).
     * assertAll reports every wrong cell, not just the first one.
     */
    private static void assertGoalRowsAreConsistent(List<ResultRow> table) {
        int maintenance = table.get(0).calories;
        int[] offsets = {0, -500, -1000, 500, 1000};
        List<Executable> checks = new ArrayList<>();
        for (int r = 0; r < table.size(); r++) {
            ResultRow row = table.get(r);
            int expectedCalories = maintenance + offsets[r];
            checks.add(() -> assertEquals(expectedCalories, row.calories, row.goal + " calories"));
            checks.add(() -> assertTrue(row.calories > 0, row.goal + " calories must be positive"));
            for (int i = 0; i < CARB_SHARES.length; i++) {
                double expectedGrams = row.calories * CARB_SHARES[i] / KCAL_PER_GRAM;
                int actual = row.grams.get(i);
                String what = String.format("%s @ %.0f%%: expected about %.1f g, page shows %d g",
                        row.goal, CARB_SHARES[i] * 100, expectedGrams, actual);
                checks.add(() -> assertTrue(Math.abs(expectedGrams - actual) <= 1.0, what));
            }
        }
        assertAll(checks);
    }

    /**
     * US cells read like "252 grams (8.88 Oz) (0.555 lb)". The site converts the unrounded grams (~251.8),
     * so the tolerance is the error from rounding the grams (0.5 g) plus rounding the shown oz/lb value.
     */
    private static void assertOunceAndPoundConversions(List<ResultRow> table) {
        Pattern us = Pattern.compile("([\\d,]+) grams \\(([\\d.]+) Oz\\) \\(([\\d.]+) lb\\)");
        List<Executable> checks = new ArrayList<>();
        for (ResultRow row : table) {
            for (String cell : row.cellTexts) {
                Matcher m = us.matcher(cell);
                if (!m.find()) {
                    checks.add(() -> assertTrue(false, "No oz/lb conversion in '" + cell + "' (" + row.goal + ")"));
                    continue;
                }
                double grams = Double.parseDouble(m.group(1).replace(",", ""));
                double oz = Double.parseDouble(m.group(2));
                double lb = Double.parseDouble(m.group(3));
                checks.add(() -> assertEquals(grams / G_PER_OZ, oz, OZ_TOLERANCE, "oz in " + cell));
                checks.add(() -> assertEquals(grams / G_PER_LB, lb, LB_TOLERANCE, "lb in " + cell));
            }
        }
        assertAll(checks);
    }
}
