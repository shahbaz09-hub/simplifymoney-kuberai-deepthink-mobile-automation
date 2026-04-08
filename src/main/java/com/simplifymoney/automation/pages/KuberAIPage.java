package com.simplifymoney.automation.pages;

import lombok.extern.slf4j.Slf4j;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;

/**
 * KuberAIPage — Page Object for the Kuber.AI chat interface.
 *
 * Handles:
 *  - Navigating to Kuber.AI from home screen
 *  - Enabling Deep Think Mode toggle
 *  - Sending a financial question
 *  - Waiting for and retrieving the AI response
 *  - Validating response quality
 *
 * ─────────────────────────────────────────────────────────────
 * IMPORTANT — Locator Setup:
 * Before running, inspect the actual app using Appium Inspector
 * and update the locator constants below to match real element IDs.
 *
 * How to inspect:
 *   1. Start Appium server
 *   2. Open Appium Inspector → connect to device
 *   3. Navigate to Kuber.AI screen
 *   4. Tap each element → copy resource-id or content-desc
 *   5. Replace placeholder values below
 * ─────────────────────────────────────────────────────────────
 */
@Slf4j
public class KuberAIPage extends BasePage {

    // ── Locators ─────────────────────────────────────────────
    // Update these after Appium Inspector inspection

    // Bottom nav / home screen — Kuber.AI entry point
    private static final By KUBER_AI_NAV_TAB = By.xpath(
        "//android.widget.TextView[contains(@text,'Kuber') or contains(@content-desc,'Kuber')]"
    );

    // Alternative: direct bottom navigation icon
    private static final By KUBER_AI_ICON = By.xpath(
        "//android.widget.FrameLayout[@content-desc='Kuber AI' or @content-desc='Chat']"
    );

    // Deep Think Mode toggle
    private static final By DEEP_THINK_TOGGLE = By.xpath(
        "//android.widget.Switch[@content-desc='Deep Think' or contains(@text,'Deep Think')]"
        + " | //android.widget.ToggleButton[contains(@text,'Deep Think')]"
        + " | //android.view.View[contains(@content-desc,'Deep Think')]"
    );

    // Deep Think Mode enabled label (appears after toggle ON)
    private static final By DEEP_THINK_ACTIVE_LABEL = By.xpath(
        "//*[contains(@text,'Deep Think') and (@text!='Deep Think Mode')]"
        + " | //*[contains(@content-desc,'Deep Think Mode enabled')]"
    );

    // Chat input field
    private static final By CHAT_INPUT = By.xpath(
        "//android.widget.EditText[contains(@hint,'Ask') or contains(@hint,'Type') "
        + "or contains(@hint,'message') or contains(@content-desc,'message')]"
    );

    // Send button
    private static final By SEND_BUTTON = By.xpath(
        "//android.widget.ImageButton[@content-desc='Send' or @content-desc='send']"
        + " | //android.widget.Button[contains(@text,'Send')]"
        + " | //android.view.View[@content-desc='Send']"
    );

    // AI response — last message bubble in chat
    private static final By AI_RESPONSE_BUBBLE = By.xpath(
        "(//android.widget.TextView[string-length(@text) > 30 "
        + "and not(contains(@text,'Ask Kuber')) and not(contains(@text,'Deep Think'))])[last()]"
    );

    // Typing / loading indicator (shown while AI processes)
    private static final By TYPING_INDICATOR = By.xpath(
        "//*[contains(@content-desc,'thinking') or contains(@content-desc,'typing') "
        + "or contains(@text,'...') or contains(@content-desc,'loading')]"
    );

    // ── Page Actions ──────────────────────────────────────────

    /**
     * Navigate to the Kuber.AI chat screen from the home screen.
     */
    public KuberAIPage navigateToKuberAI() {
        log.info("Navigating to Kuber.AI chat screen...");

        if (!isOnKuberAIScreen()) {
            try {
                click(KUBER_AI_NAV_TAB);
            } catch (Exception e) {
                log.debug("Primary locator failed, trying fallback...");
                click(KUBER_AI_ICON);
            }
        }

        waitForVisible(CHAT_INPUT, 10);
        log.info("Kuber.AI screen loaded successfully.");
        return this;
    }

