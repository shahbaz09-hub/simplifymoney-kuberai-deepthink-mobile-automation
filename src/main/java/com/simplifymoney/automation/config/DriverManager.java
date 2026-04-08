package com.simplifymoney.automation.config;

import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.android.options.UiAutomator2Options;
import lombok.extern.slf4j.Slf4j;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.io.File;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.ServerSocket;
import java.net.URL;
import java.time.Duration;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * DriverManager — Manages AndroidDriver lifecycle.
 *
 * Responsibilities:
 *  - Initialize Appium driver with UiAutomator2Options
 *  - Provide thread-safe driver access
 *  - Tear down driver cleanly after test execution
 */
@Slf4j
public class DriverManager {

    private static final ThreadLocal<AndroidDriver> driverThread = new ThreadLocal<>();
    private static final ConfigManager config = ConfigManager.getInstance();
    private static final String DEFAULT_APPIUM_URL = "http://127.0.0.1:4723";
    private static final int APPIUM_READINESS_TIMEOUT_SECONDS = 20;
    private static Process managedAppiumProcess;

    private DriverManager() {}

    /**
     * Initializes the AndroidDriver and stores it in ThreadLocal.
     * Call this in @BeforeClass or @BeforeSuite.
     */
    public static void initDriver() {
        if (getDriver() != null) {
            log.warn("Driver already initialized. Skipping re-initialization.");
            return;
        }

        log.info("Initializing AndroidDriver...");

        UiAutomator2Options options = buildCapabilities();

        try {
            URL appiumServerUrl = new URL(
                config.getOrDefault("appium.server.url", DEFAULT_APPIUM_URL)
            );

            if (isLocalHost(appiumServerUrl.getHost())) {
                validateLocalAndroidSdkAvailable();
            }

            ensureAppiumServerAvailable(appiumServerUrl);

            AndroidDriver driver;
            try {
                driver = new AndroidDriver(appiumServerUrl, options);
            } catch (RuntimeException firstSessionFailure) {
                URL retryServerUrl = tryStartManagedRetryServer(
                    appiumServerUrl,
                    firstSessionFailure
                );

                if (retryServerUrl == null) {
                    throw firstSessionFailure;
                }

                driver = new AndroidDriver(retryServerUrl, options);
            }

            driver.manage().timeouts()
                  .implicitlyWait(Duration.ofSeconds(config.getInt("timeout.implicit")));

            driverThread.set(driver);
            log.info("AndroidDriver initialized successfully. Session ID: {}",
                     driver.getSessionId());

        } catch (MalformedURLException e) {
            throw new RuntimeException("Invalid Appium server URL: " +
                config.getOrDefault("appium.server.url", DEFAULT_APPIUM_URL), e);
        } catch (RuntimeException e) {
            if (driverThread.get() == null) {
                stopManagedAppiumServer();
            }
            throw e;
        }
    }

    /**
     * Returns the AndroidDriver for the current thread.
     */
    public static AndroidDriver getDriver() {
        return driverThread.get();
    }

    /**
     * Returns a WebDriverWait instance with explicit timeout from config.
     */
    public static WebDriverWait getWait() {
        return new WebDriverWait(
            getDriver(),
            Duration.ofSeconds(config.getInt("timeout.explicit"))
        );
    }

    /**
     * Returns a WebDriverWait with custom timeout (e.g., for Deep Think Mode).
     */
    public static WebDriverWait getWait(int seconds) {
        return new WebDriverWait(getDriver(), Duration.ofSeconds(seconds));
    }

    /**
     * Quits the driver and removes from ThreadLocal.
     * Call this in @AfterClass or @AfterSuite.
     */
    public static void quitDriver() {
        AndroidDriver driver = getDriver();
        if (driver != null) {
            try {
                driver.quit();
                log.info("AndroidDriver quit successfully.");
            } catch (Exception e) {
                log.warn("Exception during driver quit: {}", e.getMessage());
            } finally {
                driverThread.remove();
            }
        }

        stopManagedAppiumServer();
    }

