package com.wepick.booking.dto;
import com.wepick.booking.enums.VehicleType;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record EstimateRequest(
        @NotNull VehicleType vehicleType,
        @NotNull @DecimalMin("0.01") @DecimalMax("10000.00")
        @Digits(integer = 5, fraction = 2) BigDecimal distanceKm) {}
