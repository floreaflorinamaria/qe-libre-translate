package com.qa.api.config;

import java.time.Duration;

public final class TestConfig {

    public static final String BASE_URI = System.getProperty("base.uri", "http://localhost:8080");
    public static final boolean APP_START = Boolean.parseBoolean(System.getProperty("app.start", "false"));
    public static final String APP_JAR = System.getProperty("app.jar", "app/app.jar");
    public static final String APP_JAVA = System.getProperty("app.java", "java");
    public static final String APP_HEALTH_PATH = System.getProperty("app.health.path", "/");
    public static final Duration APP_STARTUP_TIMEOUT = Duration.ofSeconds(Long.getLong("app.startup.timeout.s", 15));
    public static final Duration POLL_INTERVAL = Duration.ofMillis(Long.getLong("poll.interval.ms", 300));
    public static final Duration POLL_TIMEOUT = Duration.ofSeconds(Long.getLong("poll.timeout.s", 10));
    public static final String AUTH_USER = System.getProperty("auth.user", "");
    public static final String AUTH_PASSWORD = System.getProperty("auth.password", "");
    public static final String AUTH_OTHER_USER = System.getProperty("auth.other.user", "");
    public static final String AUTH_OTHER_PASSWORD = System.getProperty("auth.other.password", "");

    private TestConfig() {
    }
}
