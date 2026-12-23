package com.example.internship.exception;

/// Thrown when a request breaks a business rule.
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
