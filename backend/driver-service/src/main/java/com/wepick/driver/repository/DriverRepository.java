package com.wepick.driver.repository;

import com.wepick.driver.entity.Driver;
import com.wepick.driver.enums.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.UUID;
import java.util.Optional;

public interface DriverRepository extends JpaRepository<Driver, Long> {
    Optional<Driver> findByUserId(Long userId);
    Optional<Driver> findByActiveBookingId(Long bookingId);
    Optional<Driver> findByActiveReservationKey(UUID reservationKey);
    boolean existsByUserId(Long userId);
    boolean existsByLicenseNumber(String licenseNumber);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from Driver d where d.userId = :userId")
    Optional<Driver> findUserForUpdate(@Param("userId") Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from Driver d where d.id = :id")
    Optional<Driver> findForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from Driver d where d.activeReservationKey = :key")
    Optional<Driver> findReservationForUpdate(@Param("key") UUID key);

    // Only IDs are loaded here. Eligibility is checked AGAIN under a row lock before mutation.
    @Query("select d.id from Driver d where d.availability = :availability "
            + "and d.verificationStatus = :verification and d.activeBookingId is null order by d.id")
    List<Long> findCandidateIds(@Param("availability") DriverAvailability availability,
                                @Param("verification") VerificationStatus verification);
}
