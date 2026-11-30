package com.Santhosh1802.ProjectManagement.tasks.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class TaskDependencyValidationException extends RuntimeException {
    public TaskDependencyValidationException(String message) {
        super(message);
    }
}
