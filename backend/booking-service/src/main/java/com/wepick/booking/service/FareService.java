package com.wepick.booking.service;

import com.wepick.booking.dto.FareResponse;
import com.wepick.booking.enums.VehicleType;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class FareService {
    public FareResponse estimate(VehicleType vehicle, BigDecimal distanceKm) {
        if (vehicle == null || distanceKm == null || distanceKm.signum() <= 0
                || distanceKm.compareTo(new BigDecimal("10000.00")) > 0)
            throw new IllegalArgumentException("Invalid vehicle or distance");
        BigDecimal base = vehicle == VehicleType.CAR ? new BigDecimal("300.00") : new BigDecimal("150.00");
        BigDecimal rate = vehicle == VehicleType.CAR ? new BigDecimal("12.00") : new BigDecimal("6.00");
        BigDecimal fare = base.add(rate.multiply(distanceKm)).setScale(2, RoundingMode.HALF_UP);
        return new FareResponse(vehicle, distanceKm, base, rate, fare, "INR");
    }
}
