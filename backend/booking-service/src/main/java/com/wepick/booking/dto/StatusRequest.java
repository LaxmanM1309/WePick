package com.wepick.booking.dto;
import com.wepick.booking.enums.BookingStatus;
import jakarta.validation.constraints.NotNull;
public record StatusRequest(@NotNull BookingStatus status) {}
