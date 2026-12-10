package com.qa.api.tests;

import com.qa.api.config.TestConfig;
import com.qa.api.support.BaseApiTest;
import io.restassured.response.Response;
import org.testng.annotations.Test;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.assertj.core.api.Assertions.assertThat;

public class SmokeTests extends BaseApiTest {

    @Test(groups = {"smoke", "it1", "p1"}, description = "SMK-01 – server is ready and settings reflect the configured char limit")
    public void serverIsHealthyAndReportsConfiguredLimits() {
        client.health().then().statusCode(200).body(matchesJsonSchemaInClasspath("schemas/health.json"));

        Response settings = client.frontendSettings();
        settings.then().statusCode(200).contentType("application/json")
                .body(matchesJsonSchemaInClasspath("schemas/frontend-settings.json"));
        assertThat(settings.jsonPath().getInt("charLimit"))
                .as("server must run with --char-limit %d (see README); settings: %s", TestConfig.CHAR_LIMIT, settings.asString())
                .isEqualTo(TestConfig.CHAR_LIMIT);
    }
}
