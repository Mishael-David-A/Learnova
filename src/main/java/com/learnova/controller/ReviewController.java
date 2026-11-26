package com.learnova.controller;

import com.learnova.model.Course;
import com.learnova.model.Review;
import com.learnova.model.User;
import com.learnova.repository.CourseRepository;
import com.learnova.repository.EnrollmentRepository;
import com.learnova.repository.ReviewRepository;
import com.learnova.repository.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/courses/{courseId}/reviews")
public class ReviewController {

    private final ReviewRepository reviewRepository;
    private final CourseRepository courseRepository;
    private final UserRepository userRepository;
    private final EnrollmentRepository enrollmentRepository;

    public ReviewController(
            ReviewRepository reviewRepository,
            CourseRepository courseRepository,
            UserRepository userRepository,
            EnrollmentRepository enrollmentRepository
    ) {
        this.reviewRepository = reviewRepository;
        this.courseRepository = courseRepository;
        this.userRepository = userRepository;
        this.enrollmentRepository = enrollmentRepository;
    }

    @GetMapping
    public ResponseEntity<?> getReviews(@PathVariable Long courseId) {

        List<Review> reviews =
                reviewRepository.findByCourseId(courseId);

        double averageRating = 0;

        if (!reviews.isEmpty()) {
            int total = 0;

            for (Review review : reviews) {
                total = total + review.getRating();
            }

            averageRating = (double) total / reviews.size();
        }

        Map<String, Object> response = new HashMap<>();

        response.put("reviews", reviews);
        response.put("averageRating", averageRating);
        response.put("totalReviews", reviews.size());

        return ResponseEntity.ok(response);
    }

    @PostMapping
    public ResponseEntity<?> addReview(
            @PathVariable Long courseId,
            @RequestBody Review reviewRequest,
            Authentication authentication
    ) {

        String email = authentication.getName();

        User student = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new RuntimeException("Course not found"));

        boolean enrolled = enrollmentRepository
                .existsByStudentIdAndCourseId(
                        student.getId(),
                        course.getId()
                );

        if (!enrolled) {
            return ResponseEntity
                    .badRequest()
                    .body("You must enroll in this course before reviewing it");
        }

        if (reviewRequest.getRating() < 1
                || reviewRequest.getRating() > 5) {
            return ResponseEntity
                    .badRequest()
                    .body("Rating must be between 1 and 5");
        }

        Review existingReview = reviewRepository
                .findByStudentIdAndCourseId(
                        student.getId(),
                        course.getId()
                )
                .orElse(null);

        Review review;

        if (existingReview != null) {
            review = existingReview;
        } else {
            review = new Review();
            review.setStudent(student);
            review.setCourse(course);
        }

        review.setRating(reviewRequest.getRating());
        review.setReviewText(reviewRequest.getReviewText());

        reviewRepository.save(review);

        return ResponseEntity.ok(review);
    }
}