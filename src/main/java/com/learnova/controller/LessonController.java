package com.learnova.controller;

import com.learnova.model.Lesson;
import com.learnova.repository.LessonProgressRepository;
import com.learnova.repository.LessonRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/lessons")
@CrossOrigin(origins = "http://localhost:5173")
public class LessonController {

    private final LessonRepository lessonRepository;
    private final LessonProgressRepository lessonProgressRepository;

    public LessonController(
            LessonRepository lessonRepository,
            LessonProgressRepository lessonProgressRepository
    ) {
        this.lessonRepository = lessonRepository;
        this.lessonProgressRepository = lessonProgressRepository;
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateLesson(
            @PathVariable Long id,
            @RequestBody Lesson updatedLesson,
            Authentication authentication
    ) {
        Lesson lesson = lessonRepository.findById(id)
                .orElse(null);

        if (lesson == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("Lesson not found");
        }

        String email = authentication.getName();

        if (!lesson.getCourse().getInstructor().getEmail().equals(email)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("You can only update lessons in your own courses");
        }

        lesson.setTitle(updatedLesson.getTitle());
        lesson.setContent(updatedLesson.getContent());

        Lesson savedLesson = lessonRepository.save(lesson);

        return ResponseEntity.ok(savedLesson);
    }

    @Transactional
    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteLesson(
            @PathVariable Long id,
            Authentication authentication
    ) {
        Lesson lesson = lessonRepository.findById(id)
                .orElse(null);

        if (lesson == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("Lesson not found");
        }

        String email = authentication.getName();

        if (!lesson.getCourse().getInstructor().getEmail().equals(email)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("You can only delete lessons from your own courses");
        }

        lessonProgressRepository.deleteByLessonId(id);

        lessonRepository.deleteById(id);

        return ResponseEntity.ok("Lesson deleted successfully");
    }
}