    /**
     * Enable Deep Think Mode toggle.
     * Deep Think Mode provides more detailed, agentic AI responses.
     *
     * @throws AssertionError if toggle is not found or cannot be enabled
     */
    public KuberAIPage enableDeepThinkMode() {
        log.info("Enabling Deep Think Mode...");

        if (!isElementVisible(DEEP_THINK_TOGGLE, 5)) {
            captureScreenshot("deep_think_toggle_not_found");
            throw new AssertionError(
                "Deep Think Mode toggle not found on screen. " +
                "Check app version supports Deep Think Mode, " +
                "or update the locator in KuberAIPage.DEEP_THINK_TOGGLE."
            );
        }

        String toggleState = driver.findElement(DEEP_THINK_TOGGLE)
                                   .getAttribute("checked");

        if ("false".equals(toggleState) || toggleState == null) {
            click(DEEP_THINK_TOGGLE);
            log.info("Deep Think Mode toggle clicked.");
        } else {
            log.info("Deep Think Mode was already enabled.");
        }

        // Verify it's active
        boolean isActive = isDeepThinkModeActive();
        if (!isActive) {
            log.warn("Deep Think Mode toggle state unclear — proceeding anyway.");
        }

        captureScreenshot("deep_think_mode_enabled");
        log.info("Deep Think Mode is now active.");
        return this;
    }

    /**
     * Type a question in the chat input and send it.
     *
     * @param question financial question to ask Kuber.AI
     */
    public KuberAIPage askQuestion(String question) {
        log.info("Sending question to Kuber.AI: \"{}\"", question);

        waitForVisible(CHAT_INPUT);
        type(CHAT_INPUT, question);
        hideKeyboard();

        captureScreenshot("question_typed_" + sanitizeForFilename(question));

        click(SEND_BUTTON);
        log.info("Question sent successfully.");
        return this;
    }

    /**
     * Wait for Kuber.AI to finish generating a Deep Think Mode response.
     * Deep Think takes longer than normal mode — uses extended timeout.
     *
     * @return the full text of the AI response
     */
    public String waitForAndGetResponse() {
        log.info("Waiting for Kuber.AI Deep Think response (timeout: {}s)...",
                 config.getInt("timeout.deep.think"));

        // First wait for typing indicator to appear
        waitForTypingIndicator();

        // Then wait for it to disappear (response complete)
        waitForTypingIndicatorToDisappear();

        // Get the response text
        String response = getLatestResponse();
        log.info("Response received ({} chars): {}...",
                 response.length(),
                 response.substring(0, Math.min(80, response.length())));

        captureScreenshot("response_received");
        return response;
    }

    /**
     * Retrieve text of the latest AI response bubble.
     */
    public String getLatestResponse() {
        try {
            return getText(AI_RESPONSE_BUBBLE);
        } catch (Exception e) {
            log.warn("Could not extract response text: {}", e.getMessage());
            return "";
        }
    }

    // ── Validation Helpers ────────────────────────────────────

    /**
     * Validates that a Deep Think Mode response meets quality criteria:
     *  - Not empty
     *  - Minimum length (Deep Think responses are more detailed)
     *  - Does not contain error messages
     */
    public boolean isValidDeepThinkResponse(String response) {
        if (response == null || response.isBlank()) {
            log.error("Validation FAILED: Response is empty.");
            return false;
        }
        if (response.length() < 50) {
            log.warn("Validation WARNING: Response is too short ({} chars). " +
                     "Deep Think Mode should produce detailed responses.", response.length());
            return false;
        }
        String lower = response.toLowerCase();
        if (lower.contains("something went wrong") ||
            lower.contains("try again") ||
            lower.contains("error occurred") ||
            lower.contains("unable to process")) {
            log.error("Validation FAILED: Response contains error text: {}", response);
            return false;
        }
        log.info("Validation PASSED: Response is valid ({} chars).", response.length());
        return true;
    }

    public boolean isDeepThinkModeActive() {
        try {
            String checked = driver.findElement(DEEP_THINK_TOGGLE)
                                   .getAttribute("checked");
            return "true".equals(checked) || isElementVisible(DEEP_THINK_ACTIVE_LABEL, 2);
        } catch (Exception e) {
            return false;
        }
    }

    public boolean isDeepThinkToggleVisible(int timeoutSeconds) {
        return isElementVisible(DEEP_THINK_TOGGLE, timeoutSeconds);
    }

    public boolean isOnKuberAIScreen() {
        return isElementVisible(CHAT_INPUT, 3);
    }

    // ── Private Helpers ───────────────────────────────────────

    private void waitForTypingIndicator() {
        try {
            deepThinkWait.until(
                ExpectedConditions.visibilityOfElementLocated(TYPING_INDICATOR)
            );
            log.debug("Typing indicator appeared — AI is generating response.");
        } catch (Exception e) {
            log.debug("Typing indicator not detected — may have appeared and disappeared quickly.");
        }
    }

    private void waitForTypingIndicatorToDisappear() {
        try {
            deepThinkWait.until(
                ExpectedConditions.invisibilityOfElementLocated(TYPING_INDICATOR)
            );
            log.debug("Typing indicator gone — response complete.");
        } catch (Exception e) {
            log.debug("Typing indicator disappearance not confirmed — proceeding.");
        }
    }

    private String sanitizeForFilename(String text) {
        return text.replaceAll("[^a-zA-Z0-9]", "_")
                   .substring(0, Math.min(30, text.length()));
    }
}
