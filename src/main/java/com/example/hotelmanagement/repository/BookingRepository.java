package com.example.hotelmanagement.repository;

import com.example.hotelmanagement.entity.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import com.example.hotelmanagement.entity.BookingStatus;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Integer> {


    List<Booking> findByCustomerId(Integer customerId);

    List<Booking> findByHotelId(Integer hotelId);

    List<Booking> findByHotelOwnerId(Integer ownerId);

    List<Booking> findAllByOrderByIdDesc();

    List<Booking> findTop5ByOrderByIdDesc();

    List<Booking> findByHotelIdAndStatusInAndCheckInDateLessThanAndCheckOutDateGreaterThan(
            Integer hotelId,
            List<com.example.hotelmanagement.entity.BookingStatus> statuses,
            java.time.LocalDate checkOutDate,
            java.time.LocalDate checkInDate
    );

    long countByHotelIdAndStatusInAndCheckInDateLessThanAndCheckOutDateGreaterThan(
            Integer hotelId,
            List<BookingStatus> statuses,
            LocalDate checkOutDate,
            LocalDate checkInDate
    );

    Optional<Booking> findByIdAndCustomerId(Integer id, Integer customerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM Booking b WHERE b.id = :id")
    Optional<Booking> findByIdForUpdate(@Param("id") Integer id);

    @Query("""
                SELECT b FROM Booking b
                WHERE b.customer.id = :customerId
                AND (:bookingId IS NULL OR b.id = :bookingId)
                AND (:hotelName IS NULL OR LOWER(b.hotel.name)
                     LIKE LOWER(CONCAT('%', :hotelName, '%')))
                AND (:status IS NULL OR b.status = :status)
                ORDER BY b.id DESC
            """)
    List<Booking> searchCustomerBookings(
            @Param("customerId") Integer customerId,
            @Param("bookingId") Integer bookingId,
            @Param("hotelName") String hotelName,
            @Param("status") BookingStatus status
    );


    @Query("""
                SELECT b FROM Booking b
                WHERE b.hotel.owner.id = :ownerId
                AND (:bookingId IS NULL OR b.id = :bookingId)
                AND (:customerName IS NULL OR LOWER(b.customer.name)
                     LIKE LOWER(CONCAT('%', :customerName, '%')))
                AND (:status IS NULL OR b.status = :status)
                ORDER BY b.id DESC
            """)
    List<Booking> searchOwnerBookings(
            @Param("ownerId") Integer ownerId,
            @Param("bookingId") Integer bookingId,
            @Param("customerName") String customerName,
            @Param("status") BookingStatus status
    );


    @Query("""
            SELECT b FROM Booking b
            WHERE (:bookingId IS NULL OR b.id = :bookingId)
            AND (:hotelName IS NULL OR LOWER(b.hotel.name)
                LIKE LOWER(CONCAT('%', :hotelName, '%')))
            AND (:status IS NULL OR b.status = :status)
            ORDER BY b.id DESC
            """)
    List<Booking> searchAdminBookings(
            @Param("bookingId") Integer bookingId,
            @Param("hotelName") String hotelName,
            @Param("status") BookingStatus status);


    long countByHotelOwnerId(Integer ownerId);

    long countByHotelOwnerIdAndStatus(
            Integer ownerId,
            BookingStatus status
    );


    long countByStatus(BookingStatus status);

    @Query("""
                SELECT COALESCE(SUM(b.totalPrice), 0)
                FROM Booking b
                WHERE b.status = :status
            """)
    BigDecimal getTotalRevenueByStatus(
            @Param("status") BookingStatus status
    );


    @Query("""
                SELECT COUNT(b)
                FROM Booking b
                WHERE YEAR(b.createdAt) = :year
                AND MONTH(b.createdAt) = :month
            """)
    long countBookingsByMonth(
            @Param("year") int year,
            @Param("month") int month
    );

    @Query("""
                SELECT COALESCE(SUM(b.totalPrice), 0)
                FROM Booking b
                WHERE b.status = :status
                AND YEAR(b.createdAt) = :year
                AND MONTH(b.createdAt) = :month
            """)
    BigDecimal getRevenueByMonth(
            @Param("status") BookingStatus status,
            @Param("year") int year,
            @Param("month") int month
    );


    @Query("""
                SELECT COUNT(b)
                FROM Booking b
                WHERE b.createdAt BETWEEN :startDate AND :endDate
            """)
    long countBookingsBetweenDates(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    @Query("""
                SELECT COUNT(b)
                FROM Booking b
                WHERE b.createdAt BETWEEN :startDate AND :endDate
                AND b.status = :status
            """)
    long countBookingsBetweenDatesByStatus(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("status") BookingStatus status
    );

    @Query("""
                SELECT COALESCE(SUM(b.totalPrice), 0)
                FROM Booking b
                WHERE b.createdAt BETWEEN :startDate AND :endDate
                AND b.status = :status
            """)
    BigDecimal getRevenueBetweenDates(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("status") BookingStatus status
    );


}
