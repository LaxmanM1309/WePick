package com.wepick.driver.controller;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {
    @GetMapping("/api/drivers/health")
    public Map<String,String> health() {
        return Map.of("service", "driver-service", "status", "UP");
    }
}
