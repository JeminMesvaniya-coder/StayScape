package com.example.hotelmanagement.controller;

import com.example.hotelmanagement.entity.AccountStatus;
import com.example.hotelmanagement.entity.Role;
import com.example.hotelmanagement.repository.UserRepository;
import com.example.hotelmanagement.entity.Hotel;
import com.example.hotelmanagement.service.HotelService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import com.example.hotelmanagement.entity.User;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import java.time.LocalDate;
import java.time.Year;
import org.springframework.web.bind.annotation.ModelAttribute;
import com.example.hotelmanagement.service.BookingService;
import com.example.hotelmanagement.entity.BookingStatus;
import com.example.hotelmanagement.entity.Booking;
import com.example.hotelmanagement.service.BookingStatusHistoryService;
import java.util.regex.Pattern;

@Controller
public class AdminController {

    private final UserRepository userRepository;
    private final HotelService hotelService;
    private final BookingService bookingService;
    private final BookingStatusHistoryService bookingStatusHistoryService;

    public AdminController(
            UserRepository userRepository,
            HotelService hotelService,
            BookingService bookingService,
            BookingStatusHistoryService bookingStatusHistoryService) {

        this.userRepository = userRepository;
        this.hotelService = hotelService;
        this.bookingService = bookingService;
        this.bookingStatusHistoryService = bookingStatusHistoryService;
    }

    @GetMapping("/admin/login")
    public String adminLoginPage() {
        return "admin-login";
    }

    @GetMapping("/admin/dashboard")
    public String adminDashboard(Model model) {

        long totalUsers = userRepository.count();
        long totalHotelOwners =
                userRepository.countByRole(Role.HOTEL_OWNER);
        long totalCustomers =
                userRepository.countByRole(Role.CUSTOMER);
        long totalActiveUsers =
                userRepository.countByStatus(AccountStatus.ACTIVE);
        long totalBlockedUsers =
                userRepository.countByStatus(AccountStatus.BLOCKED);

        model.addAttribute("totalUsers", totalUsers);
        model.addAttribute("totalHotelOwners", totalHotelOwners);
        model.addAttribute("totalCustomers", totalCustomers);
        model.addAttribute("totalActiveUsers", totalActiveUsers);
        model.addAttribute("totalBlockedUsers", totalBlockedUsers);
        model.addAttribute(
                "pendingHotels",
                hotelService.getPendingHotels()
        );

        model.addAttribute(
                "approvedHotels",
                hotelService.getApprovedHotelsCount()
        );

        model.addAttribute(
                "rejectedHotels",
                hotelService.getRejectedHotels()
        );

        model.addAttribute(
                "totalBookings",
                bookingService.getTotalBookings()
        );

        model.addAttribute(
                "recentBookings",
                bookingService.getRecentBookings()
        );

        model.addAttribute(
                "pendingBookings",
                bookingService.getBookingsByStatus(BookingStatus.PENDING)
        );

        model.addAttribute(
                "confirmedBookings",
                bookingService.getBookingsByStatus(BookingStatus.CONFIRMED)
        );

        model.addAttribute(
                "cancelledBookings",
                bookingService.getBookingsByStatus(BookingStatus.CANCELLED)
        );

        model.addAttribute(
                "totalRevenue",
                bookingService.getTotalRevenue()
        );

        int currentYear = Year.now().getValue();
        int currentMonth = LocalDate.now().getMonthValue();

        model.addAttribute(
                "monthlyBookings",
                bookingService.getMonthlyBookings(currentYear, currentMonth)
        );

        model.addAttribute(
                "monthlyRevenue",
                bookingService.getMonthlyRevenue(currentYear, currentMonth)
        );

        model.addAttribute("currentMonth", LocalDate.now().getMonth());

        return "admin-dashboard";
    }



    @GetMapping("/admin/reports")
    public String dateWiseReports(
            @RequestParam(required = false) LocalDate startDate,
            @RequestParam(required = false) LocalDate endDate,
            Model model) {

        if (startDate == null || endDate == null) {
            return "admin-reports";
        }

        if (endDate.isBefore(startDate)) {
            model.addAttribute(
                    "error",
                    "End date must be after or equal to start date."
            );
            return "admin-reports";
        }

        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);

        model.addAttribute(
                "reportTotalBookings",
                bookingService.getBookingsBetweenDates(startDate, endDate)
        );

        model.addAttribute(
                "reportPendingBookings",
                bookingService.getBookingsBetweenDatesByStatus(
                        startDate, endDate, BookingStatus.PENDING
                )
        );

        model.addAttribute(
                "reportConfirmedBookings",
                bookingService.getBookingsBetweenDatesByStatus(
                        startDate, endDate, BookingStatus.CONFIRMED
                )
        );

