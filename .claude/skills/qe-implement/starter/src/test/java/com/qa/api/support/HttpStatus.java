package com.qa.api.support;

import org.hamcrest.Matcher;

import static org.hamcrest.Matchers.both;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.lessThan;

public final class HttpStatus {

    private HttpStatus() {
    }

    public static Matcher<Integer> success() {
        return both(greaterThanOrEqualTo(200)).and(lessThan(300));
    }

    public static Matcher<Integer> clientError() {
        return both(greaterThanOrEqualTo(400)).and(lessThan(500));
    }
}
