package com.ecotrack.controller.v1;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;

import java.util.Map;

@Controller
@RequiredArgsConstructor
@Slf4j
@Tag(name = "WebSocket", description = "Real-time messaging endpoints")
public class WebSocketController {

    private final SimpMessagingTemplate messagingTemplate;

    @MessageMapping("/notifications")
    @SendTo("/topic/notifications")
    @PreAuthorize("isAuthenticated()")
    public Map<String, Object> broadcastNotification(@Payload Map<String, Object> payload) {
        log.info("Broadcasting notification: {}", payload);
        return payload;
    }

    @MessageMapping("/notifications/user")
    @PreAuthorize("isAuthenticated()")
    public void sendToUser(@Payload Map<String, Object> payload) {
        String username = (String) payload.get("username");
        if (username != null) {
            messagingTemplate.convertAndSendToUser(username, "/queue/notifications", payload);
            log.info("Sent notification to user {}: {}", username, payload);
        }
    }

    @MessageMapping("/dashboard-update")
    @SendTo("/topic/dashboard")
    @PreAuthorize("isAuthenticated()")
    public Map<String, Object> broadcastDashboardUpdate(@Payload Map<String, Object> payload) {
        log.info("Broadcasting dashboard update: {}", payload);
        return payload;
    }

    @MessageMapping("/dashboard-update/user")
    @PreAuthorize("isAuthenticated()")
    public void sendDashboardUpdateToUser(@Payload Map<String, Object> payload) {
        String username = (String) payload.get("username");
        if (username != null) {
            messagingTemplate.convertAndSendToUser(username, "/queue/dashboard", payload);
            log.info("Sent dashboard update to user {}: {}", username, payload);
        }
    }
}
