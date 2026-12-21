package com.studentmgmt.student_management_system.service;

import com.studentmgmt.student_management_system.dto.PagedStudentResponse;
import com.studentmgmt.student_management_system.dto.StudentStatsResponse;
import com.studentmgmt.student_management_system.exception.DuplicateResourceException;
import com.studentmgmt.student_management_system.exception.StudentValidationException;
import com.studentmgmt.student_management_system.model.Student;
import com.studentmgmt.student_management_system.model.StudentStatus;
import com.studentmgmt.student_management_system.repository.StudentRepository;
import com.studentmgmt.student_management_system.repository.StudentSpecifications;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class StudentService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "id", "studentNumber", "firstName", "lastName", "email", "course", "yearLevel", "status", "createdAt"
    );

    private static final int MAX_PAGE_SIZE = 100;

    private final StudentRepository studentRepository;
    private final Validator validator;

    public StudentService(StudentRepository studentRepository, Validator validator) {
        this.studentRepository = studentRepository;
        this.validator = validator;
    }

    @Transactional(readOnly = true)
    public PagedStudentResponse<Student> searchStudents(
            String query,
            String course,
            Integer yearLevel,
            StudentStatus status,
            int page,
            int size,
            String sortBy,
            String sortDir) {

        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), MAX_PAGE_SIZE);
        String safeSortField = ALLOWED_SORT_FIELDS.contains(sortBy) ? sortBy : "id";
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;

        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(direction, safeSortField));
        Specification<Student> spec = StudentSpecifications.withFilters(query, course, yearLevel, status);
        Page<Student> result = studentRepository.findAll(spec, pageable);

        return new PagedStudentResponse<>(
                result.getContent(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages(),
                result.isFirst(),
                result.isLast()
        );
    }

    @Transactional(readOnly = true)
    public List<Student> getAllForExport(String query, String course, Integer yearLevel, StudentStatus status) {
        Specification<Student> spec = StudentSpecifications.withFilters(query, course, yearLevel, status);
        return studentRepository.findAll(spec, Sort.by(Sort.Direction.ASC, "studentNumber"));
    }

    @Transactional(readOnly = true)
    public Student getStudentById(Long id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Student not found: " + id
                ));
    }

    @Transactional(readOnly = true)
    public List<String> getCourses() {
        return studentRepository.findDistinctCourses();
    }

    @Transactional(readOnly = true)
    public StudentStatsResponse getStats() {
        long total = studentRepository.count();
        long active = studentRepository.countByStatus(StudentStatus.ACTIVE);
        long inactive = studentRepository.countByStatus(StudentStatus.INACTIVE);
        long graduated = studentRepository.countByStatus(StudentStatus.GRADUATED);
        long dropped = studentRepository.countByStatus(StudentStatus.DROPPED);

        Map<String, Long> byCourse = new LinkedHashMap<>();
        for (Object[] row : studentRepository.countStudentsByCourse()) {
            byCourse.put((String) row[0], (Long) row[1]);
        }

        return new StudentStatsResponse(total, active, inactive, graduated, dropped, byCourse.size(), byCourse);
    }

    @Transactional
    public Student createStudent(Student student) {
        normalizeStudent(student);
        validateStudent(student);
        checkDuplicatesOrThrow(student, null);
        return studentRepository.save(student);
    }

    @Transactional
    public Student updateStudent(Long id, Student updated) {
        Student existing = getStudentById(id);

        normalizeStudent(updated);
        validateStudent(updated);
        checkDuplicatesOrThrow(updated, id);

        existing.setStudentNumber(updated.getStudentNumber());
        existing.setFirstName(updated.getFirstName());
        existing.setMiddleName(updated.getMiddleName());
        existing.setLastName(updated.getLastName());
        existing.setEmail(updated.getEmail());
        existing.setContactNumber(updated.getContactNumber());
        existing.setDateOfBirth(updated.getDateOfBirth());
        existing.setAddress(updated.getAddress());
        existing.setCourse(updated.getCourse());
        existing.setYearLevel(updated.getYearLevel());
        existing.setStatus(updated.getStatus());

        return studentRepository.save(existing);
    }

    @Transactional
    public Student updateStatus(Long id, StudentStatus status) {
        Student existing = getStudentById(id);
        existing.setStatus(status);
        return studentRepository.save(existing);
    }

    @Transactional
    public void deleteStudent(Long id) {
        Student existing = getStudentById(id);
        studentRepository.delete(existing);
    }

    public String exportToCsv(String query, String course, Integer yearLevel, StudentStatus status) {
        List<Student> students = getAllForExport(query, course, yearLevel, status);
        StringBuilder csv = new StringBuilder();
        csv.append("Student Number,First Name,Middle Name,Last Name,Email,Contact Number,Date of Birth,Address,Course,Year Level,Status\n");

        for (Student s : students) {
            csv.append(escapeCsv(s.getStudentNumber())).append(',')
                    .append(escapeCsv(s.getFirstName())).append(',')
                    .append(escapeCsv(s.getMiddleName())).append(',')
                    .append(escapeCsv(s.getLastName())).append(',')
                    .append(escapeCsv(s.getEmail())).append(',')
                    .append(escapeCsv(s.getContactNumber())).append(',')
                    .append(escapeCsv(s.getDateOfBirth() != null ? s.getDateOfBirth().toString() : "")).append(',')
                    .append(escapeCsv(s.getAddress())).append(',')
                    .append(escapeCsv(s.getCourse())).append(',')
                    .append(s.getYearLevel()).append(',')
                    .append(escapeCsv(s.getStatus() != null ? s.getStatus().name() : ""))
                    .append('\n');
        }
        return csv.toString();
    }

    private void normalizeStudent(Student student) {
        student.setStudentNumber(trimToNull(student.getStudentNumber()));
        student.setFirstName(trimToNull(student.getFirstName()));
        student.setMiddleName(trimToNull(student.getMiddleName()));
        student.setLastName(trimToNull(student.getLastName()));

        String email = trimToNull(student.getEmail());
        student.setEmail(email != null ? email.toLowerCase() : null);

        student.setContactNumber(trimToNull(student.getContactNumber()));
        student.setAddress(trimToNull(student.getAddress()));

        String course = trimToNull(student.getCourse());
        student.setCourse(course != null ? course.toUpperCase() : null);

        if (student.getStatus() == null) {
            student.setStatus(StudentStatus.ACTIVE);
        }
    }

    private void validateStudent(Student student) {
        Set<ConstraintViolation<Student>> violations = validator.validate(student);
        if (violations.isEmpty()) {
            return;
        }

        Map<String, String> errors = new LinkedHashMap<>();
        for (ConstraintViolation<Student> violation : violations) {
            String field = violation.getPropertyPath().toString();
            errors.putIfAbsent(field, violation.getMessage());
        }
        throw new StudentValidationException(errors);
    }

    private void checkDuplicatesOrThrow(Student student, Long existingId) {
        Map<String, String> errors = new LinkedHashMap<>();

        if (student.getStudentNumber() != null) {
            boolean duplicate = existingId == null
                    ? studentRepository.existsByStudentNumberIgnoreCase(student.getStudentNumber())
                    : studentRepository.existsByStudentNumberIgnoreCaseAndIdNot(student.getStudentNumber(), existingId);
            if (duplicate) {
                errors.put("studentNumber", "Student number already exists");
            }
        }

        if (student.getEmail() != null) {
            boolean duplicate = existingId == null
                    ? studentRepository.existsByEmailIgnoreCase(student.getEmail())
                    : studentRepository.existsByEmailIgnoreCaseAndIdNot(student.getEmail(), existingId);
            if (duplicate) {
                errors.put("email", "Email already exists");
            }
        }

        if (!errors.isEmpty()) {
            throw new DuplicateResourceException(errors);
        }
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        String sanitized = value;
        if (!sanitized.isEmpty()) {
            char first = sanitized.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@') {
                sanitized = "'" + sanitized;
            }
        }
        if (sanitized.contains(",") || sanitized.contains("\"") || sanitized.contains("\n") || sanitized.contains("\r")) {
            return "\"" + sanitized.replace("\"", "\"\"") + "\"";
        }
        return sanitized;
    }
}
