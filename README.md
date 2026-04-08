# Kuber.AI Deep Think Mode - Automation Test Suite

Simplify Money | QA Engineer Assignment
Author: Md Shahbaz Imam
Stack: Java 17, Appium 8.6, TestNG 7.8, ExtentReports 5, Maven

---

## Project Purpose

This repository contains a mobile automation framework to validate Kuber.AI Deep Think Mode behavior on Android. The framework is built for maintainability, readable failure diagnosis, and stable regression execution.

Primary intent:
- Validate critical Deep Think user journeys end to end.
- Provide actionable reports with screenshots for quick triage.
- Keep test logic independent from locator and driver setup concerns.

---

## Project Structure

```
kuber-ai-automation/
├── src/main/java/com/simplifymoney/automation/
│   ├── config/
│   │   ├── ConfigManager.java         # Loads and validates config.properties
│   │   └── DriverManager.java         # AndroidDriver lifecycle + Appium availability
│   ├── pages/
│   │   ├── BasePage.java              # Common wait/action helpers
│   │   ├── LoginPage.java             # Login screen flows
│   │   └── KuberAIPage.java           # Deep Think interactions and response extraction
│   ├── tests/
│   │   ├── BaseTest.java              # Suite setup/teardown + one-time login
│   │   └── KuberAIDeepThinkTest.java  # Deep Think functional coverage
│   ├── reports/
│   │   └── ExtentReportManager.java   # Extent report creation and flush
│   ├── listeners/
│   │   └── TestListener.java          # TestNG hooks, status logging, screenshots on fail
│   └── utils/
│       └── ScreenshotUtil.java        # Screenshot capture utilities
├── src/main/resources/
│   └── config.properties              # Device, server, credentials, timeouts, test data
├── test-output/
│   ├── reports/                       # HTML reports (generated)
│   └── screenshots/                   # Failure evidence (generated)
├── target/
│   └── appium-server.log              # Managed Appium startup logs (when auto-start is used)
├── testng.xml                         # Suite orchestration
└── pom.xml                            # Build and dependencies
```

---

## Automation Architecture

The framework follows layered automation architecture:

- Configuration layer: central property handling through ConfigManager singleton.
- Driver layer: DriverManager encapsulates capabilities, server readiness checks, retries, and teardown.
- Page layer: POM-based pages hold locators and behavior.
- Test layer: test classes focus on business assertions and scenario intent.
- Observability layer: TestNG listener + ExtentReports + screenshots.

Execution design choices:
- Login is executed once in suite setup to reduce repetition and runtime.
- App state is preserved with no-reset capabilities for practical mobile regression speed.
- Deep Think-specific wait windows are configurable to handle long AI response times.

---

## Design Pattern

This framework uses Page Object Model (POM) with clear separation of concerns:

- Each app surface has a dedicated page class.
- Tests call page methods, not raw locators.
- Driver and configuration concerns are isolated from test logic.
- Reporting and screenshot capture are centralized in listener/report classes.

This keeps the suite scalable as scenarios and app versions evolve.

---

## Prerequisites

| Tool | Version | Download / Command |
|------|---------|--------------------|
| JDK | 17+ | https://adoptium.net |
| Maven | 3.8+ | https://maven.apache.org |
| Node.js | 18+ | https://nodejs.org |
| Appium | 2.x | npm install -g appium |
| UiAutomator2 Driver | Latest | appium driver install uiautomator2 |
| Android SDK | Latest | https://developer.android.com/studio |
| Appium Inspector | Latest | https://github.com/appium/appium-inspector/releases |

---

## Setup Guide

### Step 1 - Install Appium and Driver

```bash
npm install -g appium
appium driver install uiautomator2
```

### Step 2 - Configure Android SDK Environment Variables

Set one of the following variables to your Android SDK root (must contain platform-tools/adb):

- ANDROID_HOME
- ANDROID_SDK_ROOT

Typical Windows path:

```text
C:\Users\<your-user>\AppData\Local\Android\Sdk
```

Verification:

```bash
adb version
```

### Step 3 - Enable USB Debugging on Device

1. Open Settings -> About Phone -> tap Build Number 7 times.
2. Open Settings -> Developer Options -> enable USB Debugging.
3. Connect device with a stable USB cable.

### Step 4 - Verify Device Connectivity

```bash
adb devices
```

Expected sample output:

```text
List of devices attached
XXXXXXXX    device
```

Use this device ID as device.udid.

### Step 5 - Configure Framework Properties

Update src/main/resources/config.properties with valid environment data:

```properties
device.udid=YOUR_DEVICE_ID_FROM_ADB_DEVICES
test.user.phone=YOUR_REGISTERED_PHONE_NUMBER
test.user.otp=123456
```

