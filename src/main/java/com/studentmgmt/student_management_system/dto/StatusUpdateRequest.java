package com.studentmgmt.student_management_system.dto;

import com.studentmgmt.student_management_system.model.StudentStatus;
import jakarta.validation.constraints.NotNull;

public record StatusUpdateRequest(
        @NotNull(message = "Status is required")
        StudentStatus status
) {
}
