package com.studentmgmt.student_management_system.repository;

import com.studentmgmt.student_management_system.model.Student;
import com.studentmgmt.student_management_system.model.StudentStatus;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public final class StudentSpecifications {

    private StudentSpecifications() {
    }

    public static Specification<Student> withFilters(
            String query,
            String course,
            Integer yearLevel,
            StudentStatus status) {

        return (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (query != null && !query.isBlank()) {
                String pattern = "%" + query.trim().toLowerCase() + "%";
                Predicate byStudentNumber = cb.like(cb.lower(root.get("studentNumber")), pattern);
                Predicate byFirstName = cb.like(cb.lower(root.get("firstName")), pattern);
                Predicate byLastName = cb.like(cb.lower(root.get("lastName")), pattern);
                Predicate byEmail = cb.like(cb.lower(root.get("email")), pattern);
                Predicate byCourse = cb.like(cb.lower(root.get("course")), pattern);
                predicates.add(cb.or(byStudentNumber, byFirstName, byLastName, byEmail, byCourse));
            }

            if (course != null && !course.isBlank()) {
                predicates.add(cb.equal(cb.upper(root.get("course")), course.trim().toUpperCase()));
            }

            if (yearLevel != null) {
                predicates.add(cb.equal(root.get("yearLevel"), yearLevel));
            }

            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
