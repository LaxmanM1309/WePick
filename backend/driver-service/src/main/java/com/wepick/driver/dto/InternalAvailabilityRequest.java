package com.wepick.driver.dto;
import com.wepick.driver.enums.DriverAvailability;
import jakarta.validation.constraints.*;
import java.util.UUID;
public record InternalAvailabilityRequest(@Positive long bookingId, @NotNull UUID reservationKey, @NotNull DriverAvailability availability) {}
