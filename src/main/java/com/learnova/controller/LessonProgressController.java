package com.learnova.controller;

import com.learnova.model.Course;
import com.learnova.model.Lesson;
import com.learnova.model.LessonProgress;
import com.learnova.model.User;
import com.learnova.repository.CourseRepository;
import com.learnova.repository.EnrollmentRepository;
import com.learnova.repository.LessonProgressRepository;
import com.learnova.repository.LessonRepository;
import com.learnova.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@CrossOrigin(origins = "http://localhost:5173")
public class LessonProgressController {

    private final LessonProgressRepository lessonProgressRepository;
    private final LessonRepository lessonRepository;
    private final CourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final UserRepository userRepository;

    public LessonProgressController(
            LessonProgressRepository lessonProgressRepository,
            LessonRepository lessonRepository,
            CourseRepository courseRepository,
            EnrollmentRepository enrollmentRepository,
            UserRepository userRepository
    ) {
        this.lessonProgressRepository = lessonProgressRepository;
        this.lessonRepository = lessonRepository;
        this.courseRepository = courseRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.userRepository = userRepository;
    }

    @PostMapping("/api/lessons/{lessonId}/progress")
    public Map<String, Object> updateProgress(
            @PathVariable Long lessonId,
            @RequestBody Map<String, Boolean> request,
            Authentication authentication
    ) {
        String email = authentication.getName();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Lesson lesson = lessonRepository.findById(lessonId)
                .orElseThrow(() -> new RuntimeException("Lesson not found"));

        Course course = lesson.getCourse();

        boolean isEnrolled =
                enrollmentRepository.existsByStudentIdAndCourseId(
                        user.getId(),
                        course.getId()
                );

        if (!isEnrolled) {
            throw new RuntimeException(
                    "Enroll in this course to track progress"
            );
        }

        boolean completed = request.get("completed");

        LessonProgress progress = lessonProgressRepository
                .findByStudentIdAndLessonId(user.getId(), lessonId)
                .orElse(null);

        if (progress == null) {
            progress = new LessonProgress();
            progress.setStudent(user);
            progress.setCourse(course);
            progress.setLesson(lesson);
        }

        progress.setCompleted(completed);

        lessonProgressRepository.save(progress);

        return getProgressResponse(user.getId(), course.getId());
    }

    @GetMapping("/api/courses/{courseId}/progress")
    public Map<String, Object> getProgress(
            @PathVariable Long courseId,
            Authentication authentication
    ) {
        String email = authentication.getName();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new RuntimeException("Course not found"));

        boolean isEnrolled =
                enrollmentRepository.existsByStudentIdAndCourseId(
                        user.getId(),
                        courseId
                );

        if (!isEnrolled) {
            throw new RuntimeException(
                    "Enroll in this course to track progress"
            );
        }

        return getProgressResponse(user.getId(), courseId);
    }

    private Map<String, Object> getProgressResponse(
            Long studentId,
            Long courseId
    ) {
        List<LessonProgress> completedProgress =
                lessonProgressRepository
                        .findByStudentIdAndCourseIdAndCompletedTrue(
                                studentId,
                                courseId
                        );

        List<Long> completedLessonIds = completedProgress
                .stream()
                .map(progress -> progress.getLesson().getId())
                .collect(Collectors.toList());

        List<Lesson> allLessons =
                lessonRepository.findByCourseIdOrderByOrderIndexAsc(courseId);

        Map<String, Object> response = new HashMap<>();
        response.put("completedLessons", completedLessonIds.size());
        response.put("totalLessons", allLessons.size());
        response.put("completedLessonIds", completedLessonIds);

        if (allLessons.isEmpty()) {
            response.put("progressPercentage", 0);
        } else {
            int percentage =
                    (completedLessonIds.size() * 100) / allLessons.size();

            response.put("progressPercentage", percentage);
        }

        return response;
    }
}