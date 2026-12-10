package com.qa.api.util;

import java.util.List;

public record PollResult<T>(List<T> history, boolean timedOut) {

    public T last() {
        return history.isEmpty() ? null : history.get(history.size() - 1);
    }
}
