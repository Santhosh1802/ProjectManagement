package com.Santhosh1802.ProjectManagement.auth.exception;

public class UserPasswordInvalidException extends RuntimeException {
    public UserPasswordInvalidException(String message) {
        super(message);
    }
}
