package com.wepick.booking.service;

import com.wepick.booking.client.DriverClient;
import com.wepick.booking.dto.BookingResponse;
import com.wepick.booking.entity.Booking;
import com.wepick.booking.enums.BookingStatus;
import com.wepick.booking.repository.BookingRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import static com.wepick.booking.enums.BookingStatus.*;

@Service
public class BookingWorkflow {
    private final BookingRepository bookings;
    private final DriverClient drivers;

    public BookingWorkflow(BookingRepository bookings, DriverClient drivers) {
        this.bookings = bookings;
        this.drivers = drivers;
    }

    /** Commit this marker BEFORE calling the other database. It supports retry after an uncertain timeout. */
    @Transactional
    public BookingResponse prepareAssignment(long id, long customerId) {
        Booking b = lock(id);
        BookingService.requireCustomer(b, customerId);
        if (b.getStatus() == DRIVER_ASSIGNED) return BookingResponse.from(b);
        requireStatus(b, PENDING);
        b.markReservationPossible();
        return saved(b);
    }

    @Transactional
    public BookingResponse assign(long id, long customerId) {
        Booking b = lock(id);
        BookingService.requireCustomer(b, customerId);
        if (b.getStatus() == DRIVER_ASSIGNED) return BookingResponse.from(b);
        requireStatus(b, PENDING);
        if (!b.isReservationPossible()) throw conflict("Prepare assignment before reserving a driver");
        var reserved = drivers.reserve(id, b.getReservationKey(), b.getLastRejectedDriverId());
        if (reserved.isPresent()) b.assign(reserved.get());
        else b.clearReservationPossible();
        return saved(b);
    }

    @Transactional
    public BookingResponse accept(long id, long driverId) {
        Booking b = lock(id);
        BookingService.requireDriver(b, driverId);
        if (b.getStatus() == ACCEPTED) return BookingResponse.from(b);
        requireStatus(b, DRIVER_ASSIGNED);
        drivers.accept(id, b.getReservationKey(), driverId);
        b.transitionTo(ACCEPTED);
        return saved(b);
    }

    @Transactional
    public BookingResponse reject(long id, long driverId) {
        Booking b = lock(id);
        // Retrying the same rejection while still pending is safe.
        if (b.getStatus() == PENDING && b.getLastRejectedDriverId() != null
                && b.getLastRejectedDriverId() == driverId) return BookingResponse.from(b);
        BookingService.requireDriver(b, driverId);
        requireStatus(b, DRIVER_ASSIGNED);
        drivers.release(id, b.getReservationKey());
        b.reject();
        return saved(b);
    }

    @Transactional
    public BookingResponse cancel(long id, long customerId) {
        Booking b = lock(id);
        BookingService.requireCustomer(b, customerId);
        if (b.getStatus() == CANCELLED) return BookingResponse.from(b);
        if (!b.getStatus().canTransitionTo(CANCELLED)) throw conflict("Booking cannot be cancelled after pickup");
        if (b.isReservationPossible()) drivers.release(id, b.getReservationKey());
        b.transitionTo(CANCELLED);
        b.clearReservationPossible();
        return saved(b);
    }

    @Transactional
    public BookingResponse advance(long id, long driverId, BookingStatus target) {
        Booking b = lock(id);
        BookingService.requireDriver(b, driverId);
        if (target != PICKED_UP && target != IN_TRANSIT && target != DELIVERED)
            throw conflict("Use accept/reject/cancel endpoints for other status changes");
        if (b.getStatus() == target) return BookingResponse.from(b);
        if (!b.getStatus().canTransitionTo(target))
            throw conflict("Invalid transition: " + b.getStatus() + " to " + target);
        if (target == DELIVERED) {
            drivers.release(id, b.getReservationKey());
            b.clearReservationPossible();
        }
        b.transitionTo(target);
        return saved(b);
    }

    private Booking lock(long id) {
        return bookings.findForUpdate(id).orElseThrow(BookingService::notFound);
    }
    private BookingResponse saved(Booking b) {
        return BookingResponse.from(bookings.saveAndFlush(b));
    }
    private void requireStatus(Booking b, BookingStatus expected) {
        if (b.getStatus() != expected) throw conflict("Expected " + expected + " but booking is " + b.getStatus());
    }
    private static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
