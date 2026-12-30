package com.wepick.booking.dto;

import com.wepick.booking.entity.Booking;
import com.wepick.booking.enums.*;
import java.math.BigDecimal;
import java.time.Instant;

public record BookingResponse(Long id, Long customerId, Long driverId, String pickupLocation,
        String dropLocation, VehicleType vehicleType, BigDecimal distanceKm,
        BigDecimal estimatedFare, BookingStatus status, Instant createdAt, Instant updatedAt) {
    public static BookingResponse from(Booking b) {
        return new BookingResponse(b.getId(), b.getCustomerId(), b.getDriverId(), b.getPickupLocation(),
                b.getDropLocation(), b.getVehicleType(), b.getDistanceKm(), b.getEstimatedFare(),
                b.getStatus(), b.getCreatedAt(), b.getUpdatedAt());
    }
}
