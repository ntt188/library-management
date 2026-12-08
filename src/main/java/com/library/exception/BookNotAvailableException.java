package com.library.exception;

/** Thrown when no copy of the book is available to borrow. */
public class BookNotAvailableException extends LibraryException {
    public BookNotAvailableException(String message) {
        super(message);
    }
}
