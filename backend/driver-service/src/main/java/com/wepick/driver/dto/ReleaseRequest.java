package com.wepick.driver.dto;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;
public record ReleaseRequest(@NotNull UUID reservationKey) {}
