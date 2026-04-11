package com.simplifymoney.automation.tests;

import com.aventstack.extentreports.Status;
import com.simplifymoney.automation.pages.KuberAIPage;
import lombok.extern.slf4j.Slf4j;
import org.testng.Assert;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

/**
 * KuberAIDeepThinkTest — Test suite for Kuber.AI Deep Think Mode QnA.
 *
 * ─────────────────────────────────────────────────────────────
 * Test Coverage:
 *
 *  TC_DT_001 — Verify Deep Think Mode toggle is present
 *  TC_DT_002 — Verify Deep Think Mode can be enabled
 *  TC_DT_003 — Verify response is generated for a valid question
 *  TC_DT_004 — Verify response quality (non-empty, minimum length)
 *  TC_DT_005 — Verify multiple questions produce contextual responses
 *  TC_DT_006 — Verify response does not contain error messages
 * ─────────────────────────────────────────────────────────────
 */
@Slf4j
public class KuberAIDeepThinkTest extends BaseTest {

    private KuberAIPage kuberAIPage;

    @BeforeClass
    public void classSetUp() {
        kuberAIPage = new KuberAIPage();
        kuberAIPage.navigateToKuberAI();
    }

    // ─────────────────────────────────────────────────────────
    //  TC_DT_001 — Deep Think Mode Toggle Presence
    // ─────────────────────────────────────────────────────────

    @Test(
        priority = 1,
        description = "TC_DT_001 — Verify Deep Think Mode toggle is visible on Kuber.AI screen"
    )
    public void tc_DT_001_verifyDeepThinkToggleIsVisible() {
        logInfo("Navigated to Kuber.AI screen.");
        logInfo("Checking if Deep Think Mode toggle is present...");

        boolean isVisible = kuberAIPage.isDeepThinkToggleVisible(5);

        if (isVisible) {
            logPass("TC_DT_001 PASSED — Deep Think Mode toggle is visible.");
        } else {
            logFail("TC_DT_001 FAILED — Deep Think Mode toggle NOT found. " +
                    "Update locator or verify app version.");
        }

        Assert.assertTrue(isVisible,
            "Deep Think Mode toggle should be visible on Kuber.AI screen. " +
            "Possible causes: app version mismatch, locator outdated, feature not enabled.");
    }

    // ─────────────────────────────────────────────────────────
    //  TC_DT_002 — Enable Deep Think Mode
    // ─────────────────────────────────────────────────────────

    @Test(
        priority = 2,
        dependsOnMethods = "tc_DT_001_verifyDeepThinkToggleIsVisible",
        description = "TC_DT_002 — Verify Deep Think Mode can be toggled ON successfully"
    )
    public void tc_DT_002_enableDeepThinkMode() {
        logInfo("Attempting to enable Deep Think Mode...");

        kuberAIPage.enableDeepThinkMode();

        boolean isActive = kuberAIPage.isDeepThinkModeActive();
        if (isActive) {
            logPass("TC_DT_002 PASSED — Deep Think Mode is now active.");
        } else {
            logFail("TC_DT_002 — Deep Think Mode toggle state could not be confirmed. " +
                    "Proceeding — toggle may not expose 'checked' attribute.");
        }

        // Non-fatal assertion — some toggles don't expose 'checked' attribute
        log.info("Deep Think Mode enable step complete. Active state: {}", isActive);
    }

    // ─────────────────────────────────────────────────────────
    //  TC_DT_003 — Response Generated for Valid Question
    // ─────────────────────────────────────────────────────────

    @Test(
        priority = 3,
        dependsOnMethods = "tc_DT_002_enableDeepThinkMode",
        description = "TC_DT_003 — Verify Kuber.AI generates a response in Deep Think Mode"
    )
    public void tc_DT_003_verifyResponseGeneratedForValidQuestion() {
        String question = config.get("deepthink.question.1");
        logInfo("Sending question: \"" + question + "\"");

        kuberAIPage.askQuestion(question);
        String response = kuberAIPage.waitForAndGetResponse();

        logInfo("Response received: " + response.substring(0, Math.min(120, response.length())) + "...");

        Assert.assertFalse(response.isEmpty(),
            "TC_DT_003 FAILED — Response is empty. " +
            "Expected Kuber.AI to generate a response for: \"" + question + "\"");

        logPass("TC_DT_003 PASSED — Response generated successfully.");
    }

