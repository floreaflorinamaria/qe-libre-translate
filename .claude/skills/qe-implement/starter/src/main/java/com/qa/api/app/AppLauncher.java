package com.qa.api.app;

import com.qa.api.config.TestConfig;
import io.restassured.RestAssured;
import org.awaitility.Awaitility;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Duration;
import java.util.concurrent.TimeUnit;

public final class AppLauncher {

    private static final File LOG = new File("target/app.log");
    private static Process process;

    private AppLauncher() {
    }

    public static void start() {
        if (isUp()) {
            throw new IllegalStateException("An app already answers on " + TestConfig.BASE_URI
                    + ". Stop it, or run against it with -Dapp.start=false.");
        }
        File jar = new File(TestConfig.APP_JAR);
        if (!jar.isFile()) {
            throw new IllegalStateException("App JAR not found: " + jar.getAbsolutePath());
        }
        LOG.getParentFile().mkdirs();
        try {
            process = new ProcessBuilder(TestConfig.APP_JAVA, "-jar", jar.getAbsolutePath())
                    .redirectErrorStream(true)
                    .redirectOutput(LOG)
                    .start();
        } catch (IOException e) {
            throw new UncheckedIOException("Could not start " + jar, e);
        }
        Awaitility.await("app up on " + TestConfig.BASE_URI)
                .pollInterval(Duration.ofMillis(200))
                .atMost(TestConfig.APP_STARTUP_TIMEOUT)
                .until(AppLauncher::isUpWhileAlive);
    }

    public static void stop() throws InterruptedException {
        if (process == null) {
            return;
        }
        process.destroy();
        if (!process.waitFor(5, TimeUnit.SECONDS)) {
            process.destroyForcibly();
        }
        process = null;
    }

    private static boolean isUpWhileAlive() {
        if (!process.isAlive()) {
            throw new IllegalStateException("App exited during startup, see " + LOG.getAbsolutePath());
        }
        return isUp();
    }

    public static boolean isUp() {
        try {
            return RestAssured.given().baseUri(TestConfig.BASE_URI).get(TestConfig.APP_HEALTH_PATH).statusCode() < 500;
        } catch (Exception e) {
            return false;
        }
    }
}
