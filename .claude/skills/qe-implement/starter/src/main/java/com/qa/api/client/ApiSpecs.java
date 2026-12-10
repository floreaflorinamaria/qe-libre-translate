package com.qa.api.client;

import com.qa.api.config.TestConfig;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;

import static io.restassured.RestAssured.given;

public final class ApiSpecs {

    private static final RequestSpecification JSON = new RequestSpecBuilder()
            .setBaseUri(TestConfig.BASE_URI)
            .setContentType(ContentType.JSON)
            .setAccept(ContentType.JSON)
            .build();

    private ApiSpecs() {
    }

    public static RequestSpecification json() {
        return given().spec(JSON);
    }
}
