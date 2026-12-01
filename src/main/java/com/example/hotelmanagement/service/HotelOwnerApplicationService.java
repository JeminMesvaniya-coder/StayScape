package com.example.hotelmanagement.service;

import com.example.hotelmanagement.entity.Hotel;
import com.example.hotelmanagement.entity.HotelStatus;
import com.example.hotelmanagement.entity.HotelOwnerApplication;
import com.example.hotelmanagement.entity.OwnerApplicationStatus;
import com.example.hotelmanagement.entity.Role;
import com.example.hotelmanagement.entity.User;
import com.example.hotelmanagement.repository.HotelOwnerApplicationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class HotelOwnerApplicationService {

    private final HotelOwnerApplicationRepository applicationRepository;
    private final HotelService hotelService;

    public HotelOwnerApplicationService(
            HotelOwnerApplicationRepository applicationRepository,
            HotelService hotelService) {

        this.applicationRepository = applicationRepository;
        this.hotelService = hotelService;
    }

    @Transactional
    public HotelOwnerApplication submitApplication(
            HotelOwnerApplication application, User user) {

        if (user.isHotelOwnerApproved()
                || user.getRole() == Role.HOTEL_OWNER) {

            throw new IllegalStateException(
                    "You are already registered as a hotel owner.");
        }

        boolean alreadyPending =
                applicationRepository.existsByUserAndStatus(
                        user, OwnerApplicationStatus.PENDING);

        if (alreadyPending) {
            throw new IllegalStateException(
                    "You already have a pending application.");
        }

        application.setUser(user);
        application.setStatus(OwnerApplicationStatus.PENDING);
        application.setAdminRemark(null);
        application.setReviewedAt(null);

        return applicationRepository.save(application);
    }

    public HotelOwnerApplication getApplicationByUser(User user) {
        return applicationRepository
                .findFirstByUserOrderBySubmittedAtDesc(user)
                .orElse(null);
    }

    public List<HotelOwnerApplication> getPendingApplications() {
        return applicationRepository.findByStatus(
                OwnerApplicationStatus.PENDING);
    }

    public HotelOwnerApplication getApplicationById(Integer id) {
        return applicationRepository.debugFindByIdWithUser(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Partner application not found."
                ));
    }

    @Transactional
    public HotelOwnerApplication approveApplication(Integer id) {

        HotelOwnerApplication application = getApplicationById(id);

        if (application.getStatus() != OwnerApplicationStatus.PENDING) {
            throw new IllegalStateException(
                    "Only pending applications can be approved.");
        }

        User user = application.getUser();

        if (user == null) {
            throw new IllegalStateException(
                    "Applicant account could not be found.");
        }

        if (user.isHotelOwnerApproved()
                || user.getRole() == Role.HOTEL_OWNER) {

            throw new IllegalStateException(
                    "This user already has hotel owner access.");
        }

        Hotel hotel = new Hotel();

        hotel.setName(application.getHotelName());
        hotel.setCity(application.getCity());
        hotel.setAddress(application.getAddress());
        hotel.setDescription(application.getDescription());
        hotel.setImagePath(application.getHotelImagePath());
        hotel.setRoomPrice(application.getRoomPrice());
        hotel.setTotalRooms(application.getTotalRooms());
        hotel.setStatus(HotelStatus.PENDING);
        hotel.setOwner(user);

        hotelService.saveHotel(hotel);

        user.setHotelOwnerApproved(true);

        application.setStatus(OwnerApplicationStatus.APPROVED);
        application.setAdminRemark(null);
        application.setReviewedAt(LocalDateTime.now());

        return applicationRepository.save(application);
    }

    @Transactional
    public HotelOwnerApplication rejectApplication(
            Integer id, String adminRemark) {

        HotelOwnerApplication application = getApplicationById(id);

        if (application.getStatus() != OwnerApplicationStatus.PENDING) {
            throw new IllegalStateException(
                    "Only pending applications can be rejected.");
        }

        if (adminRemark == null || adminRemark.isBlank()) {
            throw new IllegalArgumentException(
                    "Rejection reason is required.");
        }

        adminRemark = adminRemark.trim();

        if (adminRemark.length() > 500) {
            throw new IllegalArgumentException(
                    "Rejection reason cannot exceed 500 characters.");
        }

        application.setStatus(OwnerApplicationStatus.REJECTED);
        application.setAdminRemark(adminRemark);
        application.setReviewedAt(LocalDateTime.now());

        return applicationRepository.save(application);
    }
}
