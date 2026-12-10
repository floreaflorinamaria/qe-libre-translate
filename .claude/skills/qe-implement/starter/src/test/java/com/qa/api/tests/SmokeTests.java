package com.qa.api.tests;

import com.qa.api.config.TestConfig;
import com.qa.api.support.BaseApiTest;
import io.restassured.http.Method;
import org.testng.annotations.Test;

import static org.hamcrest.Matchers.lessThan;

public class SmokeTests extends BaseApiTest {

    @Test(groups = {"smoke", "it1", "p1"}, description = "SMOKE – the API answers without a server error")
    public void apiIsReachable() {
        api.send(Method.GET, TestConfig.APP_HEALTH_PATH, null)
                .then().statusCode(lessThan(500));
    }
}
