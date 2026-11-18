package com.learnova.config;

import com.learnova.model.Course;
import com.learnova.model.User;
import com.learnova.repository.CourseRepository;
import com.learnova.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataLoader implements CommandLineRunner {

    private final CourseRepository courseRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DataLoader(
            CourseRepository courseRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.courseRepository = courseRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) throws Exception {
        User instructor;

        if (userRepository.count() == 0) {
            instructor = new User();
            instructor.setName("Learnova Instructor");
            instructor.setEmail("instructor@learnova.com");
            instructor.setPassword(passwordEncoder.encode("instructor123"));
            instructor.setRole("INSTRUCTOR");

            instructor = userRepository.save(instructor);
        } else {
            instructor = userRepository.findByEmail("instructor@learnova.com")
                    .orElseGet(() -> {
                        User newUser = new User();
                        newUser.setName("Learnova Instructor");
                        newUser.setEmail("instructor@learnova.com");
                        newUser.setPassword(passwordEncoder.encode("instructor123"));
                        newUser.setRole("INSTRUCTOR");

                        return userRepository.save(newUser);
                    });
        }

        if (courseRepository.count() == 0) {
            Course javaCourse = new Course();
            javaCourse.setTitle("Java Programming for Beginners");
            javaCourse.setDescription("Learn Java fundamentals, object-oriented programming, and build simple applications.");
            javaCourse.setPrice(0.0);
            javaCourse.setCategory("Programming");
            javaCourse.setInstructor(instructor);

            courseRepository.save(javaCourse);
        }
    }
}