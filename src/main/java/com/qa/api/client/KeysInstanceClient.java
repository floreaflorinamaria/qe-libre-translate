package com.qa.api.client;

import com.qa.api.config.TestConfig;
import io.restassured.http.ContentType;
import io.restassured.response.Response;

import java.util.Map;

import static io.restassured.RestAssured.given;

public class KeysInstanceClient {

    public Response translate(Map<String, Object> body) {
        return given().baseUri(TestConfig.KEYS_BASE_URI).contentType(ContentType.JSON).body(body).post("/translate");
    }

    public Response health() {
        return given().baseUri(TestConfig.KEYS_BASE_URI).get("/health");
    }
}
