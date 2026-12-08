package com.library.exception;

/** Thrown when a loan id does not exist. */
public class LoanNotFoundException extends LibraryException {
    public LoanNotFoundException(String message) {
        super(message);
    }
}
