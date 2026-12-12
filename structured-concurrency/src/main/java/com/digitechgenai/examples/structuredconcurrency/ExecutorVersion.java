package com.digitechgenai.examples.structuredconcurrency;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;

/**
 * The classic approach: submit both lookups to an executor and join with get().
 * If findUser() fails, fetchOrder() is NOT cancelled and keeps running.
 */
public class ExecutorVersion {

    private final ExecutorService executor;

    public ExecutorVersion(ExecutorService executor) {
        this.executor = executor;
    }

    public Response handle(Lookups lookups) throws ExecutionException, InterruptedException {
        Future<String> user = executor.submit(lookups::findUser);
        Future<Integer> order = executor.submit(lookups::fetchOrder);
        return new Response(user.get(), order.get());
    }
}
