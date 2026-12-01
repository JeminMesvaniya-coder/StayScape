package com.example.hotelmanagement.controller;


import com.example.hotelmanagement.entity.Booking;
import com.example.hotelmanagement.entity.Hotel;
import com.example.hotelmanagement.entity.User;
import com.example.hotelmanagement.repository.UserRepository;
import com.example.hotelmanagement.service.BookingService;
import com.example.hotelmanagement.service.HotelService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.security.core.Authentication;
import com.example.hotelmanagement.entity.BookingStatus;
import com.example.hotelmanagement.entity.Role;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import com.example.hotelmanagement.service.BookingStatusHistoryService;
import com.example.hotelmanagement.entity.HotelOwnerApplication;
import com.example.hotelmanagement.service.HotelOwnerApplicationService;

@Controller
public class BookingController {

    private final BookingService bookingService;
    private final HotelService hotelService;
    private final UserRepository userRepository;
    private final BookingStatusHistoryService bookingStatusHistoryService;
    private final HotelOwnerApplicationService hotelOwnerApplicationService;

    public BookingController(BookingService bookingService ,
                             HotelService hotelService ,
                             UserRepository userRepository,
                             BookingStatusHistoryService bookingStatusHistoryService,
                             HotelOwnerApplicationService hotelOwnerApplicationService){
        this.bookingService = bookingService;
        this.hotelService = hotelService;
        this.userRepository = userRepository;
        this.bookingStatusHistoryService = bookingStatusHistoryService;
        this.hotelOwnerApplicationService = hotelOwnerApplicationService;
    }


    @GetMapping("/customer/hotels/{id}/book")
    public String showBookingForm(
            @PathVariable Integer id,
            Authentication authentication,
            Model model) {

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }

        User customer = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.UNAUTHORIZED));

        // Only customers can access the booking form.
        if (customer.getRole() != Role.CUSTOMER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        Hotel hotel = hotelService.getHotelById(id);

        if (hotel.getStatus() !=
                com.example.hotelmanagement.entity.HotelStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        model.addAttribute("hotel", hotel);

        return "booking-form";
    }



    @GetMapping("/customer/dashboard")
    public String customerDashboard(
            Authentication authentication,
            Model model) {

        String email = authentication.getName();

        User customer = userRepository.findByEmail(email)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.UNAUTHORIZED));

        if (customer.getRole() !=
                com.example.hotelmanagement.entity.Role.CUSTOMER) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.FORBIDDEN);
        }

        // Get hotel owner application details
        HotelOwnerApplication ownerApplication =
                hotelOwnerApplicationService.getApplicationByUser(customer);

        model.addAttribute("ownerApplication", ownerApplication);
        model.addAttribute("hotelOwnerApproved",
                customer.isHotelOwnerApproved());

        var bookings = bookingService.getBookingsByCustomer(customer.getId());

        var recentBookings = bookings.stream()
                .sorted((b1, b2) -> b2.getId().compareTo(b1.getId()))
                .limit(5)
                .toList();

        model.addAttribute("recentBookings", recentBookings);

        var upcomingBookings = bookings.stream()
                .filter(booking ->
                        booking.getStatus() == BookingStatus.CONFIRMED)
                .filter(booking ->
                        !booking.getCheckInDate().isBefore(LocalDate.now()))
                .sorted((b1, b2) ->
                        b1.getCheckInDate().compareTo(b2.getCheckInDate()))
                .toList();

        model.addAttribute("upcomingBookings", upcomingBookings);

        model.addAttribute("customerName", customer.getName());


        long total = bookings.size();

        long pendingBookings = bookings.stream()
                .filter(booking -> booking.getStatus() == BookingStatus.PENDING)
                .count();

        long confirmedBookings = bookings.stream()
                .filter(booking -> booking.getStatus() == BookingStatus.CONFIRMED)
                .count();

        long cancelledBookings = bookings.stream()
                .filter(booking -> booking.getStatus() == BookingStatus.CANCELLED)
                .count();

