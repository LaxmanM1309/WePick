package com.wepick.driver.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/**
 * A durable reservation attempt. A closed row acts as a tombstone so that
 * delayed/retried requests cannot re-reserve a driver after cancellation/rejection.
 */
@Entity
@Table(name = "reservation_attempts")
public class ReservationAttempt {
    @Id
    private UUID id;
    @Column(nullable = false, updatable = false)
    private long bookingId;
    @Column(nullable = false)
    private boolean closed;
    @Column(nullable = false, updatable = false)
    private Instant createdAt;
    @Version
    private Long version;

    protected ReservationAttempt() {}
    public ReservationAttempt(UUID id, long bookingId) {
        this.id = id;
        this.bookingId = bookingId;
        this.createdAt = Instant.now();
    }
    public void close() { closed = true; }
    public long getBookingId() { return bookingId; }
    public boolean isClosed() { return closed; }
}
