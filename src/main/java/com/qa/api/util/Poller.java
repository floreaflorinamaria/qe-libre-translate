package com.qa.api.util;

import com.qa.api.config.TestConfig;
import org.awaitility.Awaitility;
import org.awaitility.core.ConditionTimeoutException;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

public final class Poller {

    private Poller() {
    }

    public static <T> PollResult<T> pollUntil(String description, Supplier<T> call, Predicate<T> done) {
        List<T> history = new ArrayList<>();
        try {
            Awaitility.await(description)
                    .pollInSameThread()
                    .pollDelay(Duration.ZERO)
                    .pollInterval(TestConfig.POLL_INTERVAL)
                    .atMost(TestConfig.POLL_TIMEOUT)
                    .until(() -> {
                        T value = call.get();
                        history.add(value);
                        return done.test(value);
                    });
            return new PollResult<>(new ArrayList<>(history), false);
        } catch (ConditionTimeoutException e) {
            return new PollResult<>(new ArrayList<>(history), true);
        }
    }
}