Recommended review before first run:
- appium.server.url
- appium.auto.start
- timeout.implicit / timeout.explicit / timeout.deep.think
- deepthink.question.1 / 2 / 3

### Step 6 - Update Locators (Mandatory for Stability)

The current locator set in LoginPage and KuberAIPage should be validated against the actual app build.

1. Start Appium server: appium
2. Open Appium Inspector and connect to http://127.0.0.1:4723
3. Navigate through login and Kuber.AI screens
4. Prefer resource-id and content-desc over XPath
5. Replace temporary locators and re-run smoke tests

---

## Locator Strategy (Recommended)

For long-term suite stability, use this selector priority:

1. resource-id (most stable)
2. accessibility id / content-desc
3. class chain / UiSelector combinations
4. XPath only when no stable attribute exists

Avoid index-based XPath in Deep Think response areas where UI hierarchy can shift between builds.

---

## Running Tests

### Option A - Manual Appium Start

```bash
appium
```

### Option B - Managed Appium Start

If appium.auto.start=true and appium.server.url is localhost, the framework attempts to start Appium automatically when server is unavailable.

### Run Full Suite

```bash
mvn clean test
```

### Run Single Test Method

```bash
mvn clean test -Dtest=KuberAIDeepThinkTest#tc_DT_003_verifyResponseGeneratedForValidQuestion
```

### Run by TestNG Suite File

```bash
mvn test -DsuiteXmlFile=testng.xml
```

---

## Suite Execution Lifecycle

- BeforeSuite:
  - Driver initialization
  - Appium readiness check (and local auto-start if configured)
  - One-time login
- Test execution:
  - Page-driven actions and assertions
  - Structured Extent logging
- Listener hooks:
  - Test start/pass/fail/skip events
  - Screenshot capture on failures
- AfterSuite:
  - Driver quit
  - Report flush

This lifecycle gives predictable setup/cleanup and better defect evidence quality.

---

## Test Cases

| ID | Test Case | Priority | Validation Focus |
|----|-----------|----------|------------------|
| TC_DT_001 | Deep Think Mode toggle is visible | High | Feature discoverability |
| TC_DT_002 | Deep Think Mode can be enabled | High | Toggle behavior |
| TC_DT_003 | Response generated for a valid financial question | Critical | Response existence |
| TC_DT_004 | Response meets quality criteria | High | Length and quality checks |
| TC_DT_005 | Multiple questions handled correctly (data-driven) | Medium | Repeatability and consistency |
| TC_DT_006 | Response contains no server-side error messages | High | Safety and error filtering |

---

## Reports and Evidence

- Extent HTML report:
  - test-output/reports/KuberAI_DeepThink_TestReport_<timestamp>.html
- Failure screenshots:
  - test-output/screenshots/
- Managed Appium runtime log (when auto-start is used):
  - target/appium-server.log

Open the HTML report in a browser for complete scenario status and failure context.

---

## Quality Gates for Sign-Off

Suggested release-readiness checks for this suite:

- 100% pass on Critical test(s).
- No unresolved blocker/critical defects linked to failed scenarios.
- Failure screenshots and logs attached for every failed run.
- Locator updates validated for the target app build.
- At least one clean rerun to rule out flaky infrastructure issues.

---

## Troubleshooting Quick Reference

| Symptom | Likely Cause | Corrective Action |
|--------|--------------|-------------------|
| Driver session not created | Appium server unavailable / SDK path missing | Verify appium, ANDROID_HOME/ANDROID_SDK_ROOT, and run adb version |
| Device appears as unauthorized | USB authorization not accepted on device | Reconnect cable and accept RSA prompt |
| Element not found in Deep Think flow | Locator drift due to app update | Re-inspect element and replace unstable XPath |
| Empty/short AI response | Network delay or model latency | Increase timeout.deep.think and re-run |
| OTP step fails | Test account state changed | Use stable test account or controlled test OTP strategy |

---

## Tech Note - Appium vs Selenium

The assignment references Java and Selenium. For Android app automation, Appium is the practical and industry-standard implementation because it follows the Selenium WebDriver protocol.

AndroidDriver in this project follows WebDriver semantics, so core Selenium practices remain valid:
- WebDriver-style element interaction
- Explicit wait patterns
- POM-based framework design
- Deterministic assertion strategy

---

## Challenges and Notes

- Locator realism: placeholder/approximate locators must be hardened against production build attributes.
- Deep Think response time: timeout.deep.think is intentionally higher than normal UI waits.
- OTP dependency: fully unattended execution requires a predictable OTP strategy in test environment.

---

## Recommended Next Enhancements

1. Add smoke/regression grouping in testng.xml for targeted execution.
2. Add CI pipeline integration (nightly run + artifact publish).
3. Introduce environment profiles (qa/stage/prod-like) via property overlays.
4. Add flaky-test quarantine tagging with periodic stabilization review.
