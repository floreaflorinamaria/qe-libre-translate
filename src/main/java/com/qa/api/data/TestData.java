package com.qa.api.data;

import java.util.UUID;

public final class TestData {

    public static final String FRENCH_SENTENCE = "Bonjour, comment allez-vous aujourd'hui ?";

    private TestData() {
    }

    public static String unique(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
    }
}
