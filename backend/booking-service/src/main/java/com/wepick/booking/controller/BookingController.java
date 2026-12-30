package com.wepick.booking.controller;

import com.wepick.booking.dto.*;
import com.wepick.booking.security.AuthenticatedUser;
import com.wepick.booking.service.*;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.net.URI;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {
    private static final Logger log = LoggerFactory.getLogger(BookingController.class);
    private final BookingService bookings;
    private final BookingWorkflow workflow;
    private final FareService fares;
    private final boolean assignmentEnabled;

    public BookingController(BookingService bookings, BookingWorkflow workflow, FareService fares,
            @Value("${wepick.driver.assignment-enabled}") boolean assignmentEnabled) {
        this.bookings = bookings;
        this.workflow = workflow;
        this.fares = fares;
        this.assignmentEnabled = assignmentEnabled;
    }

    @PostMapping("/estimate")
    @PreAuthorize("hasRole('CUSTOMER')")
    public FareResponse estimate(@Valid @RequestBody EstimateRequest request) {
        return fares.estimate(request.vehicleType(), request.distanceKm());
    }

    @PostMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<BookingResponse> create(@AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody CreateBookingRequest request) {
        BookingResponse result = bookings.create(user.userId(), request);
        if (assignmentEnabled) {
            try {
                workflow.prepareAssignment(result.id(), user.userId());
                result = workflow.assign(result.id(), user.userId());
            } catch (ResponseStatusException ex) {
                // The booking was committed before the network call. A failed automatic assignment
                // must not turn an already-created booking into a failed creation response.
                if (ex.getStatusCode().value() != 503 && ex.getStatusCode().value() != 409) throw ex;
                log.warn("Assignment deferred for booking {}: {}", result.id(), ex.getReason());
                result = bookings.get(result.id(), user);
            }
        }
        return ResponseEntity.created(URI.create("/api/bookings/" + result.id())).body(result);
    }

    @PostMapping("/{id}/assign")
    @PreAuthorize("hasRole('CUSTOMER')")
    public BookingResponse assign(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable long id) {
        if (!assignmentEnabled)
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Automatic driver matching is disabled");
        workflow.prepareAssignment(id, user.userId());
        return workflow.assign(id, user.userId());
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('CUSTOMER')")
    public BookingPage history(@AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return bookings.history(user.userId(), true, page, size);
    }
    @GetMapping("/assigned")
    @PreAuthorize("hasRole('DRIVER')")
    public BookingPage assigned(@AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return bookings.history(user.userId(), false, page, size);
    }
    @GetMapping("/{id}")
    public BookingResponse get(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable long id) {
        return bookings.get(id, user);
    }
    @PatchMapping("/{id}/cancel")
    @PreAuthorize("hasRole('CUSTOMER')")
    public BookingResponse cancel(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable long id) {
        return workflow.cancel(id, user.userId());
    }
    @PatchMapping("/{id}/accept")
    @PreAuthorize("hasRole('DRIVER')")
    public BookingResponse accept(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable long id) {
        return workflow.accept(id, user.userId());
    }
    @PatchMapping("/{id}/reject")
    @PreAuthorize("hasRole('DRIVER')")
    public BookingResponse reject(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable long id) {
        return workflow.reject(id, user.userId());
    }
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('DRIVER')")
    public BookingResponse status(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable long id,
                                  @Valid @RequestBody StatusRequest request) {
        return workflow.advance(id, user.userId(), request.status());
    }
}
