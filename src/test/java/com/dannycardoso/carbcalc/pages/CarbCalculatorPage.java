package com.dannycardoso.carbcalc.pages;

import com.dannycardoso.carbcalc.model.Activity;
import com.dannycardoso.carbcalc.model.Formula;
import com.dannycardoso.carbcalc.model.Gender;
import com.dannycardoso.carbcalc.model.ResultRow;
import com.dannycardoso.carbcalc.model.Units;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Page Object for https://www.calculator.net/carbohydrate-calculator.html */
public class CarbCalculatorPage {

    public static final String URL = "https://www.calculator.net/carbohydrate-calculator.html";

    // Inputs (stable ids/names from the page source)
    private static final By AGE = By.id("cage");
    private static final By HEIGHT_FEET = By.id("cheightfeet");
    private static final By HEIGHT_INCHES = By.id("cheightinch");
    private static final By WEIGHT_POUNDS = By.id("cpound");
    private static final By HEIGHT_CM = By.id("cheightmeter");
    private static final By WEIGHT_KG = By.id("ckg");
    private static final By ACTIVITY = By.id("cactivity");
    private static final By UNIT_TYPE = By.id("ctype");           // hidden field: "metric" | "standard"
    private static final By SETTINGS_TOGGLE = By.cssSelector("#ccsettingtitle a");
    private static final By SETTINGS_CONTENT = By.id("ccsettingcontent");
    private static final By BODY_FAT = By.name("cfatpct");
    private static final By CALCULATE = By.cssSelector("input[type='submit'][value='Calculate']");
    private static final By CLEAR = By.cssSelector("input[type='button'][value='Clear']");
    private static final By UNIT_CONVERTER_FRAME = By.cssSelector("#ucframe iframe");

    // Output
    private static final By RESULT_ROWS = By.cssSelector("table.cinfoT tr");
    private static final By RESULT_TITLE = By.cssSelector("h2.h2result");
    private static final By ERROR = By.xpath("//font[@color='red']");

    private static final Pattern NUMBER = Pattern.compile("-?[\\d,]+");

    private final WebDriver driver;
    private final WebDriverWait wait;

