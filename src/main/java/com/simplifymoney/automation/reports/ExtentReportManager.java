package com.simplifymoney.automation.reports;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.reporter.ExtentSparkReporter;
import com.aventstack.extentreports.reporter.configuration.Theme;
import com.simplifymoney.automation.config.ConfigManager;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * ExtentReportManager — Manages HTML test report lifecycle.
 *
 * Generates a rich, interactive HTML report after test execution.
 * Report saved to: test-output/reports/
 */
@Slf4j
public class ExtentReportManager {

    private static ExtentReports extentReports;
    private static final ThreadLocal<ExtentTest> extentTest = new ThreadLocal<>();

    private ExtentReportManager() {}

    public static ExtentReports getInstance() {
        if (extentReports == null) {
            synchronized (ExtentReportManager.class) {
                if (extentReports == null) {
                    initReport();
                }
            }
        }
        return extentReports;
    }

    private static void initReport() {
        ConfigManager config = ConfigManager.getInstance();

        String timestamp  = LocalDateTime.now()
                            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm"));
        String reportPath = config.get("report.path") + "/"
                          + config.get("report.name") + "_" + timestamp + ".html";

        ExtentSparkReporter sparkReporter = new ExtentSparkReporter(reportPath);
        sparkReporter.config().setTheme(Theme.DARK);
        sparkReporter.config().setDocumentTitle("Kuber.AI Deep Think — Automation Report");
        sparkReporter.config().setReportName("Simplify Money | QA Engineer Assignment");
        sparkReporter.config().setTimeStampFormat("MMM dd, yyyy HH:mm:ss");

        extentReports = new ExtentReports();
        extentReports.attachReporter(sparkReporter);

        extentReports.setSystemInfo("Application",  "Simplify Money (Android)");
        extentReports.setSystemInfo("Feature",      "Kuber.AI Deep Think Mode QnA");
        extentReports.setSystemInfo("Automation",   "Java + Appium + TestNG");
        extentReports.setSystemInfo("Prepared By",  "Md Shahbaz Imam");
        extentReports.setSystemInfo("Platform",     "Android");

        log.info("Extent report initialized at: {}", reportPath);
    }

    public static ExtentTest createTest(String testName, String description) {
        ExtentTest test = getInstance().createTest(testName, description);
        extentTest.set(test);
        return test;
    }

    public static ExtentTest getTest() {
        return extentTest.get();
    }

    public static void flushReports() {
        if (extentReports != null) {
            extentReports.flush();
            log.info("Extent reports flushed to disk.");
        }
    }
}
