package com.learnova.controller;

import com.learnova.model.Course;
import com.learnova.model.Lesson;
import com.learnova.model.User;
import com.learnova.repository.CourseRepository;
import com.learnova.repository.LessonRepository;
import com.learnova.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@CrossOrigin(origins = "http://localhost:5173")
public class LessonController {

    private final LessonRepository lessonRepository;
    private final CourseRepository courseRepository;
    private final UserRepository userRepository;

    public LessonController(
            LessonRepository lessonRepository,
            CourseRepository courseRepository,
            UserRepository userRepository
    ) {
        this.lessonRepository = lessonRepository;
        this.courseRepository = courseRepository;
        this.userRepository = userRepository;
    }

    @GetMapping("/api/courses/{courseId}/lessons")
    public List<Lesson> getLessons(@PathVariable Long courseId) {
        return lessonRepository.findByCourseIdOrderByOrderIndexAsc(courseId);
    }

    @PostMapping("/api/courses/{courseId}/lessons")
    public Lesson createLesson(
            @PathVariable Long courseId,
            @RequestBody Lesson lesson,
            Authentication authentication
    ) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new RuntimeException("Course not found"));

        String email = authentication.getName();

        if (!course.getInstructor().getEmail().equals(email)) {
            throw new RuntimeException("You can only add lessons to your own courses");
        }

        if (lesson.getOrderIndex() == null) {
            List<Lesson> existingLessons =
                    lessonRepository.findByCourseIdOrderByOrderIndexAsc(courseId);

            lesson.setOrderIndex(existingLessons.size() + 1);
        }

        lesson.setCourse(course);

        return lessonRepository.save(lesson);
    }

    @PutMapping("/api/lessons/{id}")
    public Lesson updateLesson(
            @PathVariable Long id,
            @RequestBody Lesson updatedLesson,
            Authentication authentication
    ) {
        Lesson lesson = lessonRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Lesson not found"));

        String email = authentication.getName();

        if (!lesson.getCourse().getInstructor().getEmail().equals(email)) {
            throw new RuntimeException("You can only edit lessons in your own courses");
        }

        lesson.setTitle(updatedLesson.getTitle());
        lesson.setContent(updatedLesson.getContent());

        if (updatedLesson.getOrderIndex() != null) {
            lesson.setOrderIndex(updatedLesson.getOrderIndex());
        }

        return lessonRepository.save(lesson);
    }

    @DeleteMapping("/api/lessons/{id}")
    public String deleteLesson(
            @PathVariable Long id,
            Authentication authentication
    ) {
        Lesson lesson = lessonRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Lesson not found"));

        String email = authentication.getName();

        if (!lesson.getCourse().getInstructor().getEmail().equals(email)) {
            throw new RuntimeException("You can only delete lessons in your own courses");
        }

        lessonRepository.delete(lesson);

        return "Lesson deleted successfully";
    }
}