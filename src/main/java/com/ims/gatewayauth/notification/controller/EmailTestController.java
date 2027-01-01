package com.ims.gatewayauth.notification.controller;

import com.ims.gatewayauth.notification.service.EmailService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notifications")
@Profile("dev")
public class EmailTestController {

    private final EmailService emailService;

    public EmailTestController(EmailService emailService) {
        this.emailService = emailService;
    }

    @PostMapping("/test-email")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> sendTestEmail(
            @Valid @RequestBody EmailTestRequest request) {

        emailService.sendEmail(
                request.to(),
                "IMS Gmail SMTP Test",
                "Hello! Gmail SMTP integration is working successfully."
        );

        return ResponseEntity.ok("Test email sent successfully.");
    }

    public record EmailTestRequest(
            @NotBlank
            @Email
            String to
    ) {}
}