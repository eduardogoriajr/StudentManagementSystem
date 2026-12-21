package com.studentmgmt.student_management_system.exception;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class DuplicateResourceException extends RuntimeException {

    private final Map<String, String> fieldErrors;

    public DuplicateResourceException(Map<String, String> fieldErrors) {
        super("Duplicate information detected");
        this.fieldErrors = Collections.unmodifiableMap(new LinkedHashMap<>(fieldErrors));
    }

    public Map<String, String> getFieldErrors() {
        return fieldErrors;
    }
}