// Add booking statistics to the model
        model.addAttribute("totalBookings", total);
        model.addAttribute("pendingBookings", pendingBookings);
        model.addAttribute("confirmedBookings", confirmedBookings);
        model.addAttribute("cancelledBookings", cancelledBookings);

// Calculate booking percentages
        double pendingPercentage = total == 0 ? 0 :
                (pendingBookings * 100.0) / total;

        double confirmedPercentage = total == 0 ? 0 :
                (confirmedBookings * 100.0) / total;

        double cancelledPercentage = total == 0 ? 0 :
                (cancelledBookings * 100.0) / total;

// Add percentages to the model
        model.addAttribute("pendingPercentage", pendingPercentage);
        model.addAttribute("confirmedPercentage", confirmedPercentage);
        model.addAttribute("cancelledPercentage", cancelledPercentage);


        return "customer-dashboard";
    }



    @GetMapping("/customer/bookings")
    public String myBookings(
            @RequestParam(required = false) Integer bookingId,
            @RequestParam(required = false) String hotelName,
            @RequestParam(required = false) BookingStatus status,
            Authentication authentication,
            Model model) {

        String email = authentication.getName();

        User customer = userRepository.findByEmail(email)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.UNAUTHORIZED));

        if (customer.getRole() != Role.CUSTOMER) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.FORBIDDEN);
        }

        model.addAttribute(
                "bookings",
                bookingService.searchCustomerBookings(
                        customer.getId(),
                        bookingId,
                        hotelName,
                        status
                )
        );

        model.addAttribute("bookingId", bookingId);
        model.addAttribute("hotelName", hotelName);
        model.addAttribute("selectedStatus", status);

        return "my-bookings";
    }


    @GetMapping("/customer/bookings/{id}")
    public String bookingDetails(
            @PathVariable Integer id,
            Authentication authentication,
            Model model) {

        String email = authentication.getName();

        User customer = userRepository.findByEmail(email)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.UNAUTHORIZED));

        if (customer.getRole() != Role.CUSTOMER) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.FORBIDDEN);
        }

        Booking booking = bookingService.getBookingByIdAndCustomerId(
                id,
                customer.getId()
        );

        if (booking == null) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.NOT_FOUND);
        }

        model.addAttribute("booking", booking);
        model.addAttribute(
                "bookingHistory",
                bookingStatusHistoryService.getHistoryByBookingId(id)
        );

        return "booking-details";
    }


    @GetMapping("/owner/bookings/{id}")
    public String ownerBookingDetails(
            @PathVariable Integer id,
            Authentication authentication,
            Model model) {

        User owner = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.UNAUTHORIZED));

        if (owner.getRole() != Role.HOTEL_OWNER
                && !owner.isHotelOwnerApproved()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        Booking booking = bookingService.getBookingByIdAndOwnerId(
                id,
                owner.getId()
        );

        if (booking == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        model.addAttribute("booking", booking);

        return "owner-booking-details";
    }


    @PostMapping("/customer/bookings/{id}/cancel")
    public String cancelCustomerBooking(
            @PathVariable Integer id,
            @RequestParam String cancellationReason,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        String email = authentication.getName();

        User customer = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.UNAUTHORIZED));

        if (customer.getRole() != Role.CUSTOMER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        boolean cancelled = bookingService.cancelBooking(
                id,
                customer.getId(),
                cancellationReason
        );

        if (!cancelled) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Booking could not be cancelled. Please enter a valid reason."
            );
        }

        redirectAttributes.addFlashAttribute(
                "success",
                "Booking cancelled successfully!"
        );

        return "redirect:/customer/bookings";
    }



    @PostMapping("/customer/hotels/{id}/book")
    public String submitBooking(
            @PathVariable Integer id,
            @org.springframework.web.bind.annotation.RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate checkInDate,
            @org.springframework.web.bind.annotation.RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate checkOutDate,
            @org.springframework.web.bind.annotation.RequestParam
            Integer numberOfGuests,
            org.springframework.ui.Model model,
            Authentication authentication) {

        Hotel hotel = hotelService.getHotelById(id);

        if (hotel == null ||
                hotel.getStatus() !=
                        com.example.hotelmanagement.entity.HotelStatus.ACTIVE) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.NOT_FOUND
            );
        }

        String email = authentication.getName();

        User customer = userRepository.findByEmail(email)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.UNAUTHORIZED
                ));

