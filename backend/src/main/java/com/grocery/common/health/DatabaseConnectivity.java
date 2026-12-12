package com.grocery.common.health;

/**
 * Port for checking that the configured database accepts a connection.
 * Infrastructure implements this. Callers do not use JDBC types.
 */
public interface DatabaseConnectivity {

    boolean isAvailable();
}
