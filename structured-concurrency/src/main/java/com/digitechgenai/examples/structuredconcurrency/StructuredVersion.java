package com.digitechgenai.examples.structuredconcurrency;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.StructuredTaskScope;
import java.util.concurrent.StructuredTaskScope.Subtask;

/**
 * The same handler with StructuredTaskScope (adapted from the example in JEP 543).
 * If findUser() fails, fetchOrder() is cancelled, and both subtasks have finished
 * before handle() returns or throws.
 *
 * <p>JDK 25-27: preview API, compile and run with --enable-preview. On these
 * releases join() reports a failed subtask with the unchecked
 * StructuredTaskScope.FailedException. In JDK 28 (final, JEP 543) the default
 * join() throws ExecutionException instead. This method compiles on both.
 */
public class StructuredVersion {

    public Response handle(Lookups lookups) throws ExecutionException, InterruptedException {
        try (var scope = StructuredTaskScope.open()) {
            Subtask<String> user = scope.fork(lookups::findUser);
            Subtask<Integer> order = scope.fork(lookups::fetchOrder);
            scope.join();   // waits for both; if one fails, the other is cancelled
            return new Response(user.get(), order.get());
        }
    }
}
