package com.wepick.booking.dto;
import com.wepick.booking.entity.Booking;
import org.springframework.data.domain.Page;
import java.util.List;

public record BookingPage(List<BookingResponse> content, int page, int size, long totalElements, int totalPages) {
    public static BookingPage from(Page<Booking> result) {
        return new BookingPage(result.getContent().stream().map(BookingResponse::from).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }
}
