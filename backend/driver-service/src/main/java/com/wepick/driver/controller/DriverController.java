package com.wepick.driver.controller;

import com.wepick.driver.dto.*;
import com.wepick.driver.security.AuthenticatedUser;
import com.wepick.driver.service.DriverService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.net.URI;

@RestController
@RequestMapping("/api/drivers")
@PreAuthorize("hasRole('DRIVER')")
public class DriverController {
    private final DriverService service;
    public DriverController(DriverService service) { this.service = service; }

    @PostMapping("/profile")
    public ResponseEntity<DriverResponse> create(@AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody DriverProfileRequest request) {
        return ResponseEntity.created(URI.create("/api/drivers/me"))
                .body(service.createProfile(user.userId(), request.licenseNumber()));
    }
    @GetMapping("/me")
    public DriverResponse me(@AuthenticationPrincipal AuthenticatedUser user) {
        return service.getProfile(user.userId());
    }
    @PatchMapping("/availability")
    public DriverResponse changeAvailability(@AuthenticationPrincipal AuthenticatedUser user,
                                            @Valid @RequestBody AvailabilityRequest request) {
        return service.changeAvailability(user.userId(), request.availability());
    }
}
