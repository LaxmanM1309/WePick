package com.wepick.driver.dto;
import com.wepick.driver.enums.DriverAvailability;
import jakarta.validation.constraints.NotNull;
public record AvailabilityRequest(@NotNull DriverAvailability availability) {}
