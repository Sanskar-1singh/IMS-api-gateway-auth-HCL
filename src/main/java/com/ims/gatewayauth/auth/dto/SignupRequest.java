
package com.ims.gatewayauth.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SignupRequest(

        @NotBlank(message = "Employee name is required")
        @Size(max = 100, message = "Employee name cannot exceed 100 characters")
        String employeeName,

        @NotBlank(message = "Email is required")
        @Email(message = "Please provide a valid email address")
        @Size(max = 255, message = "Email cannot exceed 255 characters")
        String email,

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 72,
                message = "Password must be between 8 and 72 characters")
        String password,

        @NotBlank(message = "Department is required")
        @Size(max = 100,
                message = "Department cannot exceed 100 characters")
        String department,

        @NotBlank(message = "Manager email is required")
        @Email(message = "Please provide a valid manager email")
        @Size(max = 255, message = "Manager email cannot exceed 255 characters")
        String managerEmail,

        @NotBlank(message = "Requested role is required")
        @Pattern(
                regexp = "EMPLOYEE|ADMIN",
                flags = Pattern.Flag.CASE_INSENSITIVE,
                message = "Requested role must be EMPLOYEE or ADMIN"
        )
        String requestedRole

) {}
