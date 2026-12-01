
package com.example.hotelmanagement.controller;

import com.example.hotelmanagement.dto.ChangePasswordRequest;
import com.example.hotelmanagement.dto.ProfileUpdateRequest;
import com.example.hotelmanagement.entity.User;
import com.example.hotelmanagement.repository.UserRepository;
import com.example.hotelmanagement.service.BookingService;

import jakarta.validation.Valid;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.UUID;

@Controller
public class CustomerController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final BookingService bookingService;

    private static final long MAX_IMAGE_SIZE = 5 * 1024 * 1024;

    private static final Path CUSTOMER_IMAGE_DIRECTORY =
            Paths.get("uploads", "customer-profiles")
                    .toAbsolutePath()
                    .normalize();

    public CustomerController(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            BookingService bookingService) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.bookingService = bookingService;
    }

    @GetMapping("/customer/profile")
    public String myProfile(
            Authentication authentication,
            Model model) {

        String email = authentication.getName();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        model.addAttribute("user", user);

        return "customer/my-profile";
    }

    @GetMapping("/customer/profile/edit")
    public String editProfile(
            Authentication authentication,
            Model model) {

        String email = authentication.getName();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        model.addAttribute("user", user);

        return "customer/edit-profile";
    }

    @PostMapping("/customer/profile/update")
    public String updateProfile(
            @Valid @ModelAttribute ProfileUpdateRequest request,
            BindingResult bindingResult,
            Authentication authentication,
            RedirectAttributes redirectAttributes,
            Model model) {

        String currentEmail = authentication.getName();

        User user = userRepository.findByEmail(currentEmail)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (bindingResult.hasErrors()) {
            model.addAttribute("validationErrors", bindingResult.getAllErrors());
            model.addAttribute("user", request);
            return "customer/edit-profile";
        }

        if (userRepository.existsByEmail(request.getEmail())
                && !currentEmail.equals(request.getEmail())) {

            model.addAttribute("user", user);
            model.addAttribute("error", "Email is already registered!");
            return "customer/edit-profile";
        }

        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setMobile(request.getMobile());

        userRepository.save(user);

        redirectAttributes.addFlashAttribute(
                "success", "Profile updated successfully!");

        return "redirect:/customer/profile";
    }

    @PostMapping("/customer/profile/upload-photo")
    public String uploadProfilePhoto(
            @RequestParam("photo") MultipartFile photo,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        return uploadCustomerImage(
                photo,
                authentication,
                redirectAttributes,
                "profile"
        );
    }

    @PostMapping("/customer/profile/upload-cover")
    public String uploadCoverPhoto(
            @RequestParam("photo") MultipartFile photo,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        return uploadCustomerImage(
                photo,
                authentication,
                redirectAttributes,
                "cover"
        );
    }

    private String uploadCustomerImage(
            MultipartFile photo,
            Authentication authentication,
            RedirectAttributes redirectAttributes,
            String imageType) {

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (photo == null || photo.isEmpty()) {
            redirectAttributes.addFlashAttribute(
                    "error", "Please select an image!"
            );
            return "redirect:/customer/profile";
        }

        if (photo.getSize() > MAX_IMAGE_SIZE) {
            redirectAttributes.addFlashAttribute(
                    "error", "Image size must not exceed 5MB!"
            );
            return "redirect:/customer/profile";
        }

        String contentType = photo.getContentType();

        if (contentType == null ||
                !(contentType.equalsIgnoreCase("image/jpeg")
                        || contentType.equalsIgnoreCase("image/png")
                        || contentType.equalsIgnoreCase("image/webp"))) {

            redirectAttributes.addFlashAttribute(
                    "error", "Only JPG, PNG and WEBP images are allowed!"
            );
            return "redirect:/customer/profile";
        }

        String originalFilename = photo.getOriginalFilename();

        if (originalFilename == null || !originalFilename.contains(".")) {
            redirectAttributes.addFlashAttribute(
                    "error", "Invalid image file!"
            );
            return "redirect:/customer/profile";
        }

        String extension = originalFilename
                .substring(originalFilename.lastIndexOf("."))
                .toLowerCase(Locale.ROOT);

        if (!(extension.equals(".jpg")
                || extension.equals(".jpeg")
                || extension.equals(".png")
                || extension.equals(".webp"))) {

            redirectAttributes.addFlashAttribute(
                    "error", "Only JPG, PNG and WEBP images are allowed!"
            );
            return "redirect:/customer/profile";
        }

        try {
            Files.createDirectories(CUSTOMER_IMAGE_DIRECTORY);

            String fileName = UUID.randomUUID() + extension;

            Path destination = CUSTOMER_IMAGE_DIRECTORY
                    .resolve(fileName)
                    .normalize();

            if (!destination.startsWith(CUSTOMER_IMAGE_DIRECTORY)) {
                throw new IOException("Invalid image path");
            }

            photo.transferTo(destination);

            String oldImage;

            if (imageType.equals("profile")) {
                oldImage = user.getProfileImage();
                user.setProfileImage(fileName);
            } else {
                oldImage = user.getCoverImage();
                user.setCoverImage(fileName);
            }

            userRepository.save(user);

            deleteOldImage(oldImage);

            redirectAttributes.addFlashAttribute(
                    "success",
                    imageType.equals("profile")
                            ? "Profile photo updated successfully!"
                            : "Cover photo updated successfully!"
            );

        } catch (IOException e) {
            redirectAttributes.addFlashAttribute(
                    "error", "Unable to upload image. Please try again!"
            );
        }

        return "redirect:/customer/profile";
    }

    @PostMapping("/customer/profile/remove-photo")
    public String removeProfilePhoto(
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        return removeCustomerImage(
                authentication,
                redirectAttributes,
                "profile"
        );
    }

    @PostMapping("/customer/profile/remove-cover")
    public String removeCoverPhoto(
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        return removeCustomerImage(
                authentication,
                redirectAttributes,
                "cover"
        );
    }

    private String removeCustomerImage(
            Authentication authentication,
            RedirectAttributes redirectAttributes,
            String imageType) {

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        String oldImage;

        if (imageType.equals("profile")) {
            oldImage = user.getProfileImage();
            user.setProfileImage(null);
        } else {
            oldImage = user.getCoverImage();
            user.setCoverImage(null);
        }

        userRepository.save(user);

        deleteOldImage(oldImage);

        redirectAttributes.addFlashAttribute(
                "success",
                imageType.equals("profile")
                        ? "Profile photo removed successfully!"
                        : "Cover photo removed successfully!"
        );

        return "redirect:/customer/profile";
    }

    @GetMapping("/customer/profile/image/{type}")
    public ResponseEntity<Resource> getCustomerImage(
            @PathVariable String type,
            Authentication authentication) {

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        String fileName;

        if (type.equals("profile")) {
            fileName = user.getProfileImage();
        } else if (type.equals("cover")) {
            fileName = user.getCoverImage();
        } else {
            return ResponseEntity.notFound().build();
        }

        if (fileName == null || fileName.isBlank()) {
            return ResponseEntity.notFound().build();
        }

        Path imagePath = CUSTOMER_IMAGE_DIRECTORY
                .resolve(fileName)
                .normalize();

        if (!imagePath.startsWith(CUSTOMER_IMAGE_DIRECTORY)
                || !Files.isRegularFile(imagePath)) {

            return ResponseEntity.notFound().build();
        }

        Resource resource = new FileSystemResource(imagePath);

        MediaType mediaType;

        String extension = fileName.substring(
                fileName.lastIndexOf(".") + 1
        ).toLowerCase(Locale.ROOT);

        switch (extension) {
            case "jpg":
            case "jpeg":
                mediaType = MediaType.IMAGE_JPEG;
                break;
            case "png":
                mediaType = MediaType.IMAGE_PNG;
                break;
            case "webp":
                mediaType = MediaType.parseMediaType("image/webp");
                break;
            default:
                return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok()
                .contentType(mediaType)
                .cacheControl(CacheControl.noCache())
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline")
                .body(resource);
    }

    private void deleteOldImage(String oldImage) {

        if (oldImage == null || oldImage.isBlank()) {
            return;
        }

        try {
            Path oldImagePath = CUSTOMER_IMAGE_DIRECTORY
                    .resolve(oldImage)
                    .normalize();

            if (oldImagePath.startsWith(CUSTOMER_IMAGE_DIRECTORY)) {
                Files.deleteIfExists(oldImagePath);
            }

        } catch (IOException e) {
            System.err.println("Unable to delete old customer image: "
                    + e.getMessage());
        }
    }

    @GetMapping("/customer/change-password")
    public String changePasswordPage() {
        return "customer/change-password";
    }

    @PostMapping("/customer/change-password")
    public String changePassword(
            @Valid @ModelAttribute ChangePasswordRequest request,
            BindingResult bindingResult,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {

        String email = authentication.getName();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (bindingResult.hasErrors()) {
            model.addAttribute("validationErrors", bindingResult.getAllErrors());
            return "customer/change-password";
        }

        if (!passwordEncoder.matches(
                request.getCurrentPassword(), user.getPassword())) {

            model.addAttribute("error", "Current password is incorrect!");
            return "customer/change-password";
        }

        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            model.addAttribute(
                    "error",
                    "New password and confirm password do not match!"
            );
            return "customer/change-password";
        }

        if (request.getCurrentPassword().equals(request.getNewPassword())) {
            model.addAttribute(
                    "error",
                    "New password must be different from current password!"
            );
            return "customer/change-password";
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        redirectAttributes.addFlashAttribute(
                "success", "Password changed successfully!");

        return "redirect:/customer/profile";
    }
}
