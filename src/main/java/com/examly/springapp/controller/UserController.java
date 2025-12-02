package com.examly.springapp.controller;

import com.examly.springapp.model.User;
import com.examly.springapp.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/users")
@CrossOrigin(origins = "http://localhost:3000")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/names")
    public List<Map<String, Object>> getUserNames() {
        return userService.findAll().stream()
                .map(user -> {
                    Map<String, Object> userMap = new HashMap<>();
                    userMap.put("id", user.getId());
                    userMap.put("username", user.getUsername());
                    return userMap;
                })
                .collect(Collectors.toList());
    }

    private static final Logger logger = LoggerFactory.getLogger(UserController.class);

    @PutMapping("/{userId}/status")
    public ResponseEntity<?> updateUserStatus(@PathVariable Long userId, @RequestBody Map<String, String> request) {
        try {
            String status = request.get("status");
            if (status == null || status.trim().isEmpty()) {
                return ResponseEntity.badRequest().body("Status is required");
            }

            User user = userService.findById(userId).orElse(null);
            if (user == null) {
                logger.warn("User not found with ID: {}", userId);
                return ResponseEntity.notFound().build();
            }

            user.setStatus(User.Status.valueOf(status.toUpperCase()));
            
            String agentStatus = request.get("agentStatus");
            if (agentStatus != null && user.getRole() == User.Role.AGENT) {
                user.setAgentStatus(agentStatus);
            }
            
            userService.saveUser(user);
            logger.info("Status updated successfully for user ID: {}", userId);
            return ResponseEntity.ok("Status updated successfully");
            
        } catch (IllegalArgumentException e) {
            logger.error("Invalid status value for user ID {}: {}", userId, e.getMessage());
            return ResponseEntity.badRequest().body("Invalid status value: " + request.get("status"));
        } catch (Exception e) {
            logger.error("Failed to update status for user ID {}: {}", userId, e.getMessage(), e);
            return ResponseEntity.internalServerError().body("Internal server error occurred");
        }
    }
}