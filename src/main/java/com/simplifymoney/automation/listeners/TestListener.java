package com.simplifymoney.automation.listeners;

import com.aventstack.extentreports.MediaEntityBuilder;
import com.aventstack.extentreports.Status;
import com.simplifymoney.automation.config.DriverManager;
import com.simplifymoney.automation.reports.ExtentReportManager;
import com.simplifymoney.automation.utils.ScreenshotUtil;
import lombok.extern.slf4j.Slf4j;
import org.testng.ITestContext;
import org.testng.ITestListener;
import org.testng.ITestResult;

/**
 * TestListener — TestNG listener that hooks into test lifecycle events.
 *
 * Automatically:
 *  - Creates ExtentTest entry on test start
 *  - Captures screenshot on test failure
 *  - Marks tests PASS / FAIL / SKIP in HTML report
 *  - Flushes report after suite completion
 */
@Slf4j
public class TestListener implements ITestListener {

    @Override
    public void onTestStart(ITestResult result) {
        String testName = result.getMethod().getMethodName();
        String description = result.getMethod().getDescription();

        log.info("▶ TEST STARTED: {}", testName);
        ExtentReportManager.createTest(testName,
            description != null ? description : "Kuber.AI Deep Think Mode Test");
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        log.info("✅ TEST PASSED: {}", result.getMethod().getMethodName());
        ExtentReportManager.getTest().log(Status.PASS, "Test passed successfully.");
    }

    @Override
    public void onTestFailure(ITestResult result) {
        String testName = result.getMethod().getMethodName();
        log.error("❌ TEST FAILED: {} | Reason: {}",
                  testName, result.getThrowable().getMessage());

        ExtentReportManager.getTest().log(Status.FAIL,
            "Test failed: " + result.getThrowable().getMessage());

        // Auto-capture screenshot on failure
        try {
            if (DriverManager.getDriver() != null) {
                String screenshotPath = ScreenshotUtil.capture(
                    DriverManager.getDriver(), "FAILED_" + testName
                );
                if (!screenshotPath.isEmpty()) {
                    ExtentReportManager.getTest().fail(
                        "Screenshot at failure:",
                        MediaEntityBuilder.createScreenCaptureFromPath(screenshotPath).build()
                    );
                }
            }
        } catch (Exception e) {
            log.warn("Could not attach screenshot to report: {}", e.getMessage());
        }
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        log.warn("⏭ TEST SKIPPED: {}", result.getMethod().getMethodName());
        
        // If the test was skipped due to a BeforeSuite/BeforeClass failure, onTestStart is never called.
        // We must ensure the ExtentTest instance is created before logging.
        if (ExtentReportManager.getTest() == null) {
            String testName = result.getMethod().getMethodName();
            String description = result.getMethod().getDescription();
            ExtentReportManager.createTest(testName, description != null ? description : "Skipped Test");
        }
        
        ExtentReportManager.getTest().log(Status.SKIP,
            "Test skipped: " + (result.getThrowable() != null ? result.getThrowable().getMessage() : "Unknown reason"));
    }

    @Override
    public void onFinish(ITestContext context) {
        log.info("Test suite finished. Flushing reports...");
        ExtentReportManager.flushReports();
        log.info("Report available at: test-output/reports/");
    }
}
