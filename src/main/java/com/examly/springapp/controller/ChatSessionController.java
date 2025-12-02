package com.examly.springapp.controller;

import com.examly.springapp.model.ChatSession;
import com.examly.springapp.model.User;
import com.examly.springapp.repository.ChatSessionRepository;
import com.examly.springapp.security.JwtUtil;
import com.examly.springapp.service.ChatService;
import com.examly.springapp.service.SessionManagementService;
import com.examly.springapp.service.UserService;
import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@RestController
@RequestMapping("/api/chat-sessions")
@CrossOrigin(origins = "http://localhost:3000")
public class ChatSessionController {

    private static final Logger logger = LoggerFactory.getLogger(ChatSessionController.class);
    private final ChatSessionRepository chatSessionRepository;
    private final ChatService chatService;
    private final SessionManagementService sessionManagementService;
    private final UserService userService;
    private final JwtUtil jwtUtil;

    public ChatSessionController(ChatSessionRepository chatSessionRepository, ChatService chatService, 
                               SessionManagementService sessionManagementService, UserService userService, JwtUtil jwtUtil) {
        this.chatSessionRepository = chatSessionRepository;
        this.chatService = chatService;
        this.sessionManagementService = sessionManagementService;
        this.userService = userService;
        this.jwtUtil = jwtUtil;
    }

    @GetMapping
    public List<ChatSession> getAllSessions() {
        return chatSessionRepository.findAllByOrderByCreatedAtDesc();
    }

    @GetMapping("/user/{userId}")
    public List<ChatSession> getSessionsByUser(@PathVariable Long userId) {
        return chatSessionRepository.findByCustomerIdOrderByCreatedAtDesc(userId);
    }

    @GetMapping("/agent/{agentId}")
    public List<ChatSession> getSessionsByAgent(@PathVariable Long agentId) {
        return chatSessionRepository.findByAgentIdOrderByCreatedAtDesc(agentId);
    }

    @PostMapping
    public ChatSession createSession(@RequestBody(required = false) Map<String, Object> request) {
        if (request != null && request.containsKey("customerId")) {
            Long customerId = Long.valueOf(request.get("customerId").toString());
            return chatService.createSession(customerId);
        }
        return chatService.createSession();
    }

    @PostMapping("/close/{sessionId}")
    public ChatSession closeSession(@PathVariable Long sessionId) {
        return chatService.closeSession(sessionId);
    }

    @PutMapping("/{sessionId}/accept")
    public ResponseEntity<?> acceptSession(@PathVariable Long sessionId, HttpServletRequest request) {
        try {
            String authHeader = request.getHeader("Authorization");
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                logger.warn("Invalid authorization header for session accept: {}", sessionId);
                return ResponseEntity.badRequest().body("Invalid authorization header");
            }
            
            String token = authHeader.substring(7);
            String username = jwtUtil.extractUsername(token);
            User agent = userService.findByUsername(username).orElse(null);
            
            if (agent == null) {
                logger.warn("User not found for session accept: {}", username);
                return ResponseEntity.badRequest().body("User not found");
            }
            
            if (agent.getRole() != User.Role.AGENT) {
                logger.warn("Non-agent user attempted to accept session {}: {}", sessionId, username);
                return ResponseEntity.badRequest().body("Only agents can accept sessions");
            }
            
            ChatSession session = sessionManagementService.acceptSession(sessionId, agent.getId());
            logger.info("Session {} accepted by agent {}", sessionId, agent.getUsername());
            return ResponseEntity.ok(session);
            
        } catch (Exception e) {
            logger.error("Failed to accept session {}: {}", sessionId, e.getMessage(), e);
            return ResponseEntity.internalServerError().body("Internal server error occurred");
        }
    }

    @DeleteMapping("/{sessionId}")
    public ResponseEntity<?> deleteSession(@PathVariable Long sessionId) {
        try {
            if (!chatSessionRepository.existsById(sessionId)) {
                logger.warn("Attempted to delete non-existent session with ID: {}", sessionId);
                return ResponseEntity.notFound().build();
            }
            
            chatSessionRepository.deleteById(sessionId);
            logger.info("Session deleted successfully with ID: {}", sessionId);
            return ResponseEntity.ok("Session deleted successfully");
            
        } catch (Exception e) {
            logger.error("Failed to delete session with ID {}: {}", sessionId, e.getMessage(), e);
            return ResponseEntity.internalServerError().body("Internal server error occurred while deleting session");
        }
    }
}
