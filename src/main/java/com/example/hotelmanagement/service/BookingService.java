package com.example.hotelmanagement.service;


import com.example.hotelmanagement.entity.Booking;
import com.example.hotelmanagement.entity.BookingStatus;
import com.example.hotelmanagement.entity.Hotel;
import com.example.hotelmanagement.entity.HotelStatus;
import com.example.hotelmanagement.repository.BookingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.example.hotelmanagement.repository.HotelRepository;

import java.math.BigDecimal;
import java.time.temporal.ChronoUnit;
import java.util.List;

import com.example.hotelmanagement.service.BookingStatusHistoryService;

@Service
public class BookingService {

    private final BookingRepository bookingRepository;
    private final HotelRepository hotelRepository;
    private final BookingStatusHistoryService bookingStatusHistoryService;

    public BookingService(
            BookingRepository bookingRepository,
            HotelRepository hotelRepository,
            BookingStatusHistoryService bookingStatusHistoryService) {

        this.bookingRepository = bookingRepository;
        this.hotelRepository = hotelRepository;
        this.bookingStatusHistoryService = bookingStatusHistoryService;
    }

    @Transactional
    public Booking saveBooking(Booking booking) {
        validateBooking(booking);

        Hotel lockedHotel = hotelRepository
                .findByIdForUpdate(booking.getHotel().getId())
                .orElseThrow(() -> new IllegalArgumentException("Hotel not found."));

        booking.setHotel(lockedHotel);

        if (lockedHotel.getStatus() != HotelStatus.ACTIVE) {
            throw new IllegalArgumentException(
                    "Only active hotels can be booked."
            );
        }

        List<BookingStatus> activeStatuses = List.of(
                BookingStatus.PENDING,
                BookingStatus.CONFIRMED
        );

        long overlappingBookings =
                bookingRepository.countByHotelIdAndStatusInAndCheckInDateLessThanAndCheckOutDateGreaterThan(
                        booking.getHotel().getId(),
                        activeStatuses,
                        booking.getCheckOutDate(),
                        booking.getCheckInDate()
                );

        if (overlappingBookings >= booking.getHotel().getTotalRooms()) {
            throw new IllegalArgumentException(
                    "No rooms available for the selected dates."
            );
        }

        BigDecimal totalPrice = calculateTotalPrice(
                booking.getHotel(),
                booking.getCheckInDate(),
                booking.getCheckOutDate()
        );

        booking.setTotalPrice(totalPrice);

        Booking savedBooking = bookingRepository.save(booking);

        bookingStatusHistoryService.saveStatusHistory(
                savedBooking,
                null,
                savedBooking.getStatus(),
                "CUSTOMER",
                "Booking created"
        );

        return savedBooking;
    }


