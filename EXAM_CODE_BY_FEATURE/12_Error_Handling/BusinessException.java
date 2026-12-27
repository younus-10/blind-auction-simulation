package com.blindauction.exception;

/**
 * Thrown when a business rule or auction validation constraint is violated.
 */
public class BusinessException extends RuntimeException {
    public BusinessException(String message) {
        super(message);
    }
}
