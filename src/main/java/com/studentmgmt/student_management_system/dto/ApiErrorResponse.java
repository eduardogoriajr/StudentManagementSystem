package com.studentmgmt.student_management_system.dto;

import java.time.Instant;
import java.util.Map;

public record ApiErrorResponse(
        int status,
        String error,
        String message,
        Map<String, String> messages,
        String path,
        Instant timestamp
) {
}
