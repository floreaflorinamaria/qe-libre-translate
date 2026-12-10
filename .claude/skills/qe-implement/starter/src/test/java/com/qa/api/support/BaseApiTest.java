package com.qa.api.support;

import com.qa.api.app.AppLauncher;
import com.qa.api.client.ApiActions;
import com.qa.api.config.TestConfig;
import io.restassured.RestAssured;
import org.testng.annotations.AfterSuite;
import org.testng.annotations.BeforeSuite;

public abstract class BaseApiTest {

    protected final ApiActions api = new ApiActions();

    @BeforeSuite(alwaysRun = true)
    public void prepareSystem() {
        RestAssured.enableLoggingOfRequestAndResponseIfValidationFails();
        if (TestConfig.APP_START) {
            AppLauncher.start();
        } else if (!AppLauncher.isUp()) {
            throw new IllegalStateException("System under test not answering on " + TestConfig.BASE_URI
                    + TestConfig.APP_HEALTH_PATH + " - start it as the Project section of CLAUDE.md describes,"
                    + " or point -Dbase.uri at it.");
        }
    }

    @AfterSuite(alwaysRun = true)
    public void stopSystem() throws InterruptedException {
        if (TestConfig.APP_START) {
            AppLauncher.stop();
        }
    }
}
