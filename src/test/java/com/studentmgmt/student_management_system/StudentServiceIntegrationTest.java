package com.studentmgmt.student_management_system;

import com.studentmgmt.student_management_system.dto.PagedStudentResponse;
import com.studentmgmt.student_management_system.dto.StudentStatsResponse;
import com.studentmgmt.student_management_system.exception.DuplicateResourceException;
import com.studentmgmt.student_management_system.exception.StudentValidationException;
import com.studentmgmt.student_management_system.model.Student;
import com.studentmgmt.student_management_system.model.StudentStatus;
import com.studentmgmt.student_management_system.service.StudentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class StudentServiceIntegrationTest {

    @Autowired
    private StudentService studentService;

    private Student buildStudent(String number, String first, String last, String email, String course, int year) {
        Student student = new Student();
        student.setStudentNumber(number);
        student.setFirstName(first);
        student.setLastName(last);
        student.setEmail(email);
        student.setCourse(course);
        student.setYearLevel(year);
        return student;
    }

    @Test
    void createStudentNormalizesFieldsAndSetsDefaults() {
        Student created = studentService.createStudent(
                buildStudent("  2026-0001  ", "  Ada ", " Lovelace  ", "  ADA@EXAMPLE.COM ", " bscs ", 2)
        );

        assertNotNull(created.getId());
        assertEquals("2026-0001", created.getStudentNumber());
        assertEquals("Ada", created.getFirstName());
        assertEquals("Lovelace", created.getLastName());
        assertEquals("ada@example.com", created.getEmail());
        assertEquals("BSCS", created.getCourse());
        assertEquals(StudentStatus.ACTIVE, created.getStatus());
        assertNotNull(created.getCreatedAt());
        assertNotNull(created.getUpdatedAt());
    }

    @Test
    void createStudentRejectsDuplicatesCaseInsensitively() {
        studentService.createStudent(
                buildStudent("2026-0010", "Grace", "Hopper", "grace@example.com", "BSIT", 3)
        );

        DuplicateResourceException ex = assertThrows(DuplicateResourceException.class, () ->
                studentService.createStudent(
                        buildStudent("2026-0010", "Other", "Person", "GRACE@example.com", "BSCS", 1)
                )
        );

        assertTrue(ex.getFieldErrors().containsKey("studentNumber"));
        assertTrue(ex.getFieldErrors().containsKey("email"));
    }

    @Test
    void createStudentRejectsInvalidFields() {
        Student invalid = buildStudent("", "", "", "not-an-email", "", 0);
        invalid.setContactNumber("abc");
        invalid.setDateOfBirth(LocalDate.now().plusDays(1));

        StudentValidationException ex = assertThrows(StudentValidationException.class, () ->
                studentService.createStudent(invalid)
        );

        assertTrue(ex.getFieldErrors().containsKey("studentNumber"));
        assertTrue(ex.getFieldErrors().containsKey("firstName"));
        assertTrue(ex.getFieldErrors().containsKey("lastName"));
        assertTrue(ex.getFieldErrors().containsKey("email"));
        assertTrue(ex.getFieldErrors().containsKey("course"));
        assertTrue(ex.getFieldErrors().containsKey("yearLevel"));
        assertTrue(ex.getFieldErrors().containsKey("contactNumber"));
        assertTrue(ex.getFieldErrors().containsKey("dateOfBirth"));
    }

    @Test
    void searchFilterStatsCoursesAndExportWorkTogether() {
        Student s1 = buildStudent("2026-1001", "Alice", "Smith", "alice@example.com", "BSCS", 1);
        Student s2 = buildStudent("2026-1002", "Bob", "Jones", "bob@example.com", "BSIT", 4);
        s2.setStatus(StudentStatus.GRADUATED);
        Student s3 = buildStudent("2026-1003", "Charlie", "Brown", "charlie@example.com", "BSCS", 2);
        s3.setAddress("123 Main St, Suite 4");

        studentService.createStudent(s1);
        studentService.createStudent(s2);
        studentService.createStudent(s3);

        PagedStudentResponse<Student> bscs = studentService.searchStudents(
                null, "bscs", null, StudentStatus.ACTIVE, 0, 10, "studentNumber", "asc"
        );
        assertEquals(2, bscs.totalElements());
        assertEquals("2026-1001", bscs.content().get(0).getStudentNumber());

        PagedStudentResponse<Student> queryMatch = studentService.searchStudents(
                "jones", null, null, null, 0, 10, "id", "desc"
        );
        assertEquals(1, queryMatch.totalElements());
        assertEquals("Bob", queryMatch.content().get(0).getFirstName());

        List<String> courses = studentService.getCourses();
        assertEquals(List.of("BSCS", "BSIT"), courses);

        StudentStatsResponse stats = studentService.getStats();
        assertEquals(3, stats.totalStudents());
        assertEquals(2, stats.activeStudents());
        assertEquals(1, stats.graduatedStudents());
        assertEquals(2, stats.totalCourses());

        String csv = studentService.exportToCsv(null, "BSCS", null, null);
        assertTrue(csv.startsWith("Student Number,First Name,"));
        assertTrue(csv.contains("2026-1001"));
        assertTrue(csv.contains("\"123 Main St, Suite 4\""));
        assertFalse(csv.contains("2026-1002"));
    }

    @Test
    void updateStatusAndDeleteWorkAndMissingIdThrows404() {
        Student created = studentService.createStudent(
                buildStudent("2026-2001", "Alan", "Turing", "alan@example.com", "BSCS", 4)
        );

        Student updated = studentService.updateStatus(created.getId(), StudentStatus.GRADUATED);
        assertEquals(StudentStatus.GRADUATED, updated.getStatus());

        studentService.deleteStudent(created.getId());
        assertThrows(ResponseStatusException.class, () -> studentService.getStudentById(created.getId()));
    }
}
