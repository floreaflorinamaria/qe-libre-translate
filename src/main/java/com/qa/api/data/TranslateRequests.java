package com.qa.api.data;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.IntStream;

public final class TranslateRequests {

    private static final String[] WORDS = {"hello", "world", "morning", "house", "green", "river", "table", "light", "music", "friend"};

    private TranslateRequests() {
    }

    public static Map<String, Object> of(Object q, String source, String target) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("q", q);
        body.put("source", source);
        body.put("target", target);
        return body;
    }

    public static Map<String, Object> enToEs(Object q) {
        return of(q, "en", "es");
    }

    public static Map<String, Object> without(String field) {
        Map<String, Object> body = enToEs(text(20));
        body.remove(field);
        return body;
    }

    public static Map<String, Object> with(String field, Object value) {
        Map<String, Object> body = enToEs(text(20));
        body.put(field, value);
        return body;
    }

    /** ASCII words joined by spaces, cut to exactly {@code length} chars (1 char == 1 code point). */
    public static String text(int length) {
        StringBuilder sb = new StringBuilder();
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        while (sb.length() < length) {
            sb.append(WORDS[rnd.nextInt(WORDS.length)]).append(' ');
        }
        String s = sb.substring(0, length);
        return s.endsWith(" ") ? s.substring(0, length - 1) + "x" : s;
    }

    public static List<String> batch(int size, int itemLength) {
        return IntStream.range(0, size).mapToObj(i -> text(itemLength)).toList();
    }
}
