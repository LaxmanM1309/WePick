package com.wepick.tracking.dto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

public record SimulationRequest(@NotNull @Valid LocationRequest start,
                                @NotNull @Valid LocationRequest end,
                                @Min(2) @Max(100) int steps) {}
