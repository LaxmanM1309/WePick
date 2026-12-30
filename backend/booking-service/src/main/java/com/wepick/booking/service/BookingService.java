package com.wepick.booking.service;

import com.wepick.booking.dto.*;
import com.wepick.booking.entity.Booking;
import com.wepick.booking.repository.BookingRepository;
import com.wepick.booking.security.AuthenticatedUser;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class BookingService {
    private final BookingRepository bookings;
    private final FareService fares;

    public BookingService(BookingRepository bookings, FareService fares) {
        this.bookings = bookings;
        this.fares = fares;
    }

    // Transaction ends before the network request in BookingWorkflow.
    @Transactional
    public BookingResponse create(long customerId, CreateBookingRequest request) {
        String pickup = request.pickupLocation().strip();
        String drop = request.dropLocation().strip();
        if (pickup.equalsIgnoreCase(drop))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pickup and drop must differ");
        var fare = fares.estimate(request.vehicleType(), request.distanceKm());
        return BookingResponse.from(bookings.saveAndFlush(new Booking(customerId, pickup, drop,
                request.vehicleType(), request.distanceKm(), fare.estimatedFare())));
    }

    @Transactional(readOnly = true)
    public BookingResponse get(long id, AuthenticatedUser actor) {
        Booking b = bookings.findById(id).orElseThrow(BookingService::notFound);
        if (actor.isCustomer()) requireCustomer(b, actor.userId());
        else requireDriver(b, actor.userId());
        return BookingResponse.from(b);
    }

    @Transactional(readOnly = true)
    public BookingPage history(long userId, boolean customer, int page, int size) {
        if (page < 0 || size < 1 || size > 100)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "page must be >= 0; size must be 1-100");
        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        return BookingPage.from(customer ? bookings.findByCustomerId(userId, pageable)
                : bookings.findByDriverId(userId, pageable));
    }

    static void requireCustomer(Booking b, long userId) {
        if (b.getCustomerId() != userId) throw notFound();
    }
    static void requireDriver(Booking b, long userId) {
        if (b.getDriverId() == null || b.getDriverId() != userId) throw notFound();
    }
    static ResponseStatusException notFound() {
        // Don't reveal whether a different user's booking exists.
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found");
    }
}
