package com.example.hotelmanagement.controller;

import com.example.hotelmanagement.entity.Hotel;
import com.example.hotelmanagement.entity.User;
import com.example.hotelmanagement.repository.UserRepository;
import com.example.hotelmanagement.service.HotelService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import com.example.hotelmanagement.entity.Booking;
import com.example.hotelmanagement.service.BookingService;
import com.example.hotelmanagement.entity.BookingStatus;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.math.BigDecimal;
import org.springframework.ui.Model;
import org.springframework.security.access.AccessDeniedException;
import java.util.UUID;
import com.example.hotelmanagement.entity.HotelStatus;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Controller
public class HotelController {

    private final HotelService hotelService;
    private final UserRepository userRepository;
    private final BookingService bookingService;

    public HotelController(
            HotelService hotelService,
            UserRepository userRepository,
            BookingService bookingService){

        this.hotelService = hotelService;
        this.userRepository = userRepository;
        this.bookingService = bookingService;

    }

    @GetMapping("/owner/hotels/add")
    public String showAddHotelForm() {
        return "add-hotel";
    }

    @GetMapping("/owner/hotels/edit/{id}")
    public String showEditHotelForm(
            @PathVariable Integer id,
            Authentication authentication,
            org.springframework.ui.Model model) {

        User owner = userRepository.findByEmail(
                authentication.getName()
        ).orElseThrow(() ->
                new RuntimeException("Owner not found"));

        Hotel hotel = hotelService.getHotelById(id);

        // Security check: owner can edit only their own hotel
        if (!hotel.getOwner().getId().equals(owner.getId())) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "You cannot edit another owner's hotel");
        }

        model.addAttribute("hotel", hotel);

        return "edit-hotel";
    }


    @GetMapping("/owner/dashboard")
    public String ownerDashboard(
            @RequestParam(required = false) Integer bookingId,
            @RequestParam(required = false) String customerName,
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(required = false) String uploadError,
            Authentication authentication,
            Model model) {

        User owner = userRepository.findByEmail(
                authentication.getName()
        ).orElseThrow(() ->
                new RuntimeException("Hotel owner not found"));

        if ("size".equals(uploadError)) {
            model.addAttribute(
                    "error",
                    "Image size must be 5 MB or less!"
            );
        }

        model.addAttribute(
                "hotels",
                hotelService.getHotelsByOwner(owner.getId())
        );

        model.addAttribute(
                "totalHotels",
                hotelService.getTotalHotelsByOwner(owner.getId())
        );

        model.addAttribute(
                "approvedHotels",
                hotelService.getHotelsByOwnerAndStatus(
                        owner.getId(),
                        com.example.hotelmanagement.entity.HotelStatus.ACTIVE
                )
        );

        model.addAttribute(
                "pendingHotels",
                hotelService.getHotelsByOwnerAndStatus(
                        owner.getId(),
                        com.example.hotelmanagement.entity.HotelStatus.PENDING
                )
        );

        model.addAttribute(
                "bookings",
                bookingService.searchOwnerBookings(
                        owner.getId(),
                        bookingId,
                        customerName,
                        status
                )
        );


        model.addAttribute(
                "totalBookings",
                bookingService.getTotalBookingsByOwner(owner.getId())
        );

        model.addAttribute(
                "pendingBookings",
                bookingService.getBookingsByOwnerAndStatus(
                        owner.getId(),
                        BookingStatus.PENDING
                )
        );

        model.addAttribute(
                "confirmedBookings",
                bookingService.getBookingsByOwnerAndStatus(
                        owner.getId(),
                        BookingStatus.CONFIRMED
                )
        );

        model.addAttribute(
                "cancelledBookings",
                bookingService.getBookingsByOwnerAndStatus(
                        owner.getId(),
                        BookingStatus.CANCELLED
                )
        );


        model.addAttribute("bookingId", bookingId);
        model.addAttribute("customerName", customerName);
        model.addAttribute("selectedStatus", status);

        return "owner-dashboard";
    }



    @PostMapping("/owner/hotels/add")
    public String saveHotel(
            @RequestParam String name,
            @RequestParam String city,
            @RequestParam(required = false) String address,
            @RequestParam(required = false) String description,
            @RequestParam BigDecimal roomPrice,
            @RequestParam Integer totalRooms,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        User owner = userRepository.findByEmail(
                authentication.getName()
        ).orElse(null);


        if (owner == null
                || (owner.getRole() != com.example.hotelmanagement.entity.Role.HOTEL_OWNER
                && !owner.isHotelOwnerApproved())
                || owner.getStatus() != com.example.hotelmanagement.entity.AccountStatus.ACTIVE) {


            redirectAttributes.addFlashAttribute(
                    "error", "Only active hotel owners can add hotels!"
            );

            return "redirect:/owner/hotels/add";
        }

        if (name.isBlank() || city.isBlank()
                || roomPrice.compareTo(BigDecimal.ZERO) <= 0
                || totalRooms == null
                || totalRooms <= 0) {

            redirectAttributes.addFlashAttribute(
                    "error", "Enter valid hotel details and a price greater than zero!"
            );

            return "redirect:/owner/hotels/add";
        }

        Hotel hotel = new Hotel();
        hotel.setName(name.trim());
        hotel.setCity(city.trim());
        hotel.setAddress(address);
        hotel.setDescription(description);
        hotel.setRoomPrice(roomPrice);
        hotel.setTotalRooms(totalRooms);
        hotel.setOwner(owner);

        hotelService.saveHotel(hotel);

        redirectAttributes.addFlashAttribute(
                "success", "Hotel submitted successfully for approval!"
        );

        return "redirect:/owner/hotels/add";
    }


    // APPROVE HOTEL
    @PostMapping("/admin/hotels/{id}/approve")
    public String approveHotel(
            @PathVariable Integer id,
            RedirectAttributes redirectAttributes) {

        hotelService.approveHotel(id);

        redirectAttributes.addFlashAttribute(
                "success",
                "Hotel approved successfully!"
        );

        return "redirect:/admin/hotels";
    }

    // REJECT HOTEL
    @PostMapping("/admin/hotels/{id}/reject")
    public String rejectHotel(
            @PathVariable Integer id,
            RedirectAttributes redirectAttributes) {

        hotelService.rejectHotel(id);

        redirectAttributes.addFlashAttribute(
                "success",
                "Hotel rejected successfully!"
        );

        return "redirect:/admin/hotels";
    }



    @PostMapping("/owner/hotels/edit/{id}")
    public String updateHotel(
            @PathVariable Integer id,
            @RequestParam String name,
            @RequestParam String city,
            @RequestParam(required = false) String address,
            @RequestParam(required = false) String description,
            @RequestParam BigDecimal roomPrice,
            @RequestParam Integer totalRooms,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        User owner = userRepository.findByEmail(
                authentication.getName()
        ).orElseThrow(() ->
                new RuntimeException("Owner not found"));

        Hotel hotel = hotelService.getHotelById(id);

        // Security check
        if (!hotel.getOwner().getId().equals(owner.getId())) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "You cannot edit another owner's hotel");
        }

        // Validate hotel details
        if (name.isBlank()
                || city.isBlank()
                || roomPrice.compareTo(BigDecimal.ZERO) <= 0
                || totalRooms == null
                || totalRooms <= 0) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Enter valid hotel details and a price greater than zero!"
            );

            return "redirect:/owner/hotels/edit/" + id;
        }

        hotel.setName(name.trim());
        hotel.setCity(city.trim());
        hotel.setAddress(address);
        hotel.setDescription(description);
        hotel.setRoomPrice(roomPrice);
        hotel.setTotalRooms(totalRooms);

        hotelService.saveHotel(hotel);

        redirectAttributes.addFlashAttribute(
                "success",
                "Hotel updated successfully!"
        );

        return "redirect:/owner/dashboard";
    }



    @PostMapping("/owner/hotels/{id}/image")
    public String uploadHotelImage(
            @PathVariable Integer id,
            @RequestParam("image") MultipartFile image,
            Authentication authentication,
            RedirectAttributes redirectAttributes) throws IOException {

        User owner = userRepository.findByEmail(
                authentication.getName()
        ).orElseThrow(() ->
                new RuntimeException("Owner not found"));

        Hotel hotel = hotelService.getHotelById(id);

        // Security: owner can upload images only for their own hotel
        if (!hotel.getOwner().getId().equals(owner.getId())) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "You cannot upload an image for another owner's hotel");
        }

        if (image.isEmpty()) {
            redirectAttributes.addFlashAttribute(
                    "error", "Please select an image!"
            );
            return "redirect:/owner/dashboard";
        }

        String contentType = image.getContentType();

        if (contentType == null ||
                !java.util.Set.of(
                        "image/jpeg",
                        "image/png",
                        "image/webp"
                ).contains(contentType)) {

            redirectAttributes.addFlashAttribute(
                    "error", "Only JPG, PNG, and WEBP images are allowed!"
            );
            return "redirect:/owner/dashboard";
        }

        if (image.getSize() > 5 * 1024 * 1024) {
            redirectAttributes.addFlashAttribute(
                    "error", "Image size must be 5 MB or less!"
            );
            return "redirect:/owner/dashboard";
        }

        String originalName = image.getOriginalFilename();

        String extension = "";
        if (originalName != null && originalName.lastIndexOf('.') >= 0) {
            extension = originalName.substring(
                    originalName.lastIndexOf('.')
            ).toLowerCase(java.util.Locale.ROOT);
        }

        if (!java.util.Set.of(".jpg", ".jpeg", ".png", ".webp")
                .contains(extension)) {

            redirectAttributes.addFlashAttribute(
                    "error", "Invalid image file extension!"
            );
            return "redirect:/owner/dashboard";
        }

        String fileName = UUID.randomUUID() + extension;

        Path uploadDir = Paths.get("uploads", "hotels")
                .toAbsolutePath()
                .normalize();

        Files.createDirectories(uploadDir);

        Path filePath = uploadDir.resolve(fileName).normalize();

        if (!filePath.startsWith(uploadDir)) {
            throw new SecurityException("Invalid upload path");
        }

        image.transferTo(filePath);

        hotel.setImagePath("/hotel-images/" + fileName);
        hotelService.saveHotel(hotel);

        redirectAttributes.addFlashAttribute(
                "success", "Hotel image uploaded successfully!"
        );

        return "redirect:/owner/dashboard";
    }


    @GetMapping("/customer/hotels")
    public String showApprovedHotels(
            Model model,
            Authentication authentication) {

        model.addAttribute(
                "hotels",
                hotelService.getApprovedHotels()
        );

        boolean isLoggedInCustomer = authentication != null
                && authentication.isAuthenticated()
                && authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_CUSTOMER"));

        boolean isLoggedInOwner = authentication != null
                && authentication.isAuthenticated()
                && authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_HOTEL_OWNER"));

        boolean isLoggedInAdmin = authentication != null
                && authentication.isAuthenticated()
                && authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_SUPER_ADMIN"));

        boolean isGuest = authentication == null
                || authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ANONYMOUS"));

        model.addAttribute("isLoggedInCustomer", isLoggedInCustomer);
        model.addAttribute("isLoggedInOwner", isLoggedInOwner);
        model.addAttribute("isLoggedInAdmin", isLoggedInAdmin);
        model.addAttribute("isGuest", isGuest);

        return "customer-hotels";
    }





    @GetMapping("/customer/hotels/{id}")
    public String showHotelDetails(
            @PathVariable Integer id,
            Model model,
            Authentication authentication) {

        Hotel hotel = hotelService.getHotelById(id);

        // Only active hotels can be viewed by customers and guests.
        if (hotel.getStatus() != HotelStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        boolean isLoggedInCustomer = authentication != null
                && authentication.isAuthenticated()
                && authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_CUSTOMER"));

        boolean isLoggedInOwner = authentication != null
                && authentication.isAuthenticated()
                && authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_HOTEL_OWNER"));

        boolean isLoggedInAdmin = authentication != null
                && authentication.isAuthenticated()
                && authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_SUPER_ADMIN"));

        boolean isGuest = authentication == null
                || authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ANONYMOUS"));

        model.addAttribute("hotel", hotel);
        model.addAttribute("isLoggedInCustomer", isLoggedInCustomer);
        model.addAttribute("isLoggedInOwner", isLoggedInOwner);
        model.addAttribute("isLoggedInAdmin", isLoggedInAdmin);
        model.addAttribute("isGuest", isGuest);

        return "hotel-details";
    }


}
