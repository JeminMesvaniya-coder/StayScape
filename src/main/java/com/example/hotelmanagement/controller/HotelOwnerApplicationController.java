
package com.example.hotelmanagement.controller;

import com.example.hotelmanagement.entity.HotelOwnerApplication;
import com.example.hotelmanagement.entity.OwnerApplicationStatus;
import com.example.hotelmanagement.entity.Role;
import com.example.hotelmanagement.entity.User;
import com.example.hotelmanagement.repository.UserRepository;
import com.example.hotelmanagement.service.HotelOwnerApplicationService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Set;
import java.util.UUID;

@Controller
public class HotelOwnerApplicationController {

    private final UserRepository userRepository;
    private final HotelOwnerApplicationService applicationService;

    public HotelOwnerApplicationController(
            UserRepository userRepository,
            HotelOwnerApplicationService applicationService) {

        this.userRepository = userRepository;
        this.applicationService = applicationService;
    }

    @GetMapping("/owner/apply")
    public String showApplicationForm(
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        User user = getLoggedInUser(authentication);

        if (user.getRole() != Role.CUSTOMER) {
            throw new AccessDeniedException(
                    "Only customers can apply to become a hotel owner.");
        }

        if (user.isHotelOwnerApproved()) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    "You are already an approved StayScape Partner."
            );

            return "redirect:/customer/dashboard";
        }

        return "owner-application-form";
    }

    @PostMapping("/owner/apply")
    public String submitApplication(
            @RequestParam String contactNumber,
            @RequestParam String hotelName,
            @RequestParam String city,
            @RequestParam String address,
            @RequestParam(required = false) String description,
            @RequestParam BigDecimal roomPrice,
            @RequestParam Integer totalRooms,
            @RequestParam MultipartFile hotelImage,
            @RequestParam MultipartFile ownershipDocument,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        User user = getLoggedInUser(authentication);

        if (user.getRole() != Role.CUSTOMER
                || user.isHotelOwnerApproved()) {
            throw new AccessDeniedException(
                    "You are not allowed to submit this application.");
        }

        if (user.getStatus() !=
                com.example.hotelmanagement.entity.AccountStatus.ACTIVE) {
            throw new AccessDeniedException("Your account is not active.");
        }

        if (contactNumber == null
                || !contactNumber.trim().matches("[0-9+() -]{7,15}")
                || hotelName.isBlank()
                || city.isBlank()
                || address.isBlank()
                || roomPrice.compareTo(BigDecimal.ZERO) <= 0
                || totalRooms == null
                || totalRooms <= 0) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Please enter valid application details."
            );

            return "redirect:/owner/apply";
        }

        if (hotelImage.isEmpty() || ownershipDocument.isEmpty()) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    "Hotel photo and ownership document are required."
            );

            return "redirect:/owner/apply";
        }

        String imageExtension = getExtension(
                hotelImage.getOriginalFilename());

        String documentExtension = getExtension(
                ownershipDocument.getOriginalFilename());

        if (!Set.of(".jpg", ".jpeg", ".png", ".webp")
                .contains(imageExtension)
                || !Set.of(".pdf", ".jpg", ".jpeg", ".png")
                .contains(documentExtension)) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Invalid photo or document file format."
            );

            return "redirect:/owner/apply";
        }

        if (!Set.of("image/jpeg", "image/png", "image/webp")
                .contains(hotelImage.getContentType())
                || !Set.of("application/pdf", "image/jpeg",
                "image/png").contains(ownershipDocument.getContentType())) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Uploaded file content type is not allowed."
            );

            return "redirect:/owner/apply";
        }

        if (hotelImage.getSize() > 5 * 1024 * 1024
                || ownershipDocument.getSize() > 5 * 1024 * 1024) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Each uploaded file must be 5 MB or less."
            );

            return "redirect:/owner/apply";
        }

        Path imagePath = null;
        Path documentPath = null;

        try {
            String imageFileName = UUID.randomUUID() + imageExtension;
            String documentFileName = UUID.randomUUID() + documentExtension;

            Path imageDirectory = Paths.get("uploads", "hotels")
                    .toAbsolutePath().normalize();

            Path documentDirectory = Paths.get(
                            "uploads", "private-owner-documents")
                    .toAbsolutePath().normalize();

            Files.createDirectories(imageDirectory);
            Files.createDirectories(documentDirectory);

            imagePath = imageDirectory.resolve(imageFileName).normalize();
            documentPath = documentDirectory.resolve(documentFileName)
                    .normalize();

            if (!imagePath.startsWith(imageDirectory)
                    || !documentPath.startsWith(documentDirectory)) {
                throw new SecurityException("Invalid upload path.");
            }

            hotelImage.transferTo(imagePath);
            ownershipDocument.transferTo(documentPath);

            HotelOwnerApplication application =
                    new HotelOwnerApplication();

            application.setHotelName(hotelName.trim());
            application.setCity(city.trim());
            application.setAddress(address.trim());
            application.setDescription(description);
            application.setContactNumber(contactNumber.trim());
            application.setRoomPrice(roomPrice);
            application.setTotalRooms(totalRooms);

            application.setHotelImagePath(
                    "/hotel-images/" + imageFileName);

            application.setOwnershipDocumentPath(documentFileName);

            application.setStatus(OwnerApplicationStatus.PENDING);

            applicationService.submitApplication(application, user);

            redirectAttributes.addFlashAttribute(
                    "success",
                    "Your StayScape Partner application has been submitted successfully!"
            );

            return "redirect:/customer/dashboard";

        } catch (IllegalStateException exception) {

            deleteFile(imagePath);
            deleteFile(documentPath);

            redirectAttributes.addFlashAttribute(
                    "error", exception.getMessage()
            );

            return "redirect:/owner/apply";

        } catch (IOException exception) {

            deleteFile(imagePath);
            deleteFile(documentPath);

            redirectAttributes.addFlashAttribute(
                    "error",
                    "File upload failed. Please try again."
            );

            return "redirect:/owner/apply";
        }
    }

    private User getLoggedInUser(Authentication authentication) {

        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new RuntimeException("User not found"));
    }

    private String getExtension(String fileName) {

        if (fileName == null || !fileName.contains(".")) {
            return "";
        }

        return fileName.substring(fileName.lastIndexOf('.'))
                .toLowerCase(java.util.Locale.ROOT);
    }

    private void deleteFile(Path path) {

        if (path != null) {
            try {
                Files.deleteIfExists(path);
            } catch (IOException ignored) {
                // File cleanup failure does not replace the original error.
            }
        }
    }
}
