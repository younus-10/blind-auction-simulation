package com.blindauction.exception;

/**
 * Thrown when a requested domain resource (auction, user, result) does not exist.
 */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
