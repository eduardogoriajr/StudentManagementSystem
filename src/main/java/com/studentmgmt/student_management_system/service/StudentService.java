package com.studentmgmt.student_management_system.service;

import com.studentmgmt.student_management_system.model.Student;
import com.studentmgmt.student_management_system.repository.StudentRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;

@Service
public class StudentService {

    private final StudentRepository studentRepository;

    public StudentService(StudentRepository studentRepository) {
        this.studentRepository = studentRepository;
    }

    public List<Student> getAllStudents() {
        return studentRepository.findAll();
    }

    public Student getStudentById(Long id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Student not found: " + id
                ));
    }

    // Check duplicate Student Number and Email
    public Map<String, String> checkDuplicates(Student student, Long id) {

        Map<String, String> errors = new LinkedHashMap<>();

        String studentNumber = student.getStudentNumber() == null
                ? ""
                : student.getStudentNumber().trim();

        String email = student.getEmail() == null
                ? ""
                : student.getEmail().trim();

        if (!studentNumber.isEmpty()) {

            boolean duplicateStudentNumber = id == null
                    ? studentRepository.existsByStudentNumber(studentNumber)
                    : studentRepository.existsByStudentNumberAndIdNot(studentNumber, id);

            if (duplicateStudentNumber) {
                errors.put(
                        "studentNumber",
                        "Student number already exists"
                );
            }
        }

        if (!email.isEmpty()) {

            boolean duplicateEmail = id == null
                    ? studentRepository.existsByEmail(email)
                    : studentRepository.existsByEmailAndIdNot(email, id);

            if (duplicateEmail) {
                errors.put(
                        "email",
                        "Email already exists"
                );
            }
        }

        return errors;
    }

    // POST - Create student
    public Student createStudent(Student student) {

        student.setStudentNumber(student.getStudentNumber().trim());
        student.setEmail(student.getEmail().trim());

        if (student.getCourse() != null) {
            student.setCourse(student.getCourse().trim().toUpperCase());
        }

        return studentRepository.save(student);
    }

    // PUT - Update student
    public Student updateStudent(Long id, Student updated) {

        Student existing = getStudentById(id);

        existing.setStudentNumber(updated.getStudentNumber().trim());
        existing.setFirstName(updated.getFirstName());
        existing.setMiddleName(updated.getMiddleName());
        existing.setLastName(updated.getLastName());
        existing.setEmail(updated.getEmail().trim());
        existing.setContactNumber(updated.getContactNumber());

        existing.setCourse(
                updated.getCourse().trim().toUpperCase()
        );

        existing.setYearLevel(updated.getYearLevel());

        return studentRepository.save(existing);
    }

    // DELETE - Delete student
    public void deleteStudent(Long id) {
        Student existing = getStudentById(id);
        studentRepository.delete(existing);
    }
}