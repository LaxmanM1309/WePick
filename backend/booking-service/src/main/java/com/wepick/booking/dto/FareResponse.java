package com.wepick.booking.dto;
import com.wepick.booking.enums.VehicleType;
import java.math.BigDecimal;

public record FareResponse(VehicleType vehicleType, BigDecimal distanceKm, BigDecimal baseFare,
                           BigDecimal ratePerKm, BigDecimal estimatedFare, String currency) {}