    // ── Private Helpers ──────────────────────────────────────

    private static UiAutomator2Options buildCapabilities() {
        UiAutomator2Options options = new UiAutomator2Options();

        options.setDeviceName(config.get("device.name"));

        String deviceUdid = config.getOrDefault("device.udid", "");
        if (isMeaningfulConfigValue(deviceUdid)) {
            options.setUdid(deviceUdid);
        } else {
            log.warn("Config 'device.udid' is blank/placeholder. UDID capability will be omitted.");
        }

        options.setPlatformName(config.get("device.platform"));

        String platformVersion = config.getOrDefault("device.platform.version", "");
        if (isMeaningfulConfigValue(platformVersion)) {
            options.setPlatformVersion(platformVersion);
        }

        options.setAutomationName(config.get("device.automation.name"));

        options.setAppPackage(config.get("app.package"));
        options.setAppActivity(config.get("app.activity"));
        options.setAppWaitActivity(config.get("app.wait.activity"));

        // Don't reset app state between sessions — preserves login
        options.setNoReset(true);
        options.setFullReset(false);

        // Auto-grant permissions (camera, storage, etc.)
        options.setAutoGrantPermissions(true);

        // Faster startup
        options.setSkipServerInstallation(false);
        options.setNewCommandTimeout(Duration.ofSeconds(300));

        log.info("Capabilities built → Package: {}, Device: {}",
                 config.get("app.package"), config.get("device.name"));

        return options;
    }

    private static void ensureAppiumServerAvailable(URL appiumServerUrl) {
        if (isAppiumServerReachable(appiumServerUrl)) {
            log.info("Appium server is reachable at {}", appiumServerUrl);
            return;
        }

        boolean autoStartEnabled = config.getBooleanOrDefault("appium.auto.start", true);
        if (!autoStartEnabled) {
            throw new RuntimeException(
                "Unable to reach Appium server at " + appiumServerUrl +
                ". Start Appium manually (appium) or enable appium.auto.start=true."
            );
        }

        if (!isLocalHost(appiumServerUrl.getHost())) {
            throw new RuntimeException(
                "Unable to reach Appium server at " + appiumServerUrl +
                ". Auto-start is supported only for localhost URLs."
            );
        }

        startManagedAppiumServer(appiumServerUrl);

        boolean ready = waitForAppiumServer(
            appiumServerUrl,
            Duration.ofSeconds(APPIUM_READINESS_TIMEOUT_SECONDS)
        );

        if (!ready) {
            stopManagedAppiumServer();
            throw new RuntimeException(
                "Appium server did not become ready at " + appiumServerUrl +
                " within " + APPIUM_READINESS_TIMEOUT_SECONDS + " seconds. " +
                "Ensure Appium is installed (npm install -g appium)."
            );
        }

        log.info("Appium server is ready at {}", appiumServerUrl);
    }

