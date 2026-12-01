
package com.example.hotelmanagement.controller;

import com.example.hotelmanagement.service.HotelOwnerApplicationService;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.nio.file.Files;
import java.nio.file.Path;

@Controller
@RequestMapping("/admin/partner-applications")
public class AdminPartnerApplicationController {

    private final HotelOwnerApplicationService applicationService;

    public AdminPartnerApplicationController(
            HotelOwnerApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @GetMapping
    public String viewApplications(Model model) {

        model.addAttribute(
                "applications",
                applicationService.getPendingApplications()
        );

        return "partner-applications";
    }

    @GetMapping("/{id}")
    public String viewApplicationDetails(
            @PathVariable Integer id,
            Model model) {

        var application = applicationService.getApplicationById(id);

        model.addAttribute("partnerApplication", application);

        return "partner-application-details";
    }

    @PostMapping("/{id}/approve")
    public String approveApplication(
            @PathVariable Integer id,
            RedirectAttributes redirectAttributes) {

        try {
            applicationService.approveApplication(id);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Partner application approved successfully. Hotel is now pending hotel approval."
            );

        } catch (IllegalStateException | IllegalArgumentException ex) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    ex.getMessage()
            );
        }

        return "redirect:/admin/partner-applications/" + id;
    }

    @PostMapping("/{id}/reject")
    public String rejectApplication(
            @PathVariable Integer id,
            @RequestParam String adminRemark,
            RedirectAttributes redirectAttributes) {

        try {
            applicationService.rejectApplication(id, adminRemark);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Partner application rejected successfully."
            );

        } catch (IllegalStateException | IllegalArgumentException ex) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    ex.getMessage()
            );
        }

        return "redirect:/admin/partner-applications/" + id;
    }

    @GetMapping("/{id}/document")
    public ResponseEntity<Resource> downloadOwnershipDocument(
            @PathVariable Integer id) {

        var application = applicationService.getApplicationById(id);

        String documentName = application.getOwnershipDocumentPath();

        if (documentName == null || documentName.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Ownership document not found."
            );
        }

        Path uploadDirectory = Path.of(
                "uploads/private-owner-documents"
        ).toAbsolutePath().normalize();

        Path documentPath = uploadDirectory
                .resolve(documentName)
                .normalize();

        if (!documentPath.startsWith(uploadDirectory)
                || !Files.isRegularFile(documentPath)) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Ownership document not found."
            );
        }

        Resource resource = new FileSystemResource(documentPath);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" +
                                documentPath.getFileName() + "\""
                )
                .body(resource);
    }
}
