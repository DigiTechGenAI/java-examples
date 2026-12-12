package com.digitechgenai.examples.structuredconcurrency;

import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Two fake remote calls with configurable delay and failure, plus flags that
 * record what happened to {@code fetchOrder()} so tests can see whether it was
 * cancelled or left running.
 */
public class Lookups {

    private final Duration userDelay;
    private final boolean userFails;
    private final Duration orderDelay;

    private final AtomicBoolean orderCompleted = new AtomicBoolean(false);
    private final AtomicBoolean orderInterrupted = new AtomicBoolean(false);
    private final CountDownLatch orderFinished = new CountDownLatch(1);

    public Lookups(Duration userDelay, boolean userFails, Duration orderDelay) {
        this.userDelay = userDelay;
        this.userFails = userFails;
        this.orderDelay = orderDelay;
    }

    public String findUser() throws InterruptedException {
        Thread.sleep(userDelay);
        if (userFails) {
            throw new IllegalStateException("user service unavailable");
        }
        return "alice";
    }

    public Integer fetchOrder() throws InterruptedException {
        try {
            Thread.sleep(orderDelay);
            orderCompleted.set(true);
            return 42;
        } catch (InterruptedException e) {
            orderInterrupted.set(true);
            throw e;
        } finally {
            orderFinished.countDown();
        }
    }

    /** True if fetchOrder() ran to the end, even though nobody used its result. */
    public boolean orderCompleted() {
        return orderCompleted.get();
    }

    /** True if fetchOrder() was cancelled (interrupted) part-way through. */
    public boolean orderInterrupted() {
        return orderInterrupted.get();
    }

    /** True if fetchOrder() has stopped running, one way or the other. */
    public boolean orderFinished() {
        return orderFinished.getCount() == 0;
    }

    /** Waits until fetchOrder() has stopped running. */
    public boolean awaitOrderFinished(Duration timeout) throws InterruptedException {
        return orderFinished.await(timeout.toMillis(), java.util.concurrent.TimeUnit.MILLISECONDS);
    }
}
