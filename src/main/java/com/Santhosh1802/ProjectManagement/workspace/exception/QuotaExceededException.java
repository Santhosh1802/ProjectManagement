package com.Santhosh1802.ProjectManagement.workspace.exception;

public class QuotaExceededException extends RuntimeException {
    public QuotaExceededException(String message) {
        super(message);
    }
}
