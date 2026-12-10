package com.qa.api.client;

import com.qa.api.config.TestConfig;
import io.restassured.RestAssured;
import io.restassured.response.Response;

import java.io.File;

public class FileClient {

    public Response translateFile(File file, String source, String target) {
        return RestAssured.given().baseUri(TestConfig.BASE_URI).multiPart("file", file).multiPart("source", source).multiPart("target", target)
                .post("/translate_file");
    }

    public Response download(String url) {
        return RestAssured.given().get(url);
    }

    public Response downloadByName(String name) {
        return RestAssured.given().baseUri(TestConfig.BASE_URI).get("/download_file/{name}", name);
    }
}
