package com.hackathon.order;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.*;
import java.util.*;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private static final Logger log = LoggerFactory.getLogger(OrderController.class);
    private final RestTemplate restTemplate = new RestTemplate();

    private final String inventoryServiceUrl = System.getenv().getOrDefault("INVENTORY_SERVICE_URL",
            "http://inventory-service:8082");

    private final List<Map<String, Object>> orders = new ArrayList<>();

    @PostMapping("/create")
    public Map<String, Object> createOrder(@RequestBody Map<String, Object> payload) {
        String orderId = "ORD-" + System.currentTimeMillis();
        String itemId = (String) payload.getOrDefault("itemId", "ITEM-001");
        int quantity = (int) payload.getOrDefault("quantity", 1);

        log.info("Creating order {} for item {} x{}", orderId, itemId, quantity);

        Map<String, Object> inventoryRequest = new HashMap<>();
        inventoryRequest.put("itemId", itemId);
        inventoryRequest.put("quantity", quantity);
        inventoryRequest.put("orderId", orderId);

        Map<String, Object> result = new HashMap<>();
        result.put("orderId", orderId);
        result.put("itemId", itemId);
        result.put("quantity", quantity);

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(inventoryRequest, headers);

            Map inventoryResponse = restTemplate.postForObject(
                    inventoryServiceUrl + "/api/inventory/check",
                    request, Map.class);

            boolean available = (boolean) inventoryResponse.getOrDefault("available", false);
            result.put("status", available ? "CONFIRMED" : "REJECTED_NO_STOCK");
            result.put("inventoryResponse", inventoryResponse);
            log.info("Order {} status: {}", orderId, result.get("status"));

        } catch (Exception e) {
            log.error("Failed to call inventory-service: {}", e.getMessage());
            result.put("status", "ERROR");
            result.put("error", e.getMessage());
        }

        orders.add(result);
        return result;
    }

    @PostMapping("/stress")
    public Map<String, Object> stressTest(@RequestBody(required = false) Map<String, Object> payload) {
        int iterations = payload != null ? (int) payload.getOrDefault("iterations", 5) : 5;
        log.warn("STRESS TEST TRIGGERED — {} iterations", iterations);

        long start = System.currentTimeMillis();
        for (int i = 0; i < iterations; i++) {
            long result = 0;
            for (long j = 0; j < 10_000_000L; j++)
                result += j;
            Map<String, Object> fakePayload = Map.of("itemId", "ITEM-001", "quantity", 1);
            createOrder(fakePayload);
        }

        return Map.of(
                "message", "Stress test complete",
                "iterationsRun", iterations,
                "durationMs", System.currentTimeMillis() - start);
    }

    @GetMapping("/list")
    public Map<String, Object> listOrders() {
        return Map.of("total", orders.size(), "orders", orders);
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "service", "order-service");
    }
}