    public CarbCalculatorPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(20));
    }

    public CarbCalculatorPage open() {
        driver.get(URL);
        wait.until(ExpectedConditions.visibilityOfElementLocated(AGE));
        return this;
    }

    // ------------------------------------------------------------------ inputs

    /** Clicking a unit tab re-submits the form, so we wait for the new page. */
    public void selectUnits(Units units) {
        if (units.formValue.equals(driver.findElement(UNIT_TYPE).getDomProperty("value"))) {
            return;
        }
        WebElement oldAge = driver.findElement(AGE);
        clickTab(units.tabText);
        wait.until(ExpectedConditions.stalenessOf(oldAge));
        waitForNewPage(units == Units.US ? WEIGHT_POUNDS : WEIGHT_KG);
    }

    public void enterAge(String age) {
        type(AGE, age);
    }

    /** The real radio input is hidden behind a styled label, so we click the label. */
    public void selectGender(Gender gender) {
        clickLabelFor(gender.radioId);
    }

    public void enterMetric(String cm, String kg) {
        type(HEIGHT_CM, cm);
        type(WEIGHT_KG, kg);
    }

    public void enterUs(String feet, String inches, String pounds) {
        type(HEIGHT_FEET, feet);
        type(HEIGHT_INCHES, inches);
        type(WEIGHT_POUNDS, pounds);
    }

    /** Option values are the activity factors (1.2, 1.375 ...). */
    public void selectActivity(Activity activity) {
        new Select(driver.findElement(ACTIVITY)).selectByValue(String.valueOf(activity.factor));
    }

    public void openSettings() {
        if (!driver.findElement(SETTINGS_CONTENT).isDisplayed()) {
            driver.findElement(SETTINGS_TOGGLE).click();
        }
        wait.until(ExpectedConditions.visibilityOfElementLocated(SETTINGS_CONTENT));
    }

    public void chooseFormula(Formula formula, String bodyFatPercent) {
        clickLabelFor(formula.radioId);
        if (formula == Formula.KATCH_MCARDLE) {
            type(BODY_FAT, bodyFatPercent);
        }
    }

    public boolean isFormulaSelected(Formula formula) {
        return driver.findElement(By.id(formula.radioId)).isSelected();
    }

    public void calculate() {
        WebElement button = driver.findElement(CALCULATE);
        scrollIntoView(button);
        button.click();
        wait.until(ExpectedConditions.stalenessOf(button));
        waitForNewPage(AGE);
    }

    public void clear() {
        WebElement button = driver.findElement(CLEAR);
        scrollIntoView(button);
        button.click();
    }

    /** "other units" does not submit; it shows a unit-converter iframe. */
    public boolean openOtherUnitsConverter() {
        clickTab("Other Units");
        WebElement frame = wait.until(ExpectedConditions.visibilityOfElementLocated(UNIT_CONVERTER_FRAME));
        return frame.getDomAttribute("src").contains("converter");
    }

    public String ageValue() {
        return driver.findElement(AGE).getDomProperty("value");
    }

    public String heightCmValue() {
        return driver.findElement(HEIGHT_CM).getDomProperty("value");
    }

    public String weightKgValue() {
        return driver.findElement(WEIGHT_KG).getDomProperty("value");
    }

    // ------------------------------------------------------------------ outputs

    public boolean hasResultTable() {
        return retryOnDomSwap(() -> !driver.findElements(RESULT_ROWS).isEmpty());
    }

    public String errorText() {
        return retryOnDomSwap(() -> {
            List<WebElement> errors = driver.findElements(ERROR);
            return errors.isEmpty() ? "" : errors.get(0).getText().trim();
        });
    }

    /**
     * Reads the whole result table once. Cell texts look like "2,207 Calories" and
     * "235 grams" (metric) or "252 grams (8.88 Oz) (0.555 lb)" (US). Header row skipped.
     */
    public List<ResultRow> resultTable() {
        wait.until(ExpectedConditions.visibilityOfElementLocated(RESULT_ROWS));
        return retryOnDomSwap(() -> {
            List<ResultRow> rows = new ArrayList<>();
            List<WebElement> trs = driver.findElements(RESULT_ROWS);
            for (int i = 1; i < trs.size(); i++) {
                List<String> cells = new ArrayList<>();
                for (WebElement td : trs.get(i).findElements(By.tagName("td"))) {
                    cells.add(td.getText().replace(' ', ' ').replaceAll("\\s+", " ").trim());
                }
                List<Integer> grams = new ArrayList<>();
                for (int c = 2; c < cells.size(); c++) {
                    grams.add(firstInt(cells.get(c)));
                }
                rows.add(new ResultRow(cells.get(0), firstInt(cells.get(1)), grams, cells.subList(2, cells.size())));
            }
            return rows;
        });
    }

    /**
     * For low-energy profiles the site shows sentences instead of a table:
     * "You need 737 Calories/day to maintain your weight ...". Returns every calorie figure in that text.
     */
    public List<Integer> caloriesInSentenceResult() {
        String text = retryOnDomSwap(() -> {
            WebElement title = driver.findElement(RESULT_TITLE);
            return title.findElement(By.xpath("..")).getText();
        });
        Matcher m = Pattern.compile("You need (-?[\\d,]+) Calories/day").matcher(text);
        List<Integer> calories = new ArrayList<>();
        while (m.find()) {
            calories.add(Integer.parseInt(m.group(1).replace(",", "")));
        }
        return calories;
    }

    // ------------------------------------------------------------------ helpers

    private void clickTab(String text) {
        driver.findElement(By.xpath("//div[@id='topmenu']//a[translate(normalize-space(.),"
                + "'ABCDEFGHIJKLMNOPQRSTUVWXYZ','abcdefghijklmnopqrstuvwxyz')='" + text.toLowerCase() + "']")).click();
    }

    /**
     * After a form submit the browser swaps documents. Wait until the new document has been parsed
     * and the given element is visible.
     */
    private void waitForNewPage(By readyElement) {
        wait.until(d -> retryOnDomSwap(() ->
                !"loading".equals(((JavascriptExecutor) d).executeScript("return document.readyState"))
                        && d.findElement(readyElement).isDisplayed()));
    }

    /**
     * Retries an action a few times if the page is replaced while we read it. Only these errors are retried:
     * stale element, element not found yet, and Chrome's "Node ... does not belong to the document".
     * Any other WebDriver error (e.g. a dead browser session) fails immediately.
     */
    private <T> T retryOnDomSwap(Supplier<T> action) {
        RuntimeException last = null;
        for (int attempt = 1; attempt <= 5; attempt++) {
            try {
                return action.get();
            } catch (StaleElementReferenceException | NoSuchElementException e) {
                last = e;
            } catch (WebDriverException e) {
                if (e.getMessage() == null || !e.getMessage().contains("does not belong to the document")) {
                    throw e;
                }
                last = e;
            }
            pause(300);
        }
        throw last;
    }

    private static void pause(long millis) {
        try {
            Thread.sleep(millis); // short back-off between retries only, never used as a wait for the UI
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void clickLabelFor(String inputId) {
        WebElement label = driver.findElement(By.cssSelector("label[for='" + inputId + "']"));
        scrollIntoView(label);
        label.click();
    }

    private void type(By locator, String value) {
        WebElement el = driver.findElement(locator);
        scrollIntoView(el);
        el.clear();
        el.sendKeys(value);
    }

    private void scrollIntoView(WebElement el) {
        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block:'center'});", el);
    }

    private static int firstInt(String text) {
        Matcher m = NUMBER.matcher(text);
        if (!m.find()) throw new AssertionError("No number in '" + text + "'");
        return Integer.parseInt(m.group().replace(",", ""));
    }
}
