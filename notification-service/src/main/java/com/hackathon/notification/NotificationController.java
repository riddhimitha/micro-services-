package com.hackathon.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private static final Logger log = LoggerFactory.getLogger(NotificationController.class);
    private final List<String> sentNotifications = new ArrayList<>();

    @PostMapping("/send")
    public Map<String, Object> sendNotification(@RequestBody Map<String, String> payload) {
        String message = payload.getOrDefault("message", "Order processed");
        String orderId = payload.getOrDefault("orderId", "unknown");

        log.info("Sending notification for order: {}", orderId);

        // Simulate some CPU work
        long result = 0;
        for (int i = 0; i < 500_000; i++)
            result += i;

        sentNotifications.add("Notified: Order " + orderId + " - " + message);

        Map<String, Object> response = new HashMap<>();
        response.put("status", "NOTIFICATION_SENT");
        response.put("orderId", orderId);
        response.put("message", message);
        response.put("timestamp", System.currentTimeMillis());
        return response;
    }

    @GetMapping("/history")
    public Map<String, Object> getHistory() {
        Map<String, Object> response = new HashMap<>();
        response.put("total", sentNotifications.size());
        response.put("notifications", sentNotifications);
        return response;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "service", "notification-service");
    }
}