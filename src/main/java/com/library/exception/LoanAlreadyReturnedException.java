package com.library.exception;

/** Thrown when returning a loan that was already returned. */
public class LoanAlreadyReturnedException extends LibraryException {
    public LoanAlreadyReturnedException(String message) {
        super(message);
    }
}
