package com.wepick.driver.dto;
import jakarta.validation.constraints.*;
import java.util.UUID;
public record ReserveRequest(@Positive long bookingId, @NotNull UUID reservationKey, @Positive Long excludedDriverId) {}