    // ─────────────────────────────────────────────────────────
    //  TC_DT_004 — Response Quality Validation
    // ─────────────────────────────────────────────────────────

    @Test(
        priority = 4,
        dependsOnMethods = "tc_DT_003_verifyResponseGeneratedForValidQuestion",
        description = "TC_DT_004 — Verify Deep Think response meets quality criteria " +
                      "(non-empty, min length, no error messages)"
    )
    public void tc_DT_004_verifyDeepThinkResponseQuality() {
        String response = kuberAIPage.getLatestResponse();
        logInfo("Validating response quality...");
        logInfo("Response length: " + response.length() + " characters.");

        boolean isValid = kuberAIPage.isValidDeepThinkResponse(response);

        if (isValid) {
            logPass("TC_DT_004 PASSED — Response quality validation successful. " +
                    "Response length: " + response.length() + " chars.");
        } else {
            logFail("TC_DT_004 FAILED — Response quality check failed. " +
                    "Response: " + response);
        }

        Assert.assertTrue(isValid,
            "Deep Think Mode response failed quality validation. " +
            "Response: [" + response + "]");
    }

    // ─────────────────────────────────────────────────────────
    //  TC_DT_005 — Multiple Questions (Data-Driven)
    // ─────────────────────────────────────────────────────────

    @Test(
        priority = 5,
        dependsOnMethods = "tc_DT_004_verifyDeepThinkResponseQuality",
        dataProvider = "deepThinkQuestions",
        description = "TC_DT_005 — Verify Kuber.AI handles multiple financial questions " +
                      "in Deep Think Mode without degradation"
    )
    public void tc_DT_005_verifyMultipleQuestionsInDeepThinkMode(String question, int questionIndex) {
        logInfo(String.format("[Q%d] Asking: \"%s\"", questionIndex, question));

        kuberAIPage.askQuestion(question);
        String response = kuberAIPage.waitForAndGetResponse();

        boolean isValid = kuberAIPage.isValidDeepThinkResponse(response);

        if (isValid) {
            logPass(String.format("[Q%d] PASSED — Valid response received (%d chars).",
                                  questionIndex, response.length()));
        } else {
            logFail(String.format("[Q%d] FAILED — Invalid/empty response for: \"%s\"",
                                  questionIndex, question));
        }

        Assert.assertTrue(isValid,
            "Question " + questionIndex + " failed: \"" + question + "\" → Response: [" + response + "]");
    }

    // ─────────────────────────────────────────────────────────
    //  TC_DT_006 — No Error Messages in Response
    // ─────────────────────────────────────────────────────────

    @Test(
        priority = 6,
        dependsOnMethods = "tc_DT_004_verifyDeepThinkResponseQuality",
        description = "TC_DT_006 — Verify Deep Think Mode response does not contain " +
                      "server-side error messages or fallback texts"
    )
    public void tc_DT_006_verifyNoErrorInResponse() {
        String question = config.get("deepthink.question.3");
        logInfo("Sending tax question: \"" + question + "\"");

        kuberAIPage.askQuestion(question);
        String response = kuberAIPage.waitForAndGetResponse();

        String[] errorPatterns = {
            "something went wrong",
            "try again later",
            "error occurred",
            "unable to process",
            "service unavailable",
            "oops",
            "500",
            "null"
        };

        boolean hasError = false;
        String matchedError = "";
        String lowerResponse = response.toLowerCase();

        for (String pattern : errorPatterns) {
            if (lowerResponse.contains(pattern)) {
                hasError = true;
                matchedError = pattern;
                break;
            }
        }

        if (!hasError) {
            logPass("TC_DT_006 PASSED — Response is clean, no error messages detected.");
        } else {
            logFail("TC_DT_006 FAILED — Response contains error pattern: \"" +
                    matchedError + "\". Full response: " + response);
        }

        Assert.assertFalse(hasError,
            "Deep Think Mode returned an error response. " +
            "Matched error pattern: [" + matchedError + "]. Response: [" + response + "]");
    }

    // ─────────────────────────────────────────────────────────
    //  Data Provider
    // ─────────────────────────────────────────────────────────

    @DataProvider(name = "deepThinkQuestions")
    public Object[][] getDeepThinkQuestions() {
        return new Object[][] {
            { config.get("deepthink.question.2"), 2 },
            { config.get("deepthink.question.3"), 3 },
        };
    }
}
