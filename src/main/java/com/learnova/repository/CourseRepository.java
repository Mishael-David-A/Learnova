package com.learnova.repository;

import com.learnova.model.Course;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CourseRepository extends JpaRepository<Course, Long> {


    List<Course> findByCategory(String category);

    List<Course> findByTitleContainingIgnoreCase(String title);

    List<Course> findByInstructorId(Long instructorId);
}