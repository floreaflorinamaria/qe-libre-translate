package com.qa.api.tests;

import com.qa.api.client.KeysInstanceClient;
import com.qa.api.data.TestData;
import com.qa.api.data.TranslateRequests;
import com.qa.api.support.BaseApiTest;
import io.restassured.response.Response;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.Map;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.assertj.core.api.Assertions.assertThat;

public class ApiKeyTests extends BaseApiTest {

    private final KeysInstanceClient keys = new KeysInstanceClient();

    @BeforeClass(alwaysRun = true)
    public void keysInstanceAnswers() {
        try {
            assertThat(keys.health().statusCode()).isEqualTo(200);
        } catch (Throwable e) {
            throw new IllegalStateException("Key-required instance not answering on keys.base.uri - start it as the README describes", e);
        }
    }

    @Test(groups = {"it2", "p1", "open-question"}, description = "AUTH-01 [Q-7] – translate without an API key on a key-required instance is refused with 403")
    public void missingApiKeyIsRefused() {
        assertRefused(keys.translate(TranslateRequests.enToEs(TranslateRequests.text(20))));
    }

    @Test(groups = {"it2", "p1", "open-question"}, description = "AUTH-02 [Q-7] – translate with an invalid API key is refused with 403")
    public void invalidApiKeyIsRefused() {
        Map<String, Object> body = TranslateRequests.with("api_key", TestData.unique("invalid-key"));
        assertRefused(keys.translate(body));
    }

    private static void assertRefused(Response r) {
        assertThat(r.statusCode()).as("expected 403, response: %s", r.asString()).isEqualTo(403);
        r.then().contentType("application/json").body(matchesJsonSchemaInClasspath("schemas/error.json"));
        assertThat(r.asString()).as("no translation leaked").doesNotContain("translatedText");
    }
}
