package com.studentmgmt.student_management_system.controller;

import com.studentmgmt.student_management_system.model.Student;
import com.studentmgmt.student_management_system.service.StudentService;

import jakarta.validation.Valid;
import jakarta.validation.Validator;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.validation.beanvalidation.SpringValidatorAdapter;

import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;

@RestController
@RequestMapping("/api/students")
public class StudentController {

    private final StudentService studentService;
    private final SpringValidatorAdapter validator;

    public StudentController(
            StudentService studentService,
            Validator validator) {
        this.studentService = studentService;
        this.validator = new SpringValidatorAdapter(validator);
    }

    @GetMapping
    public List<Student> getAll() {
        return studentService.getAllStudents();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Student> getById(@PathVariable Long id) {
        return ResponseEntity.ok(studentService.getStudentById(id));
    }

    // POST - Check duplicates FIRST, then required fields
    @PostMapping
    public ResponseEntity<?> create(@RequestBody Student student) {

        Map<String, String> duplicateErrors =
                studentService.checkDuplicates(student, null);

        if (!duplicateErrors.isEmpty()) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of(
                            "status", 409,
                            "error", "Duplicate Information",
                            "messages", duplicateErrors
                    ));
        }

        Map<String, String> validationErrors = validateStudent(student);

        if (!validationErrors.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                    .body(Map.of(
                            "status", 422,
                            "error", "Validation Failed",
                            "messages", validationErrors
                    ));
        }

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(studentService.createStudent(student));
    }

    // PUT - Check duplicates FIRST, then required fields
    @PutMapping("/{id}")
    public ResponseEntity<?> update(
            @PathVariable Long id,
            @RequestBody Student student) {

        studentService.getStudentById(id);

        Map<String, String> duplicateErrors =
                studentService.checkDuplicates(student, id);

        if (!duplicateErrors.isEmpty()) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of(
                            "status", 409,
                            "error", "Duplicate Information",
                            "messages", duplicateErrors
                    ));
        }

        Map<String, String> validationErrors = validateStudent(student);

        if (!validationErrors.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                    .body(Map.of(
                            "status", 422,
                            "error", "Validation Failed",
                            "messages", validationErrors
                    ));
        }

        return ResponseEntity.ok(
                studentService.updateStudent(id, student)
        );
    }

    // Validate model fields
    private Map<String, String> validateStudent(Student student) {

        BindingResult result =
                new BeanPropertyBindingResult(student, "student");

        validator.validate(student, result);

        Map<String, String> errors = new LinkedHashMap<>();

        result.getFieldErrors().forEach(error ->
                errors.putIfAbsent(
                        error.getField(),
                        error.getDefaultMessage()
                )
        );

        return errors;
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        studentService.deleteStudent(id);
        return ResponseEntity.noContent().build();
    }
}