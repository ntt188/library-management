package com.library.exception;

/** Wraps low-level database errors (SQLException) so upper layers do not depend on JDBC. */
public class DataAccessException extends LibraryException {
    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
