package com.learnova.controller;

import com.learnova.model.User;
import com.learnova.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(
        origins = "http://localhost:5173",
        allowCredentials = "true"
)
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final SecurityContextRepository securityContextRepository;

    public AuthController(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            SecurityContextRepository securityContextRepository
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.securityContextRepository = securityContextRepository;
    }

    @PostMapping("/signup")
    public ResponseEntity<?> signup(@RequestBody User user) {
        if (userRepository.existsByEmail(user.getEmail())) {
            return ResponseEntity.badRequest().body("Email is already registered");
        }

        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setRole("STUDENT");

        User savedUser = userRepository.save(user);

        Map<String, Object> response = new HashMap<>();
        response.put("id", savedUser.getId());
        response.put("name", savedUser.getName());
        response.put("email", savedUser.getEmail());
        response.put("role", savedUser.getRole());

        return ResponseEntity.ok(response);
    }

    @PostMapping("/create-admin")
    public ResponseEntity<?> createAdmin(@RequestBody User adminRequest) {
        boolean adminExists = userRepository.findAll()
                .stream()
                .anyMatch(user ->
                        "ADMIN".equalsIgnoreCase(user.getRole())
                                || "ROLE_ADMIN".equalsIgnoreCase(user.getRole())
                );

        if (adminExists) {
            return ResponseEntity.badRequest()
                    .body("An admin account already exists");
        }

        if (adminRequest.getName() == null
                || adminRequest.getName().trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Name is required");
        }

        if (adminRequest.getEmail() == null
                || adminRequest.getEmail().trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Email is required");
        }

        if (adminRequest.getPassword() == null
                || adminRequest.getPassword().length() < 6) {
            return ResponseEntity.badRequest()
                    .body("Password must be at least 6 characters");
        }

        if (userRepository.existsByEmail(adminRequest.getEmail())) {
            return ResponseEntity.badRequest()
                    .body("Email is already registered");
        }

        User admin = new User();
        admin.setName(adminRequest.getName().trim());
        admin.setEmail(adminRequest.getEmail().trim());
        admin.setPassword(
                passwordEncoder.encode(adminRequest.getPassword())
        );
        admin.setRole("ADMIN");

        User savedAdmin = userRepository.save(admin);

        Map<String, Object> response = new HashMap<>();
        response.put("id", savedAdmin.getId());
        response.put("name", savedAdmin.getName());
        response.put("email", savedAdmin.getEmail());
        response.put("role", savedAdmin.getRole());

        return ResponseEntity.ok(response);
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(
            @RequestBody User loginRequest,
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        User user = userRepository.findByEmail(loginRequest.getEmail())
                .orElse(null);

        if (user == null || !passwordEncoder.matches(
                loginRequest.getPassword(),
                user.getPassword()
        )) {
            return ResponseEntity.badRequest().body("Invalid email or password");
        }

        Authentication authentication = new UsernamePasswordAuthenticationToken(
                user.getEmail(),
                null,
                List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole()))
        );

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);

        securityContextRepository.saveContext(context, request, response);

        Map<String, Object> responseBody = new HashMap<>();
        responseBody.put("id", user.getId());
        responseBody.put("name", user.getName());
        responseBody.put("email", user.getEmail());
        responseBody.put("role", user.getRole());

        return ResponseEntity.ok(responseBody);
    }
}