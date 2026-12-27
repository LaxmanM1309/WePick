package com.wepick.user.controller;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class SecurityTestController {

    @GetMapping("/customer/test")
    public Map<String, String> customerEndpoint(
            Authentication authentication) {

        return Map.of(
                "message", "Customer access granted",
                "email", authentication.getName()
        );
    }

    @GetMapping("/driver/test")
    public Map<String, String> driverEndpoint(
            Authentication authentication) {

        return Map.of(
                "message", "Driver access granted",
                "email", authentication.getName()
        );
    }
}