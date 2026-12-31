package com.situation.telemetry.persistence;

/**
 * Persistence abstraction for mobile unit operational state.
 *
 * <p>Transaction boundaries are managed by the caller.
 */
public interface MobileUnitStateRepository {

    /**
     * Inserts a new mobile unit state or updates the existing
     * state identified by its mobile unit ID.
     *
     * <p>This operation does not provide event deduplication
     * or stale event protection.
     *
     * @param state operational state to persist, must not be null
     * @throws IllegalArgumentException if state is null
     */
    void upsert(MobileUnitState state);
}
