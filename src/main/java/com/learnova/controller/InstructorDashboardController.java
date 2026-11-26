package com.learnova.controller;

import com.learnova.model.Course;
import com.learnova.model.Enrollment;
import com.learnova.model.User;
import com.learnova.repository.CourseRepository;
import com.learnova.repository.EnrollmentRepository;
import com.learnova.repository.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/instructor/dashboard")
public class InstructorDashboardController {

    private final CourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final UserRepository userRepository;

    public InstructorDashboardController(
            CourseRepository courseRepository,
            EnrollmentRepository enrollmentRepository,
            UserRepository userRepository
    ) {
        this.courseRepository = courseRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.userRepository = userRepository;
    }

    @GetMapping
    public ResponseEntity<?> getDashboard(Authentication authentication) {

        String email = authentication.getName();

        User instructor = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        List<Course> myCourses =
                courseRepository.findByInstructorId(instructor.getId());

        int totalCourses = myCourses.size();

        int totalStudents = 0;

        for (Course course : myCourses) {
            List<Enrollment> enrollments =
                    enrollmentRepository.findByCourseId(course.getId());

            totalStudents = totalStudents + enrollments.size();
        }

        Map<String, Object> dashboard = new HashMap<>();

        dashboard.put("totalCourses", totalCourses);
        dashboard.put("totalStudents", totalStudents);
        dashboard.put("courses", myCourses);

        return ResponseEntity.ok(dashboard);
    }
}