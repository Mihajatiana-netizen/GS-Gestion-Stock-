package com.gestionstock.config;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;

public final class Async {
    private static final ExecutorService IO = Executors.newVirtualThreadPerTaskExecutor();
    private Async() {}
    public static <T> CompletableFuture<T> supply(Supplier<T> operation) { return CompletableFuture.supplyAsync(operation, IO); }
    public static void close() { IO.close(); }
}
