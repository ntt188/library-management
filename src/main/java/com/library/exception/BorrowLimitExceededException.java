package com.library.exception;

/** Thrown when a member already borrows the maximum number of books. */
public class BorrowLimitExceededException extends LibraryException {
    public BorrowLimitExceededException(String message) {
        super(message);
    }
}
