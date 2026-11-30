# Carbohydrate Calculator – Selenium E2E tests

Automated end-to-end tests for <https://www.calculator.net/carbohydrate-calculator.html>,
written for the Veeva QA Engineer technical questionnaire (question 5, bonus).

**Stack:** Java 11+ · Selenium WebDriver 4 · JUnit 5 · Maven · Page Object Model · GitHub Actions (Chrome + Firefox)

## Scenarios

| Test | What it checks | Excel test cases |
|---|---|---|
| `metricCalculation` (4 profiles) | **E2E 1** – metric inputs, gender and activity → maintenance calories equal the oracle; goal rows are ±500 / ±1000 kcal; every gram value = calories × % ÷ 3.75 | TC-001, 002, 004, 007 |
| `usUnitsMatchMetricEquivalent` | **E2E 2** – US units: pound-based goals, oz/lb conversions, and the same person entered in metric gives the same result | TC-003, 018, 019, 020 |
| `katchMcArdleFormula` | **E2E 3** – open Settings, choose Katch-McArdle with 20 % body fat → result equals the Katch-McArdle oracle | TC-005, 022 |
| `ageBoundaries` (17, 17.9, 18, 80, 80.5, 81) | Boundary values and the error message | TC-008 – 011, TC-033 |
| `clearButton` | Clear empties the form; Calculate then shows the age error | TC-023 |
| `otherUnitsOpensConverter` | "other units" tab shows the unit converter | TC-021 |
| `lowEnergyProfileNeverGetsNegativeCalories` | **`@Disabled` – known defect DEF-01.** Fails today (`-263 Calories/day`); enable it when the fix ships | TC-025 |

### Where expected values come from

`oracle/CalorieOracle` implements the published Mifflin-St Jeor and Katch-McArdle equations
(BMR × activity factor) – the same formulas as the *Expected-Value Oracle* tab in the Excel file.
Tests assert the site against the oracle, not against numbers copied from the site. Each profile row
also carries a hand-calculated value that checks the oracle itself.

One value is **not** independent: the site converts calories to grams with **3.75 kcal/g**. That factor is
not published on the page; it was inferred from the results and is logged as question OBS-02.

## Run

```bash
mvn test                                  # Chrome, visible window
mvn test -Dbrowser=firefox                # chrome | firefox | edge | safari
mvn test -Dheadless=true                  # no window (CI)
mvn test -Dtest='CarbCalculatorTest#katchMcArdleFormula'   # one test
```

Selenium Manager downloads the right browser driver automatically. Reports go to
`target/surefire-reports/`; a screenshot of every failed test goes to `target/screenshots/`.

## Project layout

```
src/test/java/com/dannycardoso/carbcalc/
├── BaseTest.java                 opens / closes the browser for each test
├── CarbCalculatorTest.java       the tests
├── pages/CarbCalculatorPage.java Page Object (locators + actions + reading the result)
├── model/                        Units, Gender, Formula, Activity enums; ResultRow
├── oracle/CalorieOracle.java     expected values from the formulas
└── support/                      DriverFactory (browser choice), ScreenshotOnFailure
```

## Design notes

- Locators use the page's stable ids (`cage`, `ckg`, `cactivity`, …).
- The gender / formula radio inputs are hidden behind styled labels, so the page object clicks the `<label for=…>`.
- Clicking a unit tab or Calculate submits the form: the page object waits for the old page to go stale and the
  new one to be parsed. If the DOM is replaced while it is being read, the read is retried – only for stale-element,
  not-found and Chrome's "node does not belong to the document" errors; any other WebDriver error fails at once.
- Explicit waits only; page load strategy `EAGER` so third-party ads do not slow the tests.
- The result table is read once per check; per-cell checks use `assertAll`, so a failure lists every wrong cell.
- CI (`.github/workflows/e2e.yml`) runs on every push / pull request and on demand, on Chrome and Firefox.
  There is no scheduled run, to avoid sending automated traffic to a third-party production site.

## Defects found while testing

- **DEF-01** – a low-energy profile (80 y, female, 140 cm, 30 kg, Sedentary) is told
  "You need **-263** Calories/day to lose 1 kg per week", and "237 Calories/day … take 130 grams of carbohydrate"
  (130 g alone is ~488 kcal). Covered by the disabled test above.
- **DEF-02** – Age, Height and Weight inputs have no accessible label; "cm"/"kg" and the Clear button fail colour
  contrast (Lighthouse/axe).

Evidence is in [`evidence/`](evidence/): the DEF-01 screenshot and the Lighthouse accessibility report for DEF-02
(the `.html` file is the full report, download and open it in a browser).
The OBS-* screenshots (OBS-01, OBS-04 and OBS-05 have their own folders) come from the result pages saved during the manual run on 2026-11-28. OBS-03 has no screenshot; its values are in the TC-016 and TC-017 notes.

Details, plus open questions (OBS-*), are in the Excel file.

## About this project

Built with AI assistance (Claude), as part of my AI-assisted testing workflow; test design, review and execution by me.
