package com.wepick.driver.controller;

import com.wepick.driver.dto.*;
import com.wepick.driver.enums.DriverAvailability;
import com.wepick.driver.service.ReservationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/internal/drivers")
@PreAuthorize("hasRole('INTERNAL')")
public class InternalDriverController {
    private final ReservationService service;
    public InternalDriverController(ReservationService service) { this.service = service; }

    @PostMapping("/reserve")
    public ResponseEntity<ReservationResponse> reserve(@Valid @RequestBody ReserveRequest request) {
        return service.reserve(request.bookingId(), request.reservationKey(), request.excludedDriverId())
                .map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PatchMapping("/{id}/availability")
    public ResponseEntity<Void> changeAvailability(@PathVariable long id,
                                                    @Valid @RequestBody InternalAvailabilityRequest request) {
        if (request.availability() != DriverAvailability.BUSY)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only BUSY is accepted here; use release to free a reservation");
        service.accept(request.bookingId(), request.reservationKey(), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/reservations/{bookingId}/release")
    public ResponseEntity<Void> release(@PathVariable long bookingId, @Valid @RequestBody ReleaseRequest request) {
        if (bookingId <= 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid booking ID");
        service.release(bookingId, request.reservationKey());
        return ResponseEntity.noContent().build();
    }
}
