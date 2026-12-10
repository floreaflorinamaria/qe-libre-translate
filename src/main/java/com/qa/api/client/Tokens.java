package com.qa.api.client;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public final class Tokens {

    private static final Map<String, String> CACHE = new ConcurrentHashMap<>();

    private Tokens() {
    }

    public static String get(String user, Supplier<String> login) {
        return CACHE.computeIfAbsent(user, ignored -> login.get());
    }

    public static void evict(String user) {
        CACHE.remove(user);
    }
}
