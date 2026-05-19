package com.hackathon.inventory;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.*;
import java.util.*;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private static final Logger log = LoggerFactory.getLogger(InventoryController.class);
    private final RestTemplate restTemplate = new RestTemplate();

    private final String notificationServiceUrl = System.getenv().getOrDefault("NOTIFICATION_SERVICE_URL",
            "http://notification-service:8083");

    private final Map<String, Integer> stock = new HashMap<>(Map.of(
            "ITEM-001", 100,
            "ITEM-002", 50,
            "ITEM-003", 200));

    @PostMapping("/check")
    public Map<String, Object> checkAndReserve(@RequestBody Map<String, Object> payload) {
        String itemId = (String) payload.getOrDefault("itemId", "ITEM-001");
        int quantity = (int) payload.getOrDefault("quantity", 1);
        String orderId = (String) payload.getOrDefault("orderId", "unknown");

        log.info("Checking inventory for item: {}, quantity: {}", itemId, quantity);

        try {
            Thread.sleep(50);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        int currentStock = stock.getOrDefault(itemId, 0);
        boolean available = currentStock >= quantity;

        if (available) {
            stock.put(itemId, currentStock - quantity);
            try {
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                Map<String, String> notifPayload = Map.of(
                        "orderId", orderId,
                        "message", "Stock reserved for " + itemId);
                HttpEntity<Map<String, String>> request = new HttpEntity<>(notifPayload, headers);
                restTemplate.postForObject(
                        notificationServiceUrl + "/api/notifications/send",
                        request, Map.class);
                log.info("Notification sent for order: {}", orderId);
            } catch (Exception e) {
                log.warn("Could not reach notification-service: {}", e.getMessage());
            }
        }

        Map<String, Object> response = new HashMap<>();
        response.put("itemId", itemId);
        response.put("available", available);
        response.put("stockRemaining", stock.get(itemId));
        response.put("orderId", orderId);
        return response;
    }

    @GetMapping("/stock")
    public Map<String, Object> getStock() {
        return Map.of("stock", stock, "service", "inventory-service");
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "service", "inventory-service");
    }
}