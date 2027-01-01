package com.wepick.tracking.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name="tracking_locations", indexes=@Index(name="idx_tracking_booking_id", columnList="booking_id,id"))
public class TrackingLocation {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(name="booking_id", nullable=false) private long bookingId;
    @Column(nullable=false) private double latitude;
    @Column(nullable=false) private double longitude;
    @Column(nullable=false) private Instant recordedAt;
    @Column(nullable=false) private boolean simulated;
    protected TrackingLocation() {}
    public TrackingLocation(long bookingId, double latitude, double longitude, boolean simulated) {
        this.bookingId=bookingId; this.latitude=latitude; this.longitude=longitude;
        this.recordedAt=Instant.now(); this.simulated=simulated;
    }
    public Long getId(){return id;}
    public long getBookingId(){return bookingId;}
    public double getLatitude(){return latitude;}
    public double getLongitude(){return longitude;}
    public Instant getRecordedAt(){return recordedAt;}
    public boolean isSimulated(){return simulated;}
}
