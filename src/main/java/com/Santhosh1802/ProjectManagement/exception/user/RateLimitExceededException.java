package com.Santhosh1802.ProjectManagement.exception.user;

public class RateLimitExceededException extends RuntimeException {
    public RateLimitExceededException(String message) {
        super(message);
    }
}
