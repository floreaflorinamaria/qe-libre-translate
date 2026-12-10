package com.qa.api.tests;

import com.qa.api.config.TestConfig;
import com.qa.api.data.TranslateRequests;
import com.qa.api.support.BaseApiTest;
import io.restassured.response.Response;
import org.testng.annotations.Test;

import java.util.List;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.assertj.core.api.Assertions.assertThat;

public class PayloadLimitTests extends BaseApiTest {

    @Test(groups = {"it1", "p1"}, description = "LIM-01 – text of exactly charLimit characters is accepted")
    public void textAtCharLimitIsAccepted() {
        client.translate(TranslateRequests.enToEs(TranslateRequests.text(TestConfig.CHAR_LIMIT)))
                .then().statusCode(200).body(matchesJsonSchemaInClasspath("schemas/translate-success.json"));
    }

    @Test(groups = {"it1", "p1"}, description = "LIM-02 – text of charLimit+1 characters is rejected with 400 and an error body")
    public void textOverCharLimitIsRejected() {
        assertError400(client.translate(TranslateRequests.enToEs(TranslateRequests.text(TestConfig.CHAR_LIMIT + 1))));
    }

    @Test(groups = {"it1", "p2", "open-question"}, description = "LIM-03 [Q-2] – batch whose total length exceeds charLimit is rejected")
    public void batchOverCharLimitInTotalIsRejected() {
        int itemLength = TestConfig.CHAR_LIMIT / 2;
        List<String> items = TranslateRequests.batch(Math.min(3, TestConfig.BATCH_LIMIT), itemLength);
        assertThat(items.stream().mapToInt(String::length).sum()).as("precondition: total over limit").isGreaterThan(TestConfig.CHAR_LIMIT);
        assertError400(client.translate(TranslateRequests.enToEs(items)));
    }

    @Test(groups = {"it1", "p1"}, description = "LIM-04 – batch of exactly batchLimit texts is accepted")
    public void batchAtBatchLimitIsAccepted() {
        Response r = client.translate(TranslateRequests.enToEs(TranslateRequests.batch(TestConfig.BATCH_LIMIT, 10)));
        r.then().statusCode(200).body(matchesJsonSchemaInClasspath("schemas/translate-success.json"));
        assertThat(r.jsonPath().getList("translatedText")).as(r.asString()).hasSize(TestConfig.BATCH_LIMIT);
    }

    @Test(groups = {"it1", "p1"}, description = "LIM-05 – batch of batchLimit+1 texts is rejected with 400 and an error body")
    public void batchOverBatchLimitIsRejected() {
        assertError400(client.translate(TranslateRequests.enToEs(TranslateRequests.batch(TestConfig.BATCH_LIMIT + 1, 10))));
    }
}
