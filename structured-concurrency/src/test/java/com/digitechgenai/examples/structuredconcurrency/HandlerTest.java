package com.digitechgenai.examples.structuredconcurrency;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class HandlerTest {

    private static final Duration FAST = Duration.ofMillis(50);
    private static final Duration SLOW = Duration.ofMillis(1500);

    private ExecutorService executor;

    @BeforeEach
    void setUp() {
        executor = Executors.newVirtualThreadPerTaskExecutor();
    }

    @AfterEach
    void tearDown() {
        executor.shutdownNow();
    }

    @Test
    void bothVersionsReturnTheSameResultWhenEverythingSucceeds() throws Exception {
        var forExecutor = new Lookups(FAST, false, FAST);
        var forScope = new Lookups(FAST, false, FAST);

        Response expected = new Response("alice", 42);
        assertThat(new ExecutorVersion(executor).handle(forExecutor)).isEqualTo(expected);
        assertThat(new StructuredVersion().handle(forScope)).isEqualTo(expected);
    }

    @Test
    void executorVersionLeavesFetchOrderRunningAfterFindUserFails() throws Exception {
        var lookups = new Lookups(FAST, true, SLOW);

        assertThatThrownBy(() -> new ExecutorVersion(executor).handle(lookups))
                .hasRootCauseMessage("user service unavailable");

        // handle() has already failed, but the order lookup is still running...
        assertThat(lookups.orderFinished()).isFalse();

        // ...and it runs to the end for a result nobody will read.
        assertThat(lookups.awaitOrderFinished(Duration.ofSeconds(5))).isTrue();
        assertThat(lookups.orderCompleted()).isTrue();
        assertThat(lookups.orderInterrupted()).isFalse();
    }

    @Test
    void structuredVersionCancelsFetchOrderWhenFindUserFails() {
        var lookups = new Lookups(FAST, true, SLOW);

        long start = System.nanoTime();
        assertThatThrownBy(() -> new StructuredVersion().handle(lookups))
                .hasRootCauseMessage("user service unavailable");
        Duration elapsed = Duration.ofNanos(System.nanoTime() - start);

        // When handle() throws, the order lookup has already stopped: it was cancelled.
        assertThat(lookups.orderFinished()).isTrue();
        assertThat(lookups.orderInterrupted()).isTrue();
        assertThat(lookups.orderCompleted()).isFalse();
        // ...and handle() failed fast, without waiting for the slow call.
        assertThat(elapsed).isLessThan(SLOW);
    }
}
