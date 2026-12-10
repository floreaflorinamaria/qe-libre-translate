package com.qa.api.client;

import io.restassured.http.Method;
import io.restassured.response.Response;

import java.util.Map;

public class LibreTranslateClient extends ApiActions {

    public Response health() {
        return send(Method.GET, "/health", null);
    }

    public Response frontendSettings() {
        return send(Method.GET, "/frontend/settings", null);
    }

    public Response languages() {
        return send(Method.GET, "/languages", null);
    }

    public Response translate(Map<String, Object> body) {
        return send(Method.POST, "/translate", body);
    }

    public Response detect(Map<String, Object> body) {
        return send(Method.POST, "/detect", body);
    }
}
