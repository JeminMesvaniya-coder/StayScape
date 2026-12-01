package com.example.hotelmanagement.service;

import com.example.hotelmanagement.entity.Booking;
import com.example.hotelmanagement.entity.BookingStatus;
import com.example.hotelmanagement.entity.BookingStatusHistory;
import com.example.hotelmanagement.repository.BookingStatusHistoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class BookingStatusHistoryService {

    private final BookingStatusHistoryRepository historyRepository;

    public BookingStatusHistoryService(
            BookingStatusHistoryRepository historyRepository) {
        this.historyRepository = historyRepository;
    }

    @Transactional
    public void saveStatusHistory(
            Booking booking,
            BookingStatus oldStatus,
            BookingStatus newStatus,
            String changedBy,
            String reason) {

        BookingStatusHistory history = new BookingStatusHistory();

        history.setBooking(booking);
        history.setOldStatus(oldStatus);
        history.setNewStatus(newStatus);
        history.setChangedBy(changedBy);
        history.setReason(reason);

        historyRepository.save(history);
    }

    public List<BookingStatusHistory> getHistoryByBookingId(
            Integer bookingId) {

        return historyRepository
                .findByBookingIdOrderByChangedAtDesc(bookingId);
    }

}
