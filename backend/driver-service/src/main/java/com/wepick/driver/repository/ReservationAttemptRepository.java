package com.wepick.driver.repository;

import com.wepick.driver.entity.ReservationAttempt;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import java.util.UUID;

public interface ReservationAttemptRepository extends JpaRepository<ReservationAttempt, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from ReservationAttempt a where a.id = :key")
    Optional<ReservationAttempt> findForUpdate(@Param("key") UUID key);
}
