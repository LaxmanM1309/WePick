package com.wepick.booking.entity;

import com.wepick.booking.enums.BookingStatus;
import com.wepick.booking.enums.VehicleType;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "bookings", indexes = {
        @Index(name = "idx_booking_customer", columnList = "customer_id,created_at"),
        @Index(name = "idx_booking_driver", columnList = "driver_id,created_at"),
        @Index(name = "idx_booking_status", columnList = "status")
})
public class Booking {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "customer_id", nullable = false)
    private Long customerId;
    // This is the driver's USER ID from the User Service, not the driver-profile row ID.
    @Column(name = "driver_id")
    private Long driverId;
    @Column(name = "last_rejected_driver_id")
    private Long lastRejectedDriverId;

    @Column(nullable = false, length = 250)
    private String pickupLocation;
    @Column(nullable = false, length = 250)
    private String dropLocation;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 16)
    private VehicleType vehicleType;
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal distanceKm;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal estimatedFare;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 24)
    private BookingStatus status = BookingStatus.PENDING;
    // Durable marker: an uncertain reserve call may have succeeded in Driver Service.
    @Column(name = "reservation_key")
    private UUID reservationKey;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @Column(nullable = false)
    private Instant updatedAt;
    @Version
    private long version;

    protected Booking() {}

    public Booking(long customerId, String pickup, String drop, VehicleType vehicle,
                   BigDecimal distance, BigDecimal fare) {
        this.customerId = customerId;
        this.pickupLocation = pickup;
        this.dropLocation = drop;
        this.vehicleType = vehicle;
        this.distanceKm = distance;
        this.estimatedFare = fare;
    }
    @PrePersist
    void createTimestamps() { createdAt = updatedAt = Instant.now(); }
    @PreUpdate
    void updateTimestamp() { updatedAt = Instant.now(); }

    public void transitionTo(BookingStatus target) {
        if (!status.canTransitionTo(target))
            throw new IllegalStateException("Cannot transition " + status + " to " + target);
        status = target;
    }
    public void assign(long driverUserId) {
        transitionTo(BookingStatus.DRIVER_ASSIGNED);
        driverId = driverUserId;
    }
    public void reject() {
        transitionTo(BookingStatus.PENDING);
        lastRejectedDriverId = driverId;
        driverId = null;
        reservationKey = null;
    }
    public void markReservationPossible() { if (reservationKey == null) reservationKey = UUID.randomUUID(); }
    public void clearReservationPossible() { reservationKey = null; }

    public Long getId() { return id; }
    public Long getCustomerId() { return customerId; }
    public Long getDriverId() { return driverId; }
    public Long getLastRejectedDriverId() { return lastRejectedDriverId; }
    public String getPickupLocation() { return pickupLocation; }
    public String getDropLocation() { return dropLocation; }
    public VehicleType getVehicleType() { return vehicleType; }
    public BigDecimal getDistanceKm() { return distanceKm; }
    public BigDecimal getEstimatedFare() { return estimatedFare; }
    public BookingStatus getStatus() { return status; }
    public boolean isReservationPossible() { return reservationKey != null; }
    public UUID getReservationKey() { return reservationKey; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public long getVersion() { return version; }
}
