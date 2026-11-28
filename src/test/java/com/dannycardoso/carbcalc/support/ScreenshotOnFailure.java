package com.dannycardoso.carbcalc.support;

import com.dannycardoso.carbcalc.BaseTest;
import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/** Saves a PNG to target/screenshots when a test fails (runs before @AfterEach closes the browser). */
public class ScreenshotOnFailure implements AfterTestExecutionCallback {

    @Override
    public void afterTestExecution(ExtensionContext context) throws IOException {
        if (context.getExecutionException().isEmpty()) return;
        Object test = context.getRequiredTestInstance();
        if (!(test instanceof BaseTest)) return;
        WebDriver driver = ((BaseTest) test).driver();
        if (driver == null) return;
        byte[] png = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
        Path dir = Paths.get("target", "screenshots");
        Files.createDirectories(dir);
        String name = context.getDisplayName().replaceAll("[^A-Za-z0-9._-]+", "_");
        Files.write(dir.resolve(name + ".png"), png);
    }
}
