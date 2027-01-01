package com.wepick.tracking.repository;
import com.wepick.tracking.entity.TrackingLocation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Pageable;
import java.util.List;
import java.util.Optional;

public interface TrackingRepository extends JpaRepository<TrackingLocation,Long> {
    Optional<TrackingLocation> findFirstByBookingIdOrderByIdDesc(long bookingId);
    List<TrackingLocation> findByBookingIdOrderByIdDesc(long bookingId, Pageable pageable);
}
