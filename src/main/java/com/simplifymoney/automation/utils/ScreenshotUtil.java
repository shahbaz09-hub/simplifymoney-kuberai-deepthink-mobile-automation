package com.simplifymoney.automation.utils;

import com.simplifymoney.automation.config.ConfigManager;
import io.appium.java_client.android.AndroidDriver;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FileUtils;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;

import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * ScreenshotUtil — Captures and saves screenshots during test execution.
 *
 * Screenshots are saved to: test-output/screenshots/
 * Filename format: testName_YYYY-MM-DD_HH-mm-ss.png
 */
@Slf4j
public class ScreenshotUtil {

    private static final DateTimeFormatter FORMATTER =
        DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");

    private ScreenshotUtil() {}

    /**
     * Capture screenshot and save to configured path.
     *
     * @param driver   AndroidDriver instance
     * @param testName descriptive name for the screenshot
     * @return absolute path of saved screenshot, or empty string on failure
     */
    public static String capture(AndroidDriver driver, String testName) {
        if (!ConfigManager.getInstance().getBoolean("screenshot.on.failure")
            && !ConfigManager.getInstance().getBoolean("screenshot.on.pass")) {
            return "";
        }

        try {
            File srcFile = ((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE);

            String timestamp = LocalDateTime.now().format(FORMATTER);
            String filename  = testName + "_" + timestamp + ".png";

            String screenshotDir = ConfigManager.getInstance().get("screenshot.path");
            File destFile = new File(screenshotDir + File.separator + filename);

            FileUtils.copyFile(srcFile, destFile);

            log.info("Screenshot saved: {}", destFile.getAbsolutePath());
            return destFile.getAbsolutePath();

        } catch (IOException e) {
            log.warn("Failed to save screenshot for '{}': {}", testName, e.getMessage());
            return "";
        }
    }
}
