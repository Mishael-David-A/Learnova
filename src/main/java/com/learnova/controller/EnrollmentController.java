package com.learnova.controller;

import com.learnova.model.Course;
import com.learnova.model.Enrollment;
import com.learnova.model.User;
import com.learnova.repository.CourseRepository;
import com.learnova.repository.EnrollmentRepository;
import com.learnova.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/enrollments")
@CrossOrigin(
        origins = "http://localhost:5173",
        allowCredentials = "true"
)
public class EnrollmentController {

    private final EnrollmentRepository enrollmentRepository;
    private final UserRepository userRepository;
    private final CourseRepository courseRepository;

    public EnrollmentController(
            EnrollmentRepository enrollmentRepository,
            UserRepository userRepository,
            CourseRepository courseRepository
    ) {
        this.enrollmentRepository = enrollmentRepository;
        this.userRepository = userRepository;
        this.courseRepository = courseRepository;
    }

    @PostMapping("/course/{courseId}")
    public ResponseEntity<?> enrollInCourse(
            @PathVariable Long courseId,
            Authentication authentication
    ) {
        String email = authentication.getName();

        User student = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new RuntimeException("Course not found"));

        if (enrollmentRepository.findByStudentIdAndCourseId(
                student.getId(),
                course.getId()
        ).isPresent()) {
            return ResponseEntity.badRequest().body("You are already enrolled in this course");
        }

        Enrollment enrollment = new Enrollment();
        enrollment.setStudent(student);
        enrollment.setCourse(course);

        enrollmentRepository.save(enrollment);

        return ResponseEntity.ok("Enrolled successfully!");
    }

    @GetMapping("/my")
    public List<Enrollment> getMyEnrollments(Authentication authentication) {
        String email = authentication.getName();

        User student = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        return enrollmentRepository.findByStudentId(student.getId());
    }

    @GetMapping("/course/{courseId}/students")
    public ResponseEntity<?> getEnrolledStudents(
            @PathVariable Long courseId,
            Authentication authentication
    ) {
        String email = authentication.getName();

        User instructor = userRepository.findByEmail(email)
                .orElse(null);

        if (instructor == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("User not found");
        }

        Course course = courseRepository.findById(courseId)
                .orElse(null);

        if (course == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("Course not found");
        }

        if (course.getInstructor() == null
                || !course.getInstructor().getId().equals(instructor.getId())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("You can only view students for your own courses");
        }

        List<Enrollment> enrollments =
                enrollmentRepository.findByCourseId(courseId);

        List<String> studentNames = enrollments.stream()
                .map(enrollment -> enrollment.getStudent().getName())
                .toList();

        return ResponseEntity.ok(studentNames);
    }

    @DeleteMapping("/course/{courseId}")
    public ResponseEntity<?> unenrollFromCourse(@PathVariable Long courseId) {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Not logged in");
        }

        String email = authentication.getName();

        User student = userRepository.findByEmail(email)
                .orElse(null);

        if (student == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("User not found");
        }

        Course course = courseRepository.findById(courseId)
                .orElse(null);

        if (course == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("Course not found");
        }

        Enrollment enrollment = enrollmentRepository.findByStudentIdAndCourseId(
                student.getId(),
                courseId
        ).orElse(null);

        if (enrollment == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("You are not enrolled in this course");
        }

        enrollmentRepository.delete(enrollment);

        return ResponseEntity.ok("Unenrolled successfully");
    }
}