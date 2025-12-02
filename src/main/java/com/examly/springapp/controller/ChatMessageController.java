package com.examly.springapp.controller;

import com.examly.springapp.model.ChatMessage;
import com.examly.springapp.service.ChatService;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.List;

@RestController
@RequestMapping("/api/chat-messages")
@CrossOrigin(origins = "http://localhost:3000")
public class ChatMessageController {

    private static final Logger logger = LoggerFactory.getLogger(ChatMessageController.class);
    private final ChatService chatService;
    private final SimpMessagingTemplate messagingTemplate;

    public ChatMessageController(ChatService chatService, SimpMessagingTemplate messagingTemplate) {
        this.chatService = chatService;
        this.messagingTemplate = messagingTemplate;
    }

    @GetMapping("/{sessionId}")
    public List<ChatMessage> getMessages(@PathVariable Long sessionId) {
        return chatService.getMessages(sessionId);
    }

    @PostMapping
    public ChatMessage sendMessage(@RequestBody ChatMessage message) {
        ChatMessage savedMessage = chatService.saveMessage(message);
        // Broadcast via WebSocket
        logger.info("Broadcasting message to /topic/chat/{}", message.getSessionId());
        messagingTemplate.convertAndSend("/topic/chat/" + message.getSessionId(), savedMessage);
        return savedMessage;
    }
}
