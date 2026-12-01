package com.example.hotelmanagement.repository;

import com.example.hotelmanagement.entity.BookingStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface BookingStatusHistoryRepository
        extends JpaRepository<BookingStatusHistory, Integer> {

    List<BookingStatusHistory> findByBookingIdOrderByChangedAtDesc(
            Integer bookingId
    );

}
