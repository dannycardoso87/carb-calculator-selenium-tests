package com.dannycardoso.carbcalc;

import com.dannycardoso.carbcalc.pages.CarbCalculatorPage;
import com.dannycardoso.carbcalc.support.DriverFactory;
import com.dannycardoso.carbcalc.support.ScreenshotOnFailure;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.openqa.selenium.WebDriver;

/** Opens a fresh browser on the calculator before each test and closes it afterwards. */
@ExtendWith(ScreenshotOnFailure.class)
public abstract class BaseTest {

    private WebDriver driver;
    protected CarbCalculatorPage page;

    @BeforeEach
    void openBrowser() {
        driver = DriverFactory.create();
        page = new CarbCalculatorPage(driver).open();
    }

    @AfterEach
    void closeBrowser() {
        if (driver != null) driver.quit();
    }

    public WebDriver driver() {
        return driver;
    }
}
