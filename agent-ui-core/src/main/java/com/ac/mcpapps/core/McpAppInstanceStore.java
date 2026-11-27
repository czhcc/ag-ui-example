package com.ac.mcpapps.core;

import java.util.function.Function;

/** Updates must be atomic across replicas. Shared implementations must preserve this contract. */
public interface McpAppInstanceStore {
    /** Insert and return true only if no unexpired instance has the same creation key. */
    boolean putIfAbsent(McpAppInstance instance);
    <T> T update(String id, Function<McpAppInstance, T> operation);
    default boolean shared() { return false; }
}
