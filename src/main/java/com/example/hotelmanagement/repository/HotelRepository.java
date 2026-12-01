package com.example.hotelmanagement.repository;

import com.example.hotelmanagement.entity.Hotel;
import com.example.hotelmanagement.entity.HotelStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import java.util.List;

public interface HotelRepository  extends JpaRepository<Hotel , Integer> {

    List<Hotel> findByOwnerId(Integer ownerId);

    long countByOwnerId(Integer ownerId);

    long countByOwnerIdAndStatus(
            Integer ownerId,
            HotelStatus status
    );

    List<Hotel> findByStatus(HotelStatus status);

    long countByStatus(HotelStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT h FROM Hotel h WHERE h.id = :hotelId")
    Optional<Hotel> findByIdForUpdate(@Param("hotelId") Integer hotelId);

}
