package com.qa.api.support;

import com.qa.api.client.LibreTranslateClient;
import com.qa.api.config.TestConfig;
import com.qa.api.data.TranslateRequests;
import com.qa.api.util.PollResult;
import com.qa.api.util.Poller;
import io.restassured.RestAssured;
import io.restassured.response.Response;
import org.testng.annotations.BeforeSuite;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;

public abstract class BaseApiTest {

    protected final LibreTranslateClient client = new LibreTranslateClient();

    // Models load lazily: the first translation can take minutes on a cold container, so the suite
    // waits for a real translation to succeed instead of only for the HTTP port.
    @BeforeSuite(alwaysRun = true)
    public void waitUntilTranslationReady() {
        RestAssured.enableLoggingOfRequestAndResponseIfValidationFails();
        PollResult<Integer> ready = Poller.pollUntil("first translation succeeds",
                () -> {
                    try {
                        return client.translate(TranslateRequests.enToEs("hello")).statusCode();
                    } catch (Exception e) {
                        return -1;
                    }
                },
                code -> code == 200);
        if (ready.timedOut()) {
            throw new IllegalStateException("LibreTranslate not ready on " + TestConfig.BASE_URI + " within "
                    + TestConfig.POLL_TIMEOUT + " (status history " + ready.history() + "). Start it as the README"
                    + " describes, or point -Dbase.uri at it.");
        }
    }

    protected static void assertError400(Response r) {
        r.then().statusCode(400)
                .contentType("application/json")
                .body(matchesJsonSchemaInClasspath("schemas/error.json"));
    }
}