    public int getAvailableRooms(
            Integer hotelId,
            java.time.LocalDate checkInDate,
            java.time.LocalDate checkOutDate) {

        Hotel hotel = hotelRepository.findById(hotelId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Hotel not found."));

        if (checkInDate == null || checkOutDate == null ||
                !checkOutDate.isAfter(checkInDate)) {
            throw new IllegalArgumentException(
                    "Invalid check-in or check-out date."
            );
        }

        List<BookingStatus> activeStatuses = List.of(
                BookingStatus.PENDING,
                BookingStatus.CONFIRMED
        );

        long bookedRooms =
                bookingRepository.countByHotelIdAndStatusInAndCheckInDateLessThanAndCheckOutDateGreaterThan(
                        hotelId,
                        activeStatuses,
                        checkOutDate,
                        checkInDate
                );

        return (int) (hotel.getTotalRooms() - bookedRooms);
    }


    public List<Booking> getAllBookings() {
        return bookingRepository.findAllByOrderByIdDesc();
    }


    public List<Booking> getRecentBookings() {
        return bookingRepository.findTop5ByOrderByIdDesc();
    }


    public Booking gteBookingById(Integer id) {
        return bookingRepository.findById(id).orElse(null);
    }


    public Booking getBookingByIdAndCustomerId(Integer bookingId, Integer customerId) {
        return bookingRepository.findByIdAndCustomerId(bookingId, customerId)
                .orElse(null);
    }


    public Booking getBookingByIdAndOwnerId(
            Integer bookingId,
            Integer ownerId) {

        Booking booking = bookingRepository.findById(bookingId)
                .orElse(null);

        if (booking == null) {
            return null;
        }

        if (booking.getHotel() == null
                || booking.getHotel().getOwner() == null
                || !booking.getHotel().getOwner().getId().equals(ownerId)) {
            return null;
        }

        return booking;
    }


    public BigDecimal calculateTotalPrice(
            Hotel hotel,
            java.time.LocalDate checkInDate,
            java.time.LocalDate checkOutDate) {

        long totalDays = ChronoUnit.DAYS.between(
                checkInDate,
                checkOutDate
        );

        if (totalDays <= 0) {
            throw new IllegalArgumentException(
                    "Check-out date must be after check-in date."
            );
        }

        return hotel.getRoomPrice().multiply(
                BigDecimal.valueOf(totalDays)
        );
    }


    public List<Booking> getBookingsByCustomer(Integer customerId) {
        return bookingRepository.findByCustomerId(customerId);
    }


    public List<Booking> searchCustomerBookings(
            Integer customerId,
            Integer bookingId,
            String hotelName,
            BookingStatus status) {

        if (hotelName != null && hotelName.isBlank()) {
            hotelName = null;
        }

        return bookingRepository.searchCustomerBookings(
                customerId,
                bookingId,
                hotelName,
                status
        );
    }


    public List<Booking> searchAdminBookings(
            Integer bookingId,
            String hotelName,
            BookingStatus status) {

        if (hotelName != null && hotelName.isBlank()) {
            hotelName = null;
        }

        return bookingRepository.searchAdminBookings(
                bookingId,
                hotelName,
                status
        );
    }


    public List<Booking> getBookingsByHotel(Integer hotelId) {
        return bookingRepository.findByHotelId(hotelId);
    }


    public List<Booking> getBookingsByOwner(Integer ownerId) {
        return bookingRepository.findByHotelOwnerId(ownerId);
    }

    public List<Booking> searchOwnerBookings(
            Integer ownerId,
            Integer bookingId,
            String customerName,
            BookingStatus status) {

        if (customerName != null && customerName.isBlank()) {
            customerName = null;
        }

        return bookingRepository.searchOwnerBookings(
                ownerId,
                bookingId,
                customerName,
                status
        );
    }


    public long getTotalBookingsByOwner(Integer ownerId) {
        return bookingRepository.countByHotelOwnerId(ownerId);
    }

    public long getBookingsByOwnerAndStatus(
            Integer ownerId,
            BookingStatus status) {

        return bookingRepository.countByHotelOwnerIdAndStatus(
                ownerId,
                status
        );
    }


    private void validateBooking(Booking booking) {

        if (booking.getCheckInDate() == null ||
                booking.getCheckOutDate() == null) {
            throw new IllegalArgumentException(
                    "Check-in and check-out dates are required."
            );
        }

        if (booking.getCheckInDate().isBefore(java.time.LocalDate.now())) {
            throw new IllegalArgumentException(
                    "Check-in date cannot be in the past."
            );
        }

        if (!booking.getCheckOutDate()
                .isAfter(booking.getCheckInDate())) {
            throw new IllegalArgumentException(
                    "Check-out date must be after check-in date."
            );
        }

        if (booking.getNumberOfGuests() == null ||
                booking.getNumberOfGuests() <= 0) {
            throw new IllegalArgumentException(
                    "Number of guests must be greater than zero."
            );
        }

        if (booking.getNumberOfGuests() > 10) {
            throw new IllegalArgumentException(
                    "Maximum 10 guests are allowed per booking."
            );
        }

        if (booking.getHotel() == null) {
            throw new IllegalArgumentException(
                    "Hotel is required for booking."
            );
        }

//        if (booking.getHotel().getStatus() !=
//                com.example.hotelmanagement.entity.HotelStatus.ACTIVE) {
//            throw new IllegalArgumentException(
//                    "Only active hotels can be booked."
//            );
//        }

    }


    @Transactional
    public boolean cancelBooking(
            Integer bookingId,
            Integer customerId,
            String cancellationReason) {

        if (cancellationReason == null || cancellationReason.isBlank()) {
            return false;
        }

        if (cancellationReason.trim().length() > 500) {
            return false;
        }

        Booking booking = bookingRepository.findById(bookingId)
                .orElse(null);

        if (booking == null) {
            return false;
        }

        if (booking.getCustomer() == null ||
                !booking.getCustomer().getId().equals(customerId)) {
            return false;
        }

        if (booking.getStatus() != BookingStatus.PENDING) {
            return false;
        }

        BookingStatus oldStatus = booking.getStatus();

        booking.setStatus(BookingStatus.CANCELLED);
        bookingRepository.save(booking);

        bookingStatusHistoryService.saveStatusHistory(
                booking,
                oldStatus,
                BookingStatus.CANCELLED,
                "CUSTOMER",
                cancellationReason.trim()
        );

        return true;
    }


    public long getTotalBookings() {
        return bookingRepository.count();
    }

    public long getBookingsByStatus(BookingStatus status) {
        return bookingRepository.countByStatus(status);
    }

    public BigDecimal getTotalRevenue() {
        return bookingRepository.getTotalRevenueByStatus(
                BookingStatus.CONFIRMED
        );
    }


    public long getMonthlyBookings(int year, int month) {
        return bookingRepository.countBookingsByMonth(year, month);
    }

    public BigDecimal getMonthlyRevenue(int year, int month) {
        return bookingRepository.getRevenueByMonth(
                BookingStatus.CONFIRMED,
                year,
                month
        );
    }


    public long getBookingsBetweenDates(
            java.time.LocalDate startDate,
            java.time.LocalDate endDate) {

        return bookingRepository.countBookingsBetweenDates(
                startDate,
                endDate
        );
    }

    public long getBookingsBetweenDatesByStatus(
            java.time.LocalDate startDate,
            java.time.LocalDate endDate,
            BookingStatus status) {

        return bookingRepository.countBookingsBetweenDatesByStatus(
                startDate,
                endDate,
                status
        );
    }

    public BigDecimal getRevenueBetweenDates(
            java.time.LocalDate startDate,
            java.time.LocalDate endDate) {

        return bookingRepository.getRevenueBetweenDates(
                startDate,
                endDate,
                BookingStatus.CONFIRMED
        );
    }


    @Transactional
    public boolean updateBookingStatus(
            Integer bookingId,
            Integer ownerId,
            BookingStatus newStatus) {

        if (newStatus == null) {
            return false;
        }

        Booking booking = bookingRepository.findByIdForUpdate(bookingId)
                .orElse(null);

        if (booking == null) {
            return false;
        }

        if (booking.getHotel() == null
                || booking.getHotel().getOwner() == null
                || !booking.getHotel().getOwner().getId().equals(ownerId)) {
            return false;
        }

        if (booking.getStatus() != BookingStatus.PENDING) {
            return false;
        }

        if (newStatus != BookingStatus.CONFIRMED
                && newStatus != BookingStatus.CANCELLED) {
            return false;
        }

        BookingStatus oldStatus = booking.getStatus();

        booking.setStatus(newStatus);
        bookingRepository.save(booking);

        bookingStatusHistoryService.saveStatusHistory(
                booking,
                oldStatus,
                newStatus,
                "HOTEL_OWNER",
                null
        );

        return true;
    }


    @Transactional
    public boolean cancelBookingByAdmin(
            Integer bookingId,
            String cancellationReason) {

        Booking booking = bookingRepository.findByIdForUpdate(bookingId)
                .orElse(null);

        if (booking == null) {
            return false;
        }

        if (booking.getStatus() == BookingStatus.CANCELLED) {
            return false;
        }

        if (cancellationReason == null || cancellationReason.isBlank()) {
            return false;
        }

        BookingStatus oldStatus = booking.getStatus();

        booking.setStatus(BookingStatus.CANCELLED);
        booking.setCancellationReason(cancellationReason.trim());

        bookingRepository.save(booking);

        bookingStatusHistoryService.saveStatusHistory(
                booking,
                oldStatus,
                BookingStatus.CANCELLED,
                "SUPER_ADMIN",
                cancellationReason.trim()
        );

        return true;
    }


}
