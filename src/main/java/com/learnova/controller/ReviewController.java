package com.learnova.controller;

import com.learnova.model.Course;
import com.learnova.model.Review;
import com.learnova.model.User;
import com.learnova.repository.CourseRepository;
import com.learnova.repository.EnrollmentRepository;
import com.learnova.repository.ReviewRepository;
import com.learnova.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reviews")
@CrossOrigin(origins = "http://localhost:5173")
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

    @GetMapping("/course/{courseId}")
    public List<Review> getCourseReviews(
            @PathVariable Long courseId
    ) {
        return reviewRepository.findByCourseId(courseId);
    }

    @GetMapping("/my")
    public ResponseEntity<?> getMyReviews(
            Authentication authentication
    ) {
        String email = authentication.getName();

        User student = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        List<Review> myReviews =
                reviewRepository.findByStudentId(student.getId());

        List<Map<String, Object>> reviewData = new ArrayList<>();

        for (Review review : myReviews) {
            Map<String, Object> data = new LinkedHashMap<>();

            data.put("id", review.getId());
            data.put("rating", review.getRating());
            data.put("comment", review.getComment());
            data.put("courseId", review.getCourse().getId());
            data.put("courseTitle", review.getCourse().getTitle());

            reviewData.add(data);
        }

        return ResponseEntity.ok(reviewData);
    }

    @GetMapping("/instructor")
    public ResponseEntity<?> getInstructorReviews(
            Authentication authentication
    ) {
        String email = authentication.getName();

        User instructor = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        List<Course> instructorCourses =
                courseRepository.findByInstructorId(instructor.getId());

        List<Map<String, Object>> reviews = new ArrayList<>();

        for (Course course : instructorCourses) {
            List<Review> courseReviews =
                    reviewRepository.findByCourseId(course.getId());

            for (Review review : courseReviews) {
                Map<String, Object> reviewData = new HashMap<>();

                reviewData.put("id", review.getId());
                reviewData.put("rating", review.getRating());
                reviewData.put("comment", review.getComment());
                reviewData.put("courseId", course.getId());
                reviewData.put("courseTitle", course.getTitle());
                reviewData.put("studentName",
                        review.getStudent() != null
                                ? review.getStudent().getName()
                                : "Unknown Student");
                reviewData.put("studentEmail",
                        review.getStudent() != null
                                ? review.getStudent().getEmail()
                                : "Unknown");

                reviews.add(reviewData);
            }
        }

        return ResponseEntity.ok(reviews);
    }

    @PostMapping("/course/{courseId}")
    @Transactional
    public ResponseEntity<?> createReview(
            @PathVariable Long courseId,
            @RequestBody Review reviewRequest,
            Authentication authentication
    ) {
        String email = authentication.getName();

        User student = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Course course = courseRepository.findById(courseId)
                .orElse(null);

        if (course == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("Course not found");
        }

        if (reviewRequest.getRating() == null
                || reviewRequest.getRating() < 1
                || reviewRequest.getRating() > 5) {
            return ResponseEntity.badRequest()
                    .body("Rating must be between 1 and 5");
        }

        boolean isEnrolled =
                enrollmentRepository.existsByStudentIdAndCourseId(
                        student.getId(),
                        courseId
                );

        if (!isEnrolled) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("You must be enrolled to review this course");
        }

        boolean alreadyReviewed =
                reviewRepository.existsByStudentIdAndCourseId(
                        student.getId(),
                        courseId
                );

        if (alreadyReviewed) {
            return ResponseEntity.badRequest()
                    .body("You have already reviewed this course");
        }

        Review review = new Review();
        review.setRating(reviewRequest.getRating());
        review.setComment(reviewRequest.getComment());
        review.setStudent(student);
        review.setCourse(course);

        Review savedReview = reviewRepository.save(review);

        return ResponseEntity.status(HttpStatus.CREATED).body(savedReview);
    }

    @PutMapping("/{id}")
    @Transactional
    public ResponseEntity<?> updateReview(
            @PathVariable Long id,
            @RequestBody Review reviewRequest,
            Authentication authentication
    ) {
        String email = authentication.getName();

        Review review = reviewRepository.findById(id)
                .orElse(null);

        if (review == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("Review not found");
        }

        if (!review.getStudent().getEmail().equals(email)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("You can only edit your own review");
        }

        if (reviewRequest.getRating() == null
                || reviewRequest.getRating() < 1
                || reviewRequest.getRating() > 5) {
            return ResponseEntity.badRequest()
                    .body("Rating must be between 1 and 5");
        }

        review.setRating(reviewRequest.getRating());
        review.setComment(reviewRequest.getComment());

        Review savedReview = reviewRepository.save(review);

        return ResponseEntity.ok(savedReview);
    }

    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<?> deleteReview(
            @PathVariable Long id,
            Authentication authentication
    ) {
        String email = authentication.getName();

        Review review = reviewRepository.findById(id)
                .orElse(null);

        if (review == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("Review not found");
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        boolean isAdmin =
                "ADMIN".equalsIgnoreCase(user.getRole())
                        || "ROLE_ADMIN".equalsIgnoreCase(user.getRole());

        boolean isReviewOwner =
                review.getStudent().getEmail().equals(email);

        boolean isCourseInstructor =
                review.getCourse().getInstructor() != null
                        && review.getCourse().getInstructor()
                                .getEmail()
                                .equals(email);

        if (!isAdmin && !isReviewOwner && !isCourseInstructor) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("You do not have permission to delete this review");
        }

        reviewRepository.delete(review);

        return ResponseEntity.ok("Review deleted successfully");
    }
}