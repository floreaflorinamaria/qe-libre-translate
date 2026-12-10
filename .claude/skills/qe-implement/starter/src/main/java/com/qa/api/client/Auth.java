package com.qa.api.client;

import io.restassured.specification.RequestSpecification;

@FunctionalInterface
public interface Auth {

    Auth NONE = spec -> spec;

    RequestSpecification applyTo(RequestSpecification spec);

    static Auth bearer(String token) {
        return header("Authorization", "Bearer " + token);
    }

    static Auth basic(String user, String password) {
        return spec -> spec.auth().preemptive().basic(user, password);
    }

    static Auth header(String name, String value) {
        return spec -> spec.header(name, value);
    }
}
