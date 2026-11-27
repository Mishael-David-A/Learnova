package com.learnova.controller;

import com.learnova.model.Course;
import com.learnova.model.Lesson;
import com.learnova.model.Review;
import com.learnova.model.User;
import com.learnova.repository.CourseRepository;
import com.learnova.repository.EnrollmentRepository;
import com.learnova.repository.LessonProgressRepository;
import com.learnova.repository.LessonRepository;
import com.learnova.repository.ReviewRepository;
import com.learnova.repository.UserRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/courses")
@CrossOrigin(origins = "http://localhost:5173")
public class CourseController {

    private final CourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final LessonRepository lessonRepository;
    private final LessonProgressRepository lessonProgressRepository;
    private final ReviewRepository reviewRepository;
    private final UserRepository userRepository;

    public CourseController(
            CourseRepository courseRepository,
            EnrollmentRepository enrollmentRepository,
            LessonRepository lessonRepository,
            LessonProgressRepository lessonProgressRepository,
            ReviewRepository reviewRepository,
            UserRepository userRepository
    ) {
        this.courseRepository = courseRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.lessonRepository = lessonRepository;
        this.lessonProgressRepository = lessonProgressRepository;
        this.reviewRepository = reviewRepository;
        this.userRepository = userRepository;
    }

    @GetMapping
    public List<Map<String, Object>> getAllCourses(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category
    ) {
        List<Course> courses;

        if (search != null && !search.trim().isEmpty()) {
            courses = courseRepository.findByTitleContainingIgnoreCase(
                    search.trim()
            );
        } else if (category != null && !category.trim().isEmpty()) {
            courses = courseRepository.findByCategory(category.trim());
        } else {
            courses = courseRepository.findAll();
        }

        List<Map<String, Object>> courseData = new ArrayList<>();

        for (Course course : courses) {
            Map<String, Object> data = new HashMap<>();

            data.put("id", course.getId());
            data.put("title", course.getTitle());
            data.put("description", course.getDescription());
            data.put("price", course.getPrice());
            data.put("category", course.getCategory());
            data.put("instructor", course.getInstructor());

            List<Review> reviews =
                    reviewRepository.findByCourseId(course.getId());

            double averageRating = 0;

            if (!reviews.isEmpty()) {
                double total = 0;

                for (Review review : reviews) {
                    total += review.getRating();
                }

                averageRating = total / reviews.size();
            }

            data.put("averageRating", averageRating);
            data.put("reviewCount", reviews.size());

            courseData.add(data);
        }

        return courseData;
    }

    @GetMapping("/{id}")
    public Course getCourseById(@PathVariable Long id) {
        return courseRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Course not found"));
    }

    @PostMapping
    public ResponseEntity<?> createCourse(
            @Valid @RequestBody Course course,
            Authentication authentication
    ) {
        String email = authentication.getName();

        User instructor = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        course.setInstructor(instructor);

        Course savedCourse = courseRepository.save(course);

        return ResponseEntity.status(HttpStatus.CREATED).body(savedCourse);
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateCourse(
            @PathVariable Long id,
            @Valid @RequestBody Course updatedCourse,
            Authentication authentication
    ) {
        Course course = courseRepository.findById(id)
                .orElse(null);

        if (course == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("Course not found");
        }

        String email = authentication.getName();

        if (!course.getInstructor().getEmail().equals(email)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("You can only edit your own courses");
        }

        course.setTitle(updatedCourse.getTitle());
        course.setDescription(updatedCourse.getDescription());
        course.setPrice(updatedCourse.getPrice());
        course.setCategory(updatedCourse.getCategory());

        Course savedCourse = courseRepository.save(course);

        return ResponseEntity.ok(savedCourse);
    }

    @Transactional
    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteCourse(
            @PathVariable Long id,
            Authentication authentication
    ) {
        String email = authentication.getName();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Course course = courseRepository.findById(id)
                .orElse(null);

        if (course == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("Course not found");
        }

        boolean isAdmin =
                "ADMIN".equalsIgnoreCase(user.getRole())
                        || "ROLE_ADMIN".equalsIgnoreCase(user.getRole());

        boolean isCourseOwner =
                course.getInstructor() != null
                        && course.getInstructor().getEmail().equals(email);

        if (!isAdmin && !isCourseOwner) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("You can only delete your own courses");
        }

        List<Lesson> lessons = lessonRepository.findByCourseId(id);

        for (Lesson lesson : lessons) {
            lessonProgressRepository.deleteByLessonId(lesson.getId());
        }

        lessonRepository.deleteByCourseId(id);

        reviewRepository.deleteByCourseId(id);

        enrollmentRepository.deleteByCourseId(id);

        courseRepository.delete(course);

        return ResponseEntity.ok("Course deleted successfully");
    }

    @GetMapping("/{id}/lessons")
    public List<Lesson> getLessons(
            @PathVariable Long id,
            Authentication authentication
    ) {
        String email = authentication.getName();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Course not found"));

        boolean isInstructor =
                course.getInstructor() != null
                        && course.getInstructor().getId().equals(user.getId());

        boolean isEnrolled =
                enrollmentRepository.existsByStudentIdAndCourseId(
                        user.getId(),
                        id
                );

        if (!isInstructor && !isEnrolled) {
            throw new RuntimeException("You must be enrolled to view lessons");
        }

        return lessonRepository.findByCourseIdOrderByOrderIndexAsc(id);
    }

    @PostMapping("/{id}/lessons")
    public Lesson createLesson(
            @PathVariable Long id,
            @RequestBody Lesson lesson,
            Authentication authentication
    ) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Course not found"));

        String email = authentication.getName();

        if (course.getInstructor() == null
                || !course.getInstructor().getEmail().equals(email)) {
            throw new RuntimeException("You can only add lessons to your own courses");
        }

        lesson.setCourse(course);

        return lessonRepository.save(lesson);
    }
}