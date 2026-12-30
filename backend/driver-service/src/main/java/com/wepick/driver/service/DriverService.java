package com.wepick.driver.service;

import com.wepick.driver.dto.DriverResponse;
import com.wepick.driver.entity.Driver;
import com.wepick.driver.enums.*;
import com.wepick.driver.repository.DriverRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.Locale;

@Service
public class DriverService {
    private final DriverRepository drivers;
    private final boolean demoAutoVerify;

    public DriverService(DriverRepository drivers,
                         @Value("${wepick.driver.demo-auto-verify}") boolean demoAutoVerify) {
        this.drivers = drivers;
        this.demoAutoVerify = demoAutoVerify;
    }

    @Transactional
    public DriverResponse createProfile(long userId, String rawLicense) {
        String license = rawLicense.replaceAll("[ -]", "").toUpperCase(Locale.ROOT);
        if (license.length() < 4 || license.length() > 40)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid normalized license number");
        if (drivers.existsByUserId(userId))
            throw conflict("Driver profile already exists");
        if (drivers.existsByLicenseNumber(license))
            throw conflict("License number is already registered");
        VerificationStatus verification = demoAutoVerify ? VerificationStatus.VERIFIED : VerificationStatus.PENDING;
        return DriverResponse.from(drivers.saveAndFlush(new Driver(userId, license, verification)));
    }

    @Transactional(readOnly = true)
    public DriverResponse getProfile(long userId) {
        return DriverResponse.from(drivers.findByUserId(userId).orElseThrow(DriverService::notFound));
    }

    @Transactional
    public DriverResponse changeAvailability(long userId, DriverAvailability availability) {
        if (availability != DriverAvailability.AVAILABLE && availability != DriverAvailability.OFFLINE)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Driver may only choose AVAILABLE or OFFLINE");
        Driver driver = drivers.findUserForUpdate(userId).orElseThrow(DriverService::notFound);
        if (driver.getActiveBookingId() != null)
            throw conflict("Cannot change availability during an active reservation or journey");
        if (availability == DriverAvailability.AVAILABLE && driver.getVerificationStatus() != VerificationStatus.VERIFIED)
            throw conflict("Driver profile is not verified");
        driver.setPublicAvailability(availability);
        return DriverResponse.from(drivers.saveAndFlush(driver));
    }

    static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Driver profile not found");
    }
    static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
