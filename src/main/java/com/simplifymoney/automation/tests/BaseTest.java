package com.simplifymoney.automation.tests;

import com.aventstack.extentreports.Status;
import com.simplifymoney.automation.config.ConfigManager;
import com.simplifymoney.automation.config.DriverManager;
import com.simplifymoney.automation.listeners.TestListener;
import com.simplifymoney.automation.pages.LoginPage;
import com.simplifymoney.automation.reports.ExtentReportManager;
import lombok.extern.slf4j.Slf4j;
import org.testng.annotations.AfterSuite;
import org.testng.annotations.BeforeSuite;
import org.testng.annotations.Listeners;

/**
 * BaseTest — Parent class for all test classes.
 *
 * Responsibilities:
 *  - Initialize AndroidDriver before suite
 *  - Perform login once before all tests run
 *  - Tear down driver after suite
 *  - Provide log() helper for ExtentReports
 */
@Slf4j
@Listeners(TestListener.class)
public abstract class BaseTest {

    protected final ConfigManager config = ConfigManager.getInstance();

    @BeforeSuite(alwaysRun = true)
    public void suiteSetUp() {
        log.info("═══════════════════════════════════════");
        log.info("  Kuber.AI Automation Suite — Starting  ");
        log.info("═══════════════════════════════════════");

        // 1. Initialize Appium driver
        DriverManager.initDriver();

        // 2. Login once for the entire suite
        performLogin();

        log.info("Suite setup complete. Tests starting...");
    }

    @AfterSuite(alwaysRun = true)
    public void suiteTearDown() {
        log.info("═══════════════════════════════════════");
        log.info("  Kuber.AI Automation Suite — Finished  ");
        log.info("═══════════════════════════════════════");

        DriverManager.quitDriver();
        ExtentReportManager.flushReports();
    }

    // ── Protected Helpers ─────────────────────────────────────

    protected void log(Status status, String message) {
        ExtentReportManager.getTest().log(status, message);
        if (status == Status.FAIL) {
            log.error(message);
        } else {
            log.info(message);
        }
    }

    protected void logPass(String message) {
        log(Status.PASS, message);
    }

    protected void logFail(String message) {
        log(Status.FAIL, message);
    }

    protected void logInfo(String message) {
        log(Status.INFO, message);
    }

    // ── Private ───────────────────────────────────────────────

    private void performLogin() {
        log.info("Performing initial login...");
        LoginPage loginPage = new LoginPage();

        // If already logged in (app persists session), skip login
        if (!loginPage.isLoginPageDisplayed()) {
            log.info("User already logged in. Skipping login step.");
            return;
        }

        loginPage.login(
            config.get("test.user.phone"),
            config.get("test.user.otp")
        );
        log.info("Login completed.");
    }
}
