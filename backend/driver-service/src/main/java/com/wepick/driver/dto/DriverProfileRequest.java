package com.wepick.driver.dto;
import jakarta.validation.constraints.*;
public record DriverProfileRequest(
        @NotBlank @Size(min = 4, max = 40)
        @Pattern(regexp = "[a-zA-Z0-9 -]+", message = "Use letters, digits, spaces or hyphens")
        String licenseNumber) {}
