package com.library.util;

import java.sql.Connection;

/**
 * Abstraction for "something that gives me a database connection".
 * JDBC repositories depend on this interface (Dependency Inversion), so tests can supply
 * a different database without changing repository code.
 */
public interface ConnectionProvider {
    Connection getConnection();
}
