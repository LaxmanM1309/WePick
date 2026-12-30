package com.wepick.booking.service;
import com.wepick.booking.enums.*;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.assertj.core.api.Assertions.*;
import static com.wepick.booking.enums.BookingStatus.*;

class FareAndStatusTest {
    private final FareService fares = new FareService();

    @Test void exactMoneyCalculation() {
        assertThat(fares.estimate(VehicleType.CAR, new BigDecimal("50")).estimatedFare())
                .isEqualByComparingTo("900.00");
        assertThat(fares.estimate(VehicleType.BIKE, new BigDecimal("17.25")).estimatedFare())
                .isEqualByComparingTo("253.50");
    }
    @Test void invalidDistanceRejected() {
        assertThatThrownBy(() -> fares.estimate(VehicleType.CAR, BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
    }
    @Test void stateMachineAllowsOnlyDefinedTransitions() {
        assertThat(PENDING.canTransitionTo(DRIVER_ASSIGNED)).isTrue();
        assertThat(DRIVER_ASSIGNED.canTransitionTo(PENDING)).isTrue();
        assertThat(ACCEPTED.canTransitionTo(CANCELLED)).isTrue();
        assertThat(PENDING.canTransitionTo(DELIVERED)).isFalse();
        assertThat(PICKED_UP.canTransitionTo(CANCELLED)).isFalse();
        for (var status : BookingStatus.values()) {
            assertThat(DELIVERED.canTransitionTo(status)).isFalse();
            assertThat(CANCELLED.canTransitionTo(status)).isFalse();
        }
    }
}
