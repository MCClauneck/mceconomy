package io.github.mcclauneck.mceconomy.common.central;

import io.github.mcengine.mclibs.common.central.CentralServerException;

import java.io.IOException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

/**
 * Sends one change again when nobody knows whether the server applied it. Only
 * for a request with an operation id, which the server applies once.
 */
final class RepeatedChange {

    private static final int TRIES = 4;
    private static final int TOO_MANY_REQUESTS = 429;

    private RepeatedChange() {
    }

    /**
     * @param request Sends the request; every call sends the same one.
     * @param <T>     The answer.
     * @return The first clear answer, or the failure of the last try.
     */
    static <T> CompletableFuture<T> send(Supplier<CompletableFuture<T>> request) {
        return send(request, 1);
    }

    private static <T> CompletableFuture<T> send(Supplier<CompletableFuture<T>> request, int attempt) {
        return request.get().exceptionallyCompose(failure -> {
            if (attempt == TRIES || !isUnclear(failure)) {
                return CompletableFuture.failedFuture(failure);
            }
            return CompletableFuture.supplyAsync(() -> null,
                            CompletableFuture.delayedExecutor(attempt, TimeUnit.SECONDS))
                    .thenCompose(waited -> send(request, attempt + 1));
        });
    }

    /** No answer, or one that a busy or restarting server gives. */
    private static boolean isUnclear(Throwable failure) {
        Throwable cause = failure instanceof CompletionException && failure.getCause() != null
                ? failure.getCause() : failure;
        return cause instanceof CentralServerException refused
                ? refused.status() == TOO_MANY_REQUESTS || refused.status() >= 500
                : cause instanceof IOException || cause instanceof TimeoutException;
    }
}
