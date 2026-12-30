package com.wepick.driver.dto;

import com.wepick.driver.entity.Driver;
import com.wepick.driver.enums.*;
import java.time.Instant;

public record DriverResponse(Long id, Long userId, String licenseNumber, DriverAvailability availability,
        VerificationStatus verificationStatus, Long activeBookingId, Instant createdAt, Instant updatedAt) {
    public static DriverResponse from(Driver d) {
        return new DriverResponse(d.getId(), d.getUserId(), d.getLicenseNumber(), d.getAvailability(),
                d.getVerificationStatus(), d.getActiveBookingId(), d.getCreatedAt(), d.getUpdatedAt());
    }
}
