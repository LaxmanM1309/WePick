package com.wepick.booking.enums;

public enum BookingStatus {
    PENDING, DRIVER_ASSIGNED, ACCEPTED, PICKED_UP, IN_TRANSIT, DELIVERED, CANCELLED;

    public boolean canTransitionTo(BookingStatus target) {
        return switch (this) {
            case PENDING -> target == DRIVER_ASSIGNED || target == CANCELLED;
            case DRIVER_ASSIGNED -> target == ACCEPTED || target == PENDING || target == CANCELLED;
            case ACCEPTED -> target == PICKED_UP || target == CANCELLED;
            case PICKED_UP -> target == IN_TRANSIT;
            case IN_TRANSIT -> target == DELIVERED;
            case DELIVERED, CANCELLED -> false;
        };
    }
}
