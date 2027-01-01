package com.wepick.tracking.dto;
import com.wepick.tracking.entity.TrackingLocation;
import java.time.Instant;
public record LocationResponse(Long id,long bookingId,double latitude,double longitude,Instant recordedAt,boolean simulated) {
    public static LocationResponse from(TrackingLocation p) {
        return new LocationResponse(p.getId(),p.getBookingId(),p.getLatitude(),p.getLongitude(),p.getRecordedAt(),p.isSimulated());
    }
}
