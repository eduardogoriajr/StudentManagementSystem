package com.studentmgmt.student_management_system.dto;

import java.util.Map;

public record StudentStatsResponse(
        long totalStudents,
        long activeStudents,
        long inactiveStudents,
        long graduatedStudents,
        long droppedStudents,
        long totalCourses,
        Map<String, Long> studentsByCourse
) {
}
