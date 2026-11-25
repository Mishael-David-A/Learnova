package com.learnova.controller;

import com.learnova.model.Course;
import com.learnova.model.Lesson;
import com.learnova.model.User;
import com.learnova.repository.CourseRepository;
import com.learnova.repository.EnrollmentRepository;
import com.learnova.repository.LessonProgressRepository;
import com.learnova.repository.LessonRepository;
import com.learnova.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/courses")
@CrossOrigin(origins = "http://localhost:5173")
public class CourseController {

    private final CourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final LessonRepository lessonRepository;
    private final LessonProgressRepository lessonProgressRepository;
    private final UserRepository userRepository;

    public CourseController(
            CourseRepository courseRepository,
            EnrollmentRepository enrollmentRepository,
            LessonRepository lessonRepository,
            LessonProgressRepository lessonProgressRepository,
            UserRepository userRepository
    ) {
        this.courseRepository = courseRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.lessonRepository = lessonRepository;
        this.lessonProgressRepository = lessonProgressRepository;
        this.userRepository = userRepository;
    }

    @GetMapping
    public List<Course> getAllCourses(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category
    ) {
        if (search != null && !search.trim().isEmpty()) {
            return courseRepository.findByTitleContainingIgnoreCase(search.trim());
        }

        if (category != null && !category.trim().isEmpty()) {
            return courseRepository.findByCategory(category.trim());
        }

        return courseRepository.findAll();
    }

    @GetMapping("/{id}")
    public Course getCourseById(@PathVariable Long id) {
        return courseRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Course not found"));
    }

    @PostMapping
    public Course createCourse(
            @RequestBody Course course,
            Authentication authentication
    ) {
        String email = authentication.getName();

        User instructor = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        course.setInstructor(instructor);

        return courseRepository.save(course);
    }

    @PutMapping("/{id}")
    public Course updateCourse(
            @PathVariable Long id,
            @RequestBody Course updatedCourse,
            Authentication authentication
    ) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Course not found"));

        String email = authentication.getName();

        if (!course.getInstructor().getEmail().equals(email)) {
            throw new RuntimeException("You can only edit your own courses");
        }

        course.setTitle(updatedCourse.getTitle());
        course.setDescription(updatedCourse.getDescription());
        course.setPrice(updatedCourse.getPrice());
        course.setCategory(updatedCourse.getCategory());

        return courseRepository.save(course);
    }

    @Transactional
    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteCourse(
            @PathVariable Long id,
            Authentication authentication
    ) {
        String email = authentication.getName();

        Course course = courseRepository.findById(id)
                .orElse(null);

        if (course == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("Course not found");
        }

        if (!course.getInstructor().getEmail().equals(email)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("You can only delete your own courses");
        }

        List<Lesson> lessons = lessonRepository.findByCourseId(id);

        for (Lesson lesson : lessons) {
            lessonProgressRepository.deleteByLessonId(lesson.getId());
        }

        lessonRepository.deleteByCourseId(id);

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
                course.getInstructor().getId().equals(user.getId());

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

        if (!course.getInstructor().getEmail().equals(email)) {
            throw new RuntimeException("You can only add lessons to your own courses");
        }

        lesson.setCourse(course);

        return lessonRepository.save(lesson);
    }
}