//        System.out.println("Logged-in email: " + email);
//        System.out.println("Customer role: " + customer.getRole());

        Booking booking = new Booking();
        booking.setHotel(hotel);
        booking.setCheckInDate(checkInDate);
        booking.setCheckOutDate(checkOutDate);
        booking.setNumberOfGuests(numberOfGuests);

//        System.out.println("Logged-in email: " + email);
//        System.out.println("Customer role: " + customer.getRole());

        if (customer.getRole() !=
                com.example.hotelmanagement.entity.Role.CUSTOMER) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.FORBIDDEN
            );
        }


        booking.setCustomer(customer);

        try {
            Booking savedBooking = bookingService.saveBooking(booking);

            return "redirect:/customer/bookings/confirmation/"
                    + savedBooking.getId();
        }  catch (IllegalArgumentException e) {
        throw new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.BAD_REQUEST,
                e.getMessage()
        );
    }


    }



    @GetMapping("/customer/bookings/confirmation/{id}")
    public String bookingConfirmation(
            @PathVariable Integer id,
            Authentication authentication,
            Model model) {

        String email = authentication.getName();

        User customer = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new org.springframework.web.server.ResponseStatusException(
                                org.springframework.http.HttpStatus.UNAUTHORIZED));

        if (customer.getRole() !=
                com.example.hotelmanagement.entity.Role.CUSTOMER) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.FORBIDDEN);
        }

        Booking booking = bookingService.gteBookingById(id);

        if (booking == null ||
                booking.getCustomer() == null ||
                !booking.getCustomer().getId().equals(customer.getId())) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.NOT_FOUND);
        }

        model.addAttribute("booking", booking);

        return "booking-confirmation";
    }


    @PostMapping("/owner/bookings/{id}/status")
    public String updateOwnerBookingStatus(
            @PathVariable Integer id,
            @RequestParam BookingStatus status,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        String email = authentication.getName();

        User owner = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new org.springframework.web.server.ResponseStatusException(
                                org.springframework.http.HttpStatus.UNAUTHORIZED));

        if (owner.getRole() != Role.HOTEL_OWNER
                && !owner.isHotelOwnerApproved()) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.FORBIDDEN);
        }

        if (status != BookingStatus.CONFIRMED
                && status != BookingStatus.CANCELLED) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST);
        }

        boolean updated = bookingService.updateBookingStatus(
                id,
                owner.getId(),
                status
        );

        if (!updated) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    "Booking status could not be updated."
            );

            return "redirect:/owner/dashboard";
        }

        if (status == BookingStatus.CONFIRMED) {
            redirectAttributes.addFlashAttribute(
                    "success",
                    "Booking confirmed successfully."
            );
        } else {
            redirectAttributes.addFlashAttribute(
                    "success",
                    "Booking cancelled successfully."
            );
        }

        return "redirect:/owner/dashboard";
    }


    @PostMapping("/admin/bookings/{id}/cancel")
    public String cancelBookingByAdmin(
            @PathVariable Integer id,
            @RequestParam String cancellationReason,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        User admin = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.UNAUTHORIZED));

        if (admin.getRole() != Role.SUPER_ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        boolean cancelled = bookingService.cancelBookingByAdmin(
                id,
                cancellationReason
        );

        if (!cancelled) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    "Booking could not be cancelled. Please enter a valid reason."
            );
        } else {
            redirectAttributes.addFlashAttribute(
                    "success",
                    "Booking cancelled successfully."
            );
        }

        return "redirect:/admin/bookings/" + id;
    }


    @GetMapping("/customer/hotels/{id}/availability")
    @ResponseBody
    public int getAvailableRooms(
            @PathVariable Integer id,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate checkInDate,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate checkOutDate) {

        return bookingService.getAvailableRooms(
                id,
                checkInDate,
                checkOutDate
        );
    }


}
