package com.studentmgmt.student_management_system.repository;

import com.studentmgmt.student_management_system.model.Student;
import com.studentmgmt.student_management_system.model.StudentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface StudentRepository extends JpaRepository<Student, Long>, JpaSpecificationExecutor<Student> {

    boolean existsByStudentNumberIgnoreCase(String studentNumber);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByStudentNumberIgnoreCaseAndIdNot(String studentNumber, Long id);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    long countByStatus(StudentStatus status);

    @Query("SELECT DISTINCT s.course FROM Student s ORDER BY s.course ASC")
    List<String> findDistinctCourses();

    @Query("SELECT s.course, COUNT(s) FROM Student s GROUP BY s.course ORDER BY s.course ASC")
    List<Object[]> countStudentsByCourse();
}
