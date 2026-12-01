package com.example.hotelmanagement.service;


import com.example.hotelmanagement.entity.Hotel;
import com.example.hotelmanagement.entity.HotelStatus;
import com.example.hotelmanagement.repository.HotelRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class HotelService {

    private final HotelRepository hotelRepository;

    public HotelService(HotelRepository hotelRepository) {
        this.hotelRepository = hotelRepository;
    }

    public List<Hotel> getAllHotels() {
        return hotelRepository.findAll();
    }

    public List<Hotel> getApprovedHotels() {
        return hotelRepository.findByStatus(HotelStatus.ACTIVE);
    }

    public long getPendingHotels() {
        return hotelRepository.countByStatus(HotelStatus.PENDING);
    }

    public long getApprovedHotelsCount() {
        return hotelRepository.countByStatus(HotelStatus.ACTIVE);
    }

    public long getRejectedHotels() {
        return hotelRepository.countByStatus(HotelStatus.BLOCKED);
    }

    public List<Hotel> getHotelsByOwner(Integer ownerId) {
        return hotelRepository.findByOwnerId(ownerId);
    }

    public Hotel saveHotel(Hotel hotel) {

        if (hotel.getTotalRooms() == null || hotel.getTotalRooms() <= 0) {
            hotel.setTotalRooms(1);
        }

        return hotelRepository.save(hotel);
    }

    public long getTotalHotelsByOwner(Integer ownerId) {
        return hotelRepository.countByOwnerId(ownerId);
    }

    public long getHotelsByOwnerAndStatus(
            Integer ownerId,
            com.example.hotelmanagement.entity.HotelStatus status) {

        return hotelRepository.countByOwnerIdAndStatus(
                ownerId,
                status
        );
    }

    public Hotel approveHotel(Integer hotelId) {

        Hotel hotel = hotelRepository.findById(hotelId)
                .orElseThrow(() ->
                        new RuntimeException("Hotel not found"));

        if (hotel.getStatus() != HotelStatus.PENDING) {
            throw new IllegalStateException(
                    "Only pending hotels can be approved");
        }

        hotel.setStatus(HotelStatus.ACTIVE);

        return hotelRepository.save(hotel);
    }

    public Hotel rejectHotel(Integer hotelId) {

        Hotel hotel = hotelRepository.findById(hotelId)
                .orElseThrow(() ->
                        new RuntimeException("Hotel not found"));

        if (hotel.getStatus() != HotelStatus.PENDING) {
            throw new IllegalStateException(
                    "Only pending hotels can be rejected");
        }

        hotel.setStatus(HotelStatus.BLOCKED);

        return hotelRepository.save(hotel);
    }

    public Hotel getHotelById(Integer hotelId) {
        return hotelRepository.findById(hotelId)
                .orElseThrow(() ->
                        new RuntimeException("Hotel not found"));
    }

}
