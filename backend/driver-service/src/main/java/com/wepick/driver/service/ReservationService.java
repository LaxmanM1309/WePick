package com.wepick.driver.service;

import com.wepick.driver.dto.ReservationResponse;
import com.wepick.driver.entity.Driver;
import com.wepick.driver.entity.ReservationAttempt;
import com.wepick.driver.enums.*;
import com.wepick.driver.repository.DriverRepository;
import com.wepick.driver.repository.ReservationAttemptRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;
import java.util.UUID;

import static com.wepick.driver.enums.DriverAvailability.*;

@Service
public class ReservationService {
    private final DriverRepository drivers;
    private final ReservationAttemptRepository attempts;
    public ReservationService(DriverRepository drivers, ReservationAttemptRepository attempts) {
        this.drivers = drivers;
        this.attempts = attempts;
    }

    @Transactional
    public Optional<ReservationResponse> reserve(long bookingId, UUID key, Long excludedDriverId) {
        // Lock the durable attempt first. A release and a delayed reserve for the same key serialize.
        ReservationAttempt attempt = lockAttempt(bookingId, key);
        if (attempt.isClosed()) return Optional.empty();
        var existing = drivers.findByActiveReservationKey(key);
        if (existing.isPresent()) return Optional.of(response(existing.get()));
        if (drivers.findByActiveBookingId(bookingId).isPresent())
            throw DriverService.conflict("Booking already has a different active reservation");

        for (Long candidateId : drivers.findCandidateIds(AVAILABLE, VerificationStatus.VERIFIED)) {
            var candidate = drivers.findForUpdate(candidateId);
            if (candidate.isEmpty()) continue;
            Driver d = candidate.get();
            if (d.getAvailability() != AVAILABLE || d.getActiveBookingId() != null
                    || d.getVerificationStatus() != VerificationStatus.VERIFIED
                    || d.getUserId().equals(excludedDriverId)) continue;
            d.reserve(bookingId, key);
            drivers.saveAndFlush(d);
            return Optional.of(response(d));
        }
        // No suitable driver: permanently close this attempt. The next assignment uses a fresh key.
        attempt.close();
        attempts.saveAndFlush(attempt);
        return Optional.empty();
    }

    @Transactional
    public void accept(long bookingId, UUID key, long driverUserId) {
        ReservationAttempt attempt = lockAttempt(bookingId, key);
        if (attempt.isClosed()) throw DriverService.conflict("Reservation attempt is closed");
        Driver d = drivers.findUserForUpdate(driverUserId).orElseThrow(DriverService::notFound);
        if (d.getActiveBookingId() == null || d.getActiveBookingId() != bookingId
                || !key.equals(d.getActiveReservationKey()))
            throw DriverService.conflict("Driver does not hold this reservation");
        if (d.getAvailability() == BUSY) return;
        if (d.getAvailability() != RESERVED) throw DriverService.conflict("Driver is not reserved");
        d.accept();
        drivers.saveAndFlush(d);
    }

    @Transactional
    public void release(long bookingId, UUID key) {
        // Creating a closed tombstone even if reserve never arrived prevents a late reserve.
        ReservationAttempt attempt = lockAttempt(bookingId, key);
        if (attempt.isClosed()) return;
        drivers.findReservationForUpdate(key).ifPresent(d -> {
            if (key.equals(d.getActiveReservationKey()) && d.getActiveBookingId() != null
                    && d.getActiveBookingId() == bookingId) {
                d.release();
                drivers.saveAndFlush(d);
            }
        });
        attempt.close();
        attempts.saveAndFlush(attempt);
    }

    private ReservationAttempt lockAttempt(long bookingId, UUID key) {
        var attempt = attempts.findForUpdate(key).orElseGet(() ->
                attempts.saveAndFlush(new ReservationAttempt(key, bookingId)));
        // A unique-key race on initial insertion becomes HTTP 409 and can safely be retried.
        if (attempt.getBookingId() != bookingId)
            throw DriverService.conflict("Reservation key belongs to another booking");
        return attempt;
    }
    private static ReservationResponse response(Driver d) { return new ReservationResponse(d.getUserId()); }
}
