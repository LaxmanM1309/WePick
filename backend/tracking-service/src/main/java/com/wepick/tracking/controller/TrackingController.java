package com.wepick.tracking.controller;
import com.wepick.tracking.dto.*;
import com.wepick.tracking.security.AuthenticatedUser;
import com.wepick.tracking.service.TrackingService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/tracking")
public class TrackingController {
    private final TrackingService tracking;
    public TrackingController(TrackingService tracking){this.tracking=tracking;}
    @GetMapping("/health") public Map<String,String> health(){return Map.of("status","UP");}
    @GetMapping("/{id}/latest")
    public ResponseEntity<LocationResponse> latest(@PathVariable long id,@RequestHeader("Authorization") String bearer){
        return tracking.latest(id,bearer).map(ResponseEntity::ok).orElseGet(()->ResponseEntity.noContent().build());
    }
    @GetMapping("/{id}/history")
    public List<LocationResponse> history(@PathVariable long id,@RequestHeader("Authorization") String bearer,
        @RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="100") int size){
        return tracking.history(id,bearer,page,size);
    }
    @PostMapping("/{id}/locations") @PreAuthorize("hasRole('DRIVER')")
    public ResponseEntity<LocationResponse> ingest(@PathVariable long id,@RequestHeader("Authorization") String bearer,
        @AuthenticationPrincipal AuthenticatedUser driver,@Valid @RequestBody LocationRequest body){
        return ResponseEntity.status(201).body(tracking.ingest(id,bearer,driver,body));
    }
    @PostMapping("/{id}/simulate") @PreAuthorize("hasRole('DRIVER')")
    public ResponseEntity<Void> simulate(@PathVariable long id,@RequestHeader("Authorization") String bearer,
        @AuthenticationPrincipal AuthenticatedUser driver,@Valid @RequestBody SimulationRequest body){
        tracking.start(id,bearer,driver,body); return ResponseEntity.accepted().build();
    }
    @PostMapping("/{id}/stop") @PreAuthorize("hasRole('DRIVER')")
    public ResponseEntity<Void> stop(@PathVariable long id,@RequestHeader("Authorization") String bearer,
        @AuthenticationPrincipal AuthenticatedUser driver){
        tracking.stop(id,bearer,driver);return ResponseEntity.noContent().build();
    }
}