    private static boolean isAppiumServerReachable(URL appiumServerUrl) {
        HttpURLConnection connection = null;
        try {
            URL statusUrl = new URL(buildStatusUrl(appiumServerUrl));
            connection = (HttpURLConnection) statusUrl.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(2000);
            connection.setReadTimeout(2000);

            int statusCode = connection.getResponseCode();
            return statusCode >= 200 && statusCode < 500;
        } catch (IOException e) {
            return false;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private static String buildStatusUrl(URL appiumServerUrl) {
        String base = appiumServerUrl.toString();
        return base.endsWith("/") ? base + "status" : base + "/status";
    }

    private static void startManagedAppiumServer(URL appiumServerUrl) {
        if (managedAppiumProcess != null && managedAppiumProcess.isAlive()) {
            log.info("Managed Appium server process is already running.");
            return;
        }

        int port = appiumServerUrl.getPort() > 0 ? appiumServerUrl.getPort() : 4723;
        File appiumLogFile = new File("target/appium-server.log");
        File parent = appiumLogFile.getParentFile();
        if (parent != null) {
            parent.mkdirs();
        }

        String[][] commandVariants = {
            {"appium", "--address", "127.0.0.1", "--port", String.valueOf(port)},
            {getNpxCommand(), "appium", "--address", "127.0.0.1", "--port", String.valueOf(port)}
        };

        IOException lastException = null;
        for (String[] command : commandVariants) {
            ProcessBuilder processBuilder = new ProcessBuilder(command);
            processBuilder.redirectErrorStream(true);
            processBuilder.redirectOutput(ProcessBuilder.Redirect.appendTo(appiumLogFile));
            configureAndroidSdkEnvironment(processBuilder);

            try {
                managedAppiumProcess = processBuilder.start();
                log.warn(
                    "Appium was not reachable; started managed Appium process using command '{}' on port {}.",
                    command[0],
                    port
                );
                return;
            } catch (IOException e) {
                lastException = e;
                log.warn("Failed to start Appium with command '{}': {}", command[0], e.getMessage());
            }
        }

        if (lastException != null) {
            throw new RuntimeException(
                "Failed to auto-start Appium server. Ensure Appium is installed globally " +
                "or available via npx (Node.js required).",
                lastException
            );
        }

        throw new RuntimeException("Failed to auto-start Appium server for an unknown reason.");
    }

    private static URL tryStartManagedRetryServer(URL currentServerUrl, RuntimeException failure) {
        boolean autoStartEnabled = config.getBooleanOrDefault("appium.auto.start", true);
        if (!autoStartEnabled || !isLocalHost(currentServerUrl.getHost()) || !isAndroidSdkEnvError(failure)) {
            return null;
        }

        int retryPort = findFreePort();
        URL retryServerUrl = buildRetryServerUrl(currentServerUrl, retryPort);

        log.warn(
            "Session creation failed with Android SDK environment error on {}. " +
            "Retrying once using managed Appium server at {}.",
            currentServerUrl,
            retryServerUrl
        );

        stopManagedAppiumServer();
        startManagedAppiumServer(retryServerUrl);

        boolean ready = waitForAppiumServer(
            retryServerUrl,
            Duration.ofSeconds(APPIUM_READINESS_TIMEOUT_SECONDS)
        );

        if (!ready) {
            stopManagedAppiumServer();
            throw new RuntimeException(
                "Managed Appium retry server did not become ready at " + retryServerUrl,
                failure
            );
        }

        return retryServerUrl;
    }

    private static URL buildRetryServerUrl(URL currentServerUrl, int port) {
        try {
            return new URL(
                currentServerUrl.getProtocol(),
                "127.0.0.1",
                port,
                currentServerUrl.getPath()
            );
        } catch (MalformedURLException e) {
            throw new RuntimeException("Failed to build retry Appium URL.", e);
        }
    }

    private static int findFreePort() {
        try (ServerSocket socket = new ServerSocket(0)) {
            socket.setReuseAddress(true);
            return socket.getLocalPort();
        } catch (IOException e) {
            throw new RuntimeException("Unable to allocate a free port for managed Appium retry.", e);
        }
    }

    private static boolean isAndroidSdkEnvError(Throwable error) {
        Throwable current = error;
        while (current != null) {
            String message = current.getMessage();
            if (message != null) {
                String upperMessage = message.toUpperCase(Locale.ROOT);
                if (upperMessage.contains("ANDROID_HOME") || upperMessage.contains("ANDROID_SDK_ROOT")) {
                    return true;
                }
            }
            current = current.getCause();
        }
        return false;
    }

    private static boolean waitForAppiumServer(URL appiumServerUrl, Duration timeout) {
        long deadline = System.nanoTime() + timeout.toNanos();
        while (System.nanoTime() < deadline) {
            if (isAppiumServerReachable(appiumServerUrl)) {
                return true;
            }

            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return false;
            }
        }

        return false;
    }

    private static void stopManagedAppiumServer() {
        if (managedAppiumProcess == null) {
            return;
        }

        if (managedAppiumProcess.isAlive()) {
            managedAppiumProcess.destroy();
            try {
                if (!managedAppiumProcess.waitFor(5, TimeUnit.SECONDS)) {
                    managedAppiumProcess.destroyForcibly();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                managedAppiumProcess.destroyForcibly();
            }
            log.info("Stopped managed Appium server process.");
        }

        managedAppiumProcess = null;
    }

    private static boolean isLocalHost(String host) {
        String normalized = host == null ? "" : host.trim().toLowerCase(Locale.ROOT);
        return normalized.equals("127.0.0.1")
            || normalized.equals("localhost")
            || normalized.equals("0.0.0.0")
            || normalized.equals("::1");
    }

    private static boolean isMeaningfulConfigValue(String value) {
        if (value == null || value.isBlank()) {
            return false;
        }

        String normalized = value.trim().toUpperCase(Locale.ROOT);
        return !normalized.contains("YOUR_") && !normalized.contains("_HERE");
    }

    private static String getNpxCommand() {
        String osName = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        return osName.contains("win") ? "npx.cmd" : "npx";
    }

    private static void validateLocalAndroidSdkAvailable() {
        if (resolveAndroidSdkRoot() != null) {
            return;
        }

        throw new RuntimeException(
            "Android SDK not found for local Appium execution. Configure ANDROID_HOME or " +
            "ANDROID_SDK_ROOT to an SDK path that contains platform-tools/adb " +
            "(for example: C:/Users/<you>/AppData/Local/Android/Sdk)."
        );
    }

    private static void configureAndroidSdkEnvironment(ProcessBuilder processBuilder) {
        String sdkRoot = resolveAndroidSdkRoot();
        if (sdkRoot == null) {
            log.warn(
                "Android SDK path was not auto-detected. " +
                "Set ANDROID_HOME/ANDROID_SDK_ROOT if session creation fails."
            );
            return;
        }

        processBuilder.environment().put("ANDROID_HOME", sdkRoot);
        processBuilder.environment().put("ANDROID_SDK_ROOT", sdkRoot);

        String platformToolsPath = sdkRoot + File.separator + "platform-tools";
        String path = processBuilder.environment().getOrDefault("PATH", "");
        if (!path.toLowerCase(Locale.ROOT).contains(platformToolsPath.toLowerCase(Locale.ROOT))) {
            processBuilder.environment().put(
                "PATH",
                platformToolsPath + File.pathSeparator + path
            );
        }

        log.info("Using Android SDK path for managed Appium process: {}", sdkRoot);
    }

    private static String resolveAndroidSdkRoot() {
        String androidHome = System.getenv("ANDROID_HOME");
        if (isValidSdkRoot(androidHome)) {
            return androidHome;
        }

        String androidSdkRoot = System.getenv("ANDROID_SDK_ROOT");
        if (isValidSdkRoot(androidSdkRoot)) {
            return androidSdkRoot;
        }

        String localAppData = System.getenv("LOCALAPPDATA");
        if (localAppData != null && !localAppData.isBlank()) {
            String defaultWindowsSdk = localAppData + File.separator + "Android" + File.separator + "Sdk";
            if (isValidSdkRoot(defaultWindowsSdk)) {
                return defaultWindowsSdk;
            }
        }

        String userHome = System.getProperty("user.home", "");
        if (!userHome.isBlank()) {
            String fallbackWindowsSdk = userHome + File.separator + "AppData" + File.separator + "Local"
                + File.separator + "Android" + File.separator + "Sdk";
            if (isValidSdkRoot(fallbackWindowsSdk)) {
                return fallbackWindowsSdk;
            }
        }

        return null;
    }

    private static boolean isValidSdkRoot(String sdkRoot) {
        if (sdkRoot == null || sdkRoot.isBlank()) {
            return false;
        }

        File sdkRootDir = new File(sdkRoot);
        if (!sdkRootDir.isDirectory()) {
            return false;
        }

        String adbBinaryName = isWindows() ? "adb.exe" : "adb";
        File adbBinary = new File(sdkRootDir, "platform-tools" + File.separator + adbBinaryName);
        return adbBinary.isFile();
    }

    private static boolean isWindows() {
        String osName = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        return osName.contains("win");
    }
}