        model.addAttribute(
                "reportCancelledBookings",
                bookingService.getBookingsBetweenDatesByStatus(
                        startDate, endDate, BookingStatus.CANCELLED
                )
        );

        model.addAttribute(
                "reportRevenue",
                bookingService.getRevenueBetweenDates(startDate, endDate)
        );

        return "admin-reports";
    }


    @GetMapping("/admin/bookings")
    public String manageBookings(
            @RequestParam(required = false) Integer bookingId,
            @RequestParam(required = false) String hotelName,
            @RequestParam(required = false) BookingStatus status,
            Model model) {

        List<Booking> bookings = bookingService.searchAdminBookings(
                bookingId,
                hotelName,
                status
        );

        model.addAttribute("bookings", bookings);
        model.addAttribute("bookingId", bookingId);
        model.addAttribute("hotelName", hotelName);
        model.addAttribute("status", status);

        return "admin-bookings";
    }


    @GetMapping("/admin/bookings/{id}")
    public String bookingDetails(
            @PathVariable Integer id,
            Model model) {

        Booking booking = bookingService.gteBookingById(id);

        if (booking == null) {
            return "redirect:/admin/bookings";
        }

        model.addAttribute("booking", booking);

        model.addAttribute(
                "statusHistory",
                bookingStatusHistoryService.getHistoryByBookingId(id)
        );

        return "admin-booking-details";
    }



    @GetMapping("/admin/users")
    public String manageUsers(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            Model model) {

        int pageSize = 10;

        Pageable pageable = PageRequest.of(page, pageSize);

        Page<User> userPage;

        if (search == null || search.trim().isEmpty()) {

            userPage = userRepository.findAll(pageable);

        } else {

            String keyword = search.trim();

            List<User> nameMatches =
                    userRepository.findByNameContainingIgnoreCase(keyword);

            List<User> emailMatches =
                    userRepository.findByEmailContainingIgnoreCase(keyword);

            List<User> matchedUsers = new java.util.ArrayList<>(nameMatches);

            for (User emailUser : emailMatches) {
                boolean alreadyExists = matchedUsers.stream()
                        .anyMatch(user ->
                                user.getId().equals(emailUser.getId()));

                if (!alreadyExists) {
                    matchedUsers.add(emailUser);
                }
            }

            int start = Math.min(page * pageSize, matchedUsers.size());
            int end = Math.min(start + pageSize, matchedUsers.size());

            userPage = new org.springframework.data.domain.PageImpl<>(
                    matchedUsers.subList(start, end),
                    pageable,
                    matchedUsers.size()
            );
        }

        model.addAttribute("users", userPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", userPage.getTotalPages());
        model.addAttribute("search", search);

        return "manage-users";
    }



    @GetMapping("/admin/hotel-owners/pending")
    public String pendingHotelOwners(Model model) {

        List<User> pendingOwners =
                userRepository.findByRoleAndStatus(
                        Role.HOTEL_OWNER,
                        AccountStatus.PENDING
                );

        model.addAttribute("pendingOwners", pendingOwners);

        return "pending-hotel-owners";
    }



    @PostMapping("/admin/hotel-owners/{id}/approve")
    public String approveHotelOwner(
            @PathVariable Integer id,
            RedirectAttributes redirectAttributes) {

        User owner = userRepository.findById(id).orElse(null);

        if (owner == null) {
            redirectAttributes.addFlashAttribute(
                    "error", "Hotel owner not found!");
            return "redirect:/admin/hotel-owners/pending";
        }

        if (owner.getRole() != Role.HOTEL_OWNER
                || owner.getStatus() != AccountStatus.PENDING) {

            redirectAttributes.addFlashAttribute(
                    "error", "This account is not awaiting approval!");

            return "redirect:/admin/hotel-owners/pending";
        }

        owner.setStatus(AccountStatus.ACTIVE);
        userRepository.save(owner);

        redirectAttributes.addFlashAttribute(
                "success", "Hotel owner approved successfully!");

        return "redirect:/admin/hotel-owners/pending";
    }



    @PostMapping("/admin/hotel-owners/{id}/reject")
    public String rejectHotelOwner(
            @PathVariable Integer id,
            RedirectAttributes redirectAttributes) {

        User owner = userRepository.findById(id).orElse(null);

        if (owner == null) {
            redirectAttributes.addFlashAttribute(
                    "error", "Hotel owner not found!");
            return "redirect:/admin/hotel-owners/pending";
        }

        if (owner.getRole() != Role.HOTEL_OWNER
                || owner.getStatus() != AccountStatus.PENDING) {

            redirectAttributes.addFlashAttribute(
                    "error", "This account is not awaiting approval!");

            return "redirect:/admin/hotel-owners/pending";
        }

        owner.setStatus(AccountStatus.BLOCKED);
        userRepository.save(owner);

        redirectAttributes.addFlashAttribute(
                "success", "Hotel owner rejected successfully!");

        return "redirect:/admin/hotel-owners/pending";
    }



    @GetMapping("/admin/users/{id}/edit")
    public String editUserPage(@PathVariable Integer id, Model model) {

        User user = userRepository.findById(id).orElse(null);

        if (user == null) {
            return "redirect:/admin/users";
        }

        model.addAttribute("user", user);

        return "edit-user";
    }


    @PostMapping("/admin/users/{id}/edit")
    public String updateUser(
            @PathVariable Integer id,
            @RequestParam String name,
            @RequestParam String email,
            @RequestParam Role role,
            RedirectAttributes redirectAttributes) {

        User user = userRepository.findById(id).orElse(null);
        String trimmedEmail = email.trim();

        if (trimmedEmail.isEmpty()) {

            redirectAttributes.addFlashAttribute(
                    "error", "Email cannot be empty or contain only spaces!");

            redirectAttributes.addFlashAttribute("submittedName", name);
            redirectAttributes.addFlashAttribute("submittedEmail", email);
            redirectAttributes.addFlashAttribute("submittedRole", role);

            return "redirect:/admin/users/" + id + "/edit";
        }

        if (!Pattern.matches(
                "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$",
                trimmedEmail)) {

            redirectAttributes.addFlashAttribute(
                    "error", "Please enter a valid email address!");

            redirectAttributes.addFlashAttribute("submittedName", name);
            redirectAttributes.addFlashAttribute("submittedEmail", email);
            redirectAttributes.addFlashAttribute("submittedRole", role);

            return "redirect:/admin/users/" + id + "/edit";
        }

        if (user == null) {
            redirectAttributes.addFlashAttribute(
                    "error", "User not found!");
            return "redirect:/admin/users";
        }

        if (userRepository.existsByEmail(trimmedEmail)
                && !user.getEmail().equalsIgnoreCase(trimmedEmail)) {

            redirectAttributes.addFlashAttribute(
                    "error", "This email is already registered!");

            redirectAttributes.addFlashAttribute("submittedName", name);
            redirectAttributes.addFlashAttribute("submittedEmail", email);
            redirectAttributes.addFlashAttribute("submittedRole", role);

            return "redirect:/admin/users/" + id + "/edit";
        }

        if (role == Role.SUPER_ADMIN) {
            redirectAttributes.addFlashAttribute(
                    "error", "You cannot assign the Super Admin role!");
            return "redirect:/admin/users/" + id + "/edit";
        }

        String trimmedName = name.trim();

        if (trimmedName.isEmpty()) {

            redirectAttributes.addFlashAttribute(
                    "error", "Name cannot be empty or contain only spaces!");

            redirectAttributes.addFlashAttribute(
                    "submittedName", name);

            redirectAttributes.addFlashAttribute(
                    "submittedEmail", email);

            redirectAttributes.addFlashAttribute(
                    "submittedRole", role);

            return "redirect:/admin/users/" + id + "/edit";
        }

        user.setName(trimmedName);
        user.setEmail(trimmedEmail);
        user.setRole(role);

        userRepository.save(user);

        redirectAttributes.addFlashAttribute(
                "success", "User updated successfully!");

        return "redirect:/admin/users";
    }


    @PostMapping("/admin/users/{id}/block")
    public String blockUser(@PathVariable Integer id,
                            RedirectAttributes redirectAttributes) {

        User user = userRepository.findById(id).orElse(null);

        if (user == null) {
            redirectAttributes.addFlashAttribute(
                    "error", "User not found.");
            return "redirect:/admin/users";
        }

        user.setStatus(AccountStatus.BLOCKED);
        userRepository.save(user);

        redirectAttributes.addFlashAttribute(
                "success", "User blocked successfully.");

        return "redirect:/admin/users";
    }

    @PostMapping("/admin/users/{id}/unblock")
    public String unblockUser(@PathVariable Integer id,
                              RedirectAttributes redirectAttributes) {

        User user = userRepository.findById(id).orElse(null);

        if (user == null) {
            redirectAttributes.addFlashAttribute(
                    "error", "User not found.");
            return "redirect:/admin/users";
        }

        user.setStatus(AccountStatus.ACTIVE);
        userRepository.save(user);

        redirectAttributes.addFlashAttribute(
                "success", "User unblocked successfully.");

        return "redirect:/admin/users";
    }



    // MANAGE HOTELS
    @GetMapping("/admin/hotels")
    public String manageHotels(Model model) {

        List<Hotel> hotels = hotelService.getAllHotels();

        model.addAttribute("hotels", hotels);

        return "manage-hotels";
    }


}
