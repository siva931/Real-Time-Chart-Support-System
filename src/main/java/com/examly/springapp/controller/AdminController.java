package com.examly.springapp.controller;

import com.examly.springapp.model.User;
import com.examly.springapp.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@CrossOrigin(origins = "http://localhost:3000")
public class AdminController {

    private static final Logger logger = LoggerFactory.getLogger(AdminController.class);
    private final UserService userService;
    private final PasswordEncoder passwordEncoder;

    public AdminController(UserService userService, PasswordEncoder passwordEncoder) {
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/users")
    public List<User> getAllUsers() {
        return userService.findAll();
    }



    @DeleteMapping("/users/{userId}")
    public ResponseEntity<?> deleteUser(@PathVariable Long userId) {
        try {
            if (!userService.findById(userId).isPresent()) {
                logger.warn("Attempted to delete non-existent user with ID: {}", userId);
                return ResponseEntity.notFound().build();
            }
            
            userService.deleteById(userId);
            logger.info("User deleted successfully with ID: {}", userId);
            return ResponseEntity.ok("User deleted successfully");
        } catch (Exception e) {
            logger.error("Failed to delete user with ID {}: {}", userId, e.getMessage(), e);
            return ResponseEntity.internalServerError().body("Internal server error occurred");
        }
    }

    @PostMapping("/create-agent")
    public ResponseEntity<?> createAgent(@RequestBody Map<String, String> request) {
        try {
            String username = request.get("username");
            String email = request.get("email");
            String password = request.get("password");
            
            if (username == null || email == null || password == null) {
                return ResponseEntity.badRequest().body("Username, email, and password are required");
            }
            
            if (userService.findByUsername(username).isPresent()) {
                return ResponseEntity.badRequest().body("Username already exists");
            }
            
            if (userService.findByEmail(email).isPresent()) {
                return ResponseEntity.badRequest().body("Email already exists");
            }
            
            User agent = User.builder()
                    .username(username)
                    .email(email)
                    .password(passwordEncoder.encode(password))
                    .role(User.Role.AGENT)
                    .status(User.Status.OFFLINE)
                    .build();
            userService.saveUser(agent);
            logger.info("Agent created successfully with username: {}", username);
            return ResponseEntity.ok("Agent created successfully");
        } catch (Exception e) {
            logger.error("Failed to create agent: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().body("Internal server error occurred");
        }
    }
}