package com.qa.api.client;

import io.restassured.http.Method;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

public class ApiActions {

    private final Auth auth;

    public ApiActions() {
        this(Auth.NONE);
    }

    public ApiActions(Auth auth) {
        this.auth = auth;
    }

    public Response send(Method method, String path, Object body, Object... pathParams) {
        RequestSpecification spec = auth.applyTo(ApiSpecs.json());
        return body == null
                ? spec.request(method, path, pathParams)
                : spec.body(body).request(method, path, pathParams);
    }

    public Response sendWithContentType(Method method, String path, String contentType, String body) {
        return auth.applyTo(ApiSpecs.json()).contentType(contentType).body(body).request(method, path);
    }

    // Helpers fail on a non-2xx precondition with the response body, so a broken setup step
    // is reported as such instead of surfacing later as a confusing assertion failure.
    protected static Response requireSuccess(Response response, String action) {
        int code = response.statusCode();
        if (code < 200 || code >= 300) {
            throw new IllegalStateException(action + " failed with " + code + ": " + response.asString());
        }
        return response;
    }
}
