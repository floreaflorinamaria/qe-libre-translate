package com.qa.api.tests;

import com.qa.api.data.TranslateRequests;
import com.qa.api.support.BaseApiTest;
import io.restassured.response.Response;
import org.assertj.core.api.SoftAssertions;
import org.testng.annotations.Test;

import java.util.List;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;

public class TranslateContractTests extends BaseApiTest {

    @Test(groups = {"it1", "p1"}, description = "TR-01 – valid single and batch translations match the success schema")
    public void validTranslationsMatchSuccessSchema() {
        Response single = client.translate(TranslateRequests.enToEs(TranslateRequests.text(30)));
        single.then().statusCode(200).contentType("application/json")
                .body(matchesJsonSchemaInClasspath("schemas/translate-success.json"));

        Response batch = client.translate(TranslateRequests.enToEs(TranslateRequests.batch(2, 20)));
        batch.then().statusCode(200).contentType("application/json")
                .body(matchesJsonSchemaInClasspath("schemas/translate-success.json"));

        SoftAssertions soft = new SoftAssertions();
        soft.assertThat(single.jsonPath().<Object>get("translatedText")).as("single: %s", single.asString()).isInstanceOf(String.class);
        soft.assertThat(batch.jsonPath().<List<String>>get("translatedText")).as("batch: %s", batch.asString()).hasSize(2);
        soft.assertAll();
    }

    @Test(groups = {"it1", "p2"}, description = "TR-02 – auto-detect adds detectedLanguage with language and confidence")
    public void autoDetectReportsDetectedLanguage() {
        Response r = client.translate(TranslateRequests.of("Bonjour, comment allez-vous aujourd'hui ?", "auto", "en"));
        r.then().statusCode(200).body(matchesJsonSchemaInClasspath("schemas/translate-success.json"));

        SoftAssertions soft = new SoftAssertions();
        soft.assertThat(r.jsonPath().getString("detectedLanguage.language")).as(r.asString()).isEqualTo("fr");
        soft.assertThat(r.jsonPath().getFloat("detectedLanguage.confidence")).as(r.asString()).isBetween(0f, 100f);
        soft.assertAll();
    }
}
