package com.simplifymoney.automation.pages;

import io.appium.java_client.pagefactory.AndroidFindBy;
import lombok.extern.slf4j.Slf4j;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

/**
 * LoginPage — Page Object for Simplify Money login screen.
 *
 * Handles:
 *  - Phone number entry
 *  - OTP entry
 *  - Login success/failure verification
 *
 * NOTE: Update the locators (@AndroidFindBy) after inspecting
 * the actual app using Appium Inspector.
 */
@Slf4j
public class LoginPage extends BasePage {

    // ── Locators ─────────────────────────────────────────────
    // TODO: Replace resource-id values using Appium Inspector
    // Run: appium-inspector → connect to device → inspect elements

    @AndroidFindBy(accessibility = "Enter mobile number")
    private WebElement phoneInputField;

    @AndroidFindBy(accessibility = "Get OTP")
    private WebElement getOtpButton;

    @AndroidFindBy(accessibility = "Enter OTP")
    private WebElement otpInputField;

    @AndroidFindBy(accessibility = "Verify OTP")
    private WebElement verifyOtpButton;

    // Fallback locators using resource-id pattern
    private static final By PHONE_FIELD    = By.xpath("//android.widget.EditText[@hint='Enter mobile number' or @content-desc='Enter mobile number']");
    private static final By GET_OTP_BTN    = By.xpath("//android.widget.Button[contains(@text,'OTP') or contains(@content-desc,'OTP')]");
    private static final By OTP_FIELD      = By.xpath("//android.widget.EditText[@hint='Enter OTP' or contains(@content-desc,'OTP')]");
    private static final By VERIFY_BTN     = By.xpath("//android.widget.Button[contains(@text,'Verify') or contains(@text,'Login')]");
    private static final By HOME_INDICATOR = By.xpath("//android.widget.TextView[contains(@text,'Hi') or contains(@text,'Welcome') or contains(@text,'Home')]");

    // ── Page Actions ──────────────────────────────────────────

    /**
     * Complete login flow — phone number + OTP entry.
     *
     * @param phone registered phone number
     * @param otp   OTP received (use static OTP for test accounts)
     */
    public void login(String phone, String otp) {
        log.info("Starting login flow for phone: {}", maskPhone(phone));

        enterPhoneNumber(phone);
        requestOtp();
        enterOtp(otp);
        submitOtp();

        verifyLoginSuccess();
        log.info("Login successful.");
    }

    public void enterPhoneNumber(String phone) {
        log.debug("Entering phone number...");
        waitForVisible(PHONE_FIELD).click();
        type(PHONE_FIELD, phone);
        hideKeyboard();
    }

    public void requestOtp() {
        log.debug("Requesting OTP...");
        click(GET_OTP_BTN);
    }

    public void enterOtp(String otp) {
        log.debug("Entering OTP...");
        waitForVisible(OTP_FIELD, 15);
        type(OTP_FIELD, otp);
        hideKeyboard();
    }

    public void submitOtp() {
        log.debug("Submitting OTP...");
        click(VERIFY_BTN);
    }

    public boolean isLoginSuccessful() {
        return isElementVisible(HOME_INDICATOR, 15);
    }

    private void verifyLoginSuccess() {
        if (!isLoginSuccessful()) {
            captureScreenshot("login_failure");
            throw new AssertionError(
                "Login failed! Home screen not visible after OTP verification. " +
                "Check credentials in config.properties."
            );
        }
    }

    public boolean isLoginPageDisplayed() {
        return isElementVisible(PHONE_FIELD, 5);
    }

    // ── Utility ───────────────────────────────────────────────

    private String maskPhone(String phone) {
        if (phone == null || phone.length() < 4) return "****";
        return "******" + phone.substring(phone.length() - 4);
    }
}
