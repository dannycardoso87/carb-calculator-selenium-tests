package com.dannycardoso.carbcalc.support;

import org.openqa.selenium.PageLoadStrategy;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.openqa.selenium.safari.SafariDriver;

import java.time.Duration;

/**
 * Creates the WebDriver chosen with -Dbrowser=chrome|firefox|edge|safari (default chrome).
 * Page load strategy is EAGER: tests continue when the DOM is ready instead of waiting for ads.
 * -Dheadless=true runs without a window (used in CI). Selenium Manager downloads the driver binaries.
 */
public final class DriverFactory {

    private DriverFactory() {
    }

    public static WebDriver create() {
        String browser = System.getProperty("browser", "chrome");
        if (browser == null || browser.isBlank() || browser.startsWith("${")) {
            browser = "chrome";
        }
        boolean headless = Boolean.parseBoolean(System.getProperty("headless", "false"));

        WebDriver driver;
        switch (browser.toLowerCase()) {
            case "firefox": {
                FirefoxOptions o = new FirefoxOptions();
                o.setPageLoadStrategy(PageLoadStrategy.EAGER); // do not wait for ads/trackers
                if (headless) o.addArguments("-headless");
                driver = new FirefoxDriver(o);
                break;
            }
            case "edge": {
                EdgeOptions o = new EdgeOptions();
                o.setPageLoadStrategy(PageLoadStrategy.EAGER); // do not wait for ads/trackers
                if (headless) o.addArguments("--headless=new");
                driver = new EdgeDriver(o);
                break;
            }
            case "safari":
                driver = new SafariDriver();
                break;
            default: {
                ChromeOptions o = new ChromeOptions();
                o.setPageLoadStrategy(PageLoadStrategy.EAGER); // do not wait for ads/trackers
                if (headless) o.addArguments("--headless=new");
                o.addArguments("--window-size=1366,900");
                driver = new ChromeDriver(o);
            }
        }
        driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(60));
        return driver;
    }
}
