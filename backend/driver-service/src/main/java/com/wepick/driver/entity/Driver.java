package com.wepick.driver.entity;

import com.wepick.driver.enums.*;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "drivers", indexes = {
        @Index(name = "idx_driver_matching", columnList = "verification_status,availability,id")
})
public class Driver {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true)
    private Long userId;
    @Column(nullable = false, unique = true, length = 40)
    private String licenseNumber;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 16)
    private DriverAvailability availability = DriverAvailability.OFFLINE;
    @Enumerated(EnumType.STRING) @Column(name = "verification_status", nullable = false, length = 16)
    private VerificationStatus verificationStatus;
    // A database uniqueness constraint means one booking cannot hold two active drivers.
    // Null is permitted for every driver without an active booking.
    @Column(name = "active_booking_id", unique = true)
    private Long activeBookingId;
    @Column(name = "active_reservation_key", unique = true)
    private UUID activeReservationKey;
    @Column(nullable = false, updatable = false)
    private Instant createdAt;
    @Column(nullable = false)
    private Instant updatedAt;
    @Version
    private long version;

    protected Driver() {}
    public Driver(long userId, String licenseNumber, VerificationStatus verificationStatus) {
        this.userId = userId;
        this.licenseNumber = licenseNumber;
        this.verificationStatus = verificationStatus;
    }
    @PrePersist
    void createTimestamps() { createdAt = updatedAt = Instant.now(); }
    @PreUpdate
    void updateTimestamp() { updatedAt = Instant.now(); }
    public void setPublicAvailability(DriverAvailability value) { availability = value; }
    public void reserve(long bookingId, UUID reservationKey) {
        availability = DriverAvailability.RESERVED;
        activeBookingId = bookingId;
        activeReservationKey = reservationKey;
    }
    public void accept() { availability = DriverAvailability.BUSY; }
    public void release() {
        activeBookingId = null;
        activeReservationKey = null;
        availability = DriverAvailability.AVAILABLE;
    }
    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public String getLicenseNumber() { return licenseNumber; }
    public DriverAvailability getAvailability() { return availability; }
    public VerificationStatus getVerificationStatus() { return verificationStatus; }
    public Long getActiveBookingId() { return activeBookingId; }
    public UUID getActiveReservationKey() { return activeReservationKey; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
