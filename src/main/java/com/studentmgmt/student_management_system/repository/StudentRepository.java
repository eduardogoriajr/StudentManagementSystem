package com.studentmgmt.student_management_system.repository;

import com.studentmgmt.student_management_system.model.Student;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudentRepository extends JpaRepository<Student, Long> {

    boolean existsByStudentNumber(String studentNumber);

    boolean existsByEmail(String email);

    boolean existsByStudentNumberAndIdNot(String studentNumber, Long id);

    boolean existsByEmailAndIdNot(String email, Long id);
}