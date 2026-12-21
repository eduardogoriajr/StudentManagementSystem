package com.studentmgmt.student_management_system.exception;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class StudentValidationException extends RuntimeException {

    private final Map<String, String> fieldErrors;

    public StudentValidationException(Map<String, String> fieldErrors) {
        super("Validation failed");
        this.fieldErrors = Collections.unmodifiableMap(new LinkedHashMap<>(fieldErrors));
    }

    public Map<String, String> getFieldErrors() {
        return fieldErrors;
    }
}
