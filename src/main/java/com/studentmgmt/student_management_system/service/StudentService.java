package com.studentmgmt.student_management_system.service;

import com.studentmgmt.student_management_system.model.Student;
import com.studentmgmt.student_management_system.repository.StudentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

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
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student not found: " + id));
    }

    public Student createStudent(Student student) {
        if (student.getYearLevel() < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Year level must be 1 or higher");
        }
        if (studentRepository.existsByStudentNumber(student.getStudentNumber())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Student number already exists");
        }
        if (studentRepository.existsByEmail(student.getEmail())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already exists");
        }
        if (student.getCourse() != null) {
            student.setCourse(student.getCourse().trim().toUpperCase());
        }
        return studentRepository.save(student);
    }

    public Student updateStudent(Long id, Student updated) {
        Student existing = getStudentById(id);
        existing.setStudentNumber(updated.getStudentNumber());
        existing.setFirstName(updated.getFirstName());
        existing.setMiddleName(updated.getMiddleName());
        existing.setLastName(updated.getLastName());
        existing.setEmail(updated.getEmail());
        existing.setContactNumber(updated.getContactNumber());
        existing.setCourse(updated.getCourse() != null ? updated.getCourse().trim().toUpperCase() : null);
        existing.setYearLevel(updated.getYearLevel());
        return studentRepository.save(existing);
    }

    public void deleteStudent(Long id) {
        Student existing = getStudentById(id);
        studentRepository.delete(existing);
    }
}