package com.simplifymoney.automation.pages;

import com.simplifymoney.automation.config.ConfigManager;
import com.simplifymoney.automation.config.DriverManager;
import com.simplifymoney.automation.utils.ScreenshotUtil;
import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.pagefactory.AppiumFieldDecorator;
import lombok.extern.slf4j.Slf4j;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.PageFactory;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

/**
 * BasePage — Parent class for all Page Object classes.
 *
 * Provides reusable helper methods:
 *  - waitForElement, click, type, getText
 *  - isElementVisible, scrollToElement
 *  - screenshot capture on failure
 *
 * Every Page Object MUST extend this class.
 */
@Slf4j
public abstract class BasePage {

    protected final AndroidDriver driver;
    protected final WebDriverWait wait;
    protected final WebDriverWait deepThinkWait;
    protected final ConfigManager config;

    protected BasePage() {
        this.driver  = DriverManager.getDriver();
        this.config  = ConfigManager.getInstance();
        this.wait    = DriverManager.getWait();
        this.deepThinkWait = DriverManager.getWait(
            config.getInt("timeout.deep.think")
        );

        // Initialize @FindBy / @AndroidFindBy annotations
        PageFactory.initElements(
            new AppiumFieldDecorator(driver, Duration.ofSeconds(10)), this
        );
    }

    // ── Wait Helpers ─────────────────────────────────────────

    protected WebElement waitForVisible(By locator) {
        log.debug("Waiting for element: {}", locator);
        return wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    protected WebElement waitForVisible(By locator, int seconds) {
        return DriverManager.getWait(seconds)
               .until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    protected WebElement waitForClickable(By locator) {
        return wait.until(ExpectedConditions.elementToBeClickable(locator));
    }

    protected boolean waitForTextPresent(By locator, String text, int seconds) {
        try {
            return DriverManager.getWait(seconds)
                   .until(ExpectedConditions.textToBePresentInElementLocated(locator, text));
        } catch (Exception e) {
            return false;
        }
    }

    // ── Action Helpers ────────────────────────────────────────

    protected void click(By locator) {
        log.debug("Clicking: {}", locator);
        waitForClickable(locator).click();
    }

    protected void click(WebElement element) {
        wait.until(ExpectedConditions.elementToBeClickable(element)).click();
    }

    protected void type(By locator, String text) {
        log.debug("Typing '{}' into: {}", text, locator);
        WebElement el = waitForVisible(locator);
        el.clear();
        el.sendKeys(text);
    }

    protected void type(WebElement element, String text) {
        wait.until(ExpectedConditions.visibilityOf(element)).clear();
        element.sendKeys(text);
    }

    protected String getText(By locator) {
        return waitForVisible(locator).getText().trim();
    }

    protected String getText(WebElement element) {
        return wait.until(ExpectedConditions.visibilityOf(element)).getText().trim();
    }

    // ── Visibility Checks ─────────────────────────────────────

    protected boolean isElementVisible(By locator) {
        try {
            return driver.findElement(locator).isDisplayed();
        } catch (Exception e) {
            return false;
        }
    }

    protected boolean isElementVisible(By locator, int timeoutSeconds) {
        try {
            DriverManager.getWait(timeoutSeconds)
                         .until(ExpectedConditions.visibilityOfElementLocated(locator));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // ── Scroll ────────────────────────────────────────────────

    protected void scrollDown() {
        driver.executeScript("mobile: scrollGesture", new java.util.HashMap<String, Object>() {{
            put("left", 100);
            put("top", 1000);
            put("width", 200);
            put("height", 800);
            put("direction", "down");
            put("percent", 0.75);
        }});
    }

    protected void scrollUp() {
        driver.executeScript("mobile: scrollGesture", new java.util.HashMap<String, Object>() {{
            put("left", 100);
            put("top", 200);
            put("width", 200);
            put("height", 800);
            put("direction", "up");
            put("percent", 0.75);
        }});
    }

    // ── Screenshot ────────────────────────────────────────────

    protected String captureScreenshot(String testName) {
        return ScreenshotUtil.capture(driver, testName);
    }

    // ── Keyboard ─────────────────────────────────────────────

    protected void hideKeyboard() {
        try {
            driver.hideKeyboard();
        } catch (Exception e) {
            log.debug("Keyboard not visible or already hidden.");
        }
    }
}
