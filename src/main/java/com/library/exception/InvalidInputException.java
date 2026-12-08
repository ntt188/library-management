package com.library.exception;

/** Thrown when user input fails validation (blank, wrong format, duplicate...). */
public class InvalidInputException extends LibraryException {
    public InvalidInputException(String message) {
        super(message);
    }
}
