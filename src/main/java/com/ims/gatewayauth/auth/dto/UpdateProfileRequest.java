package com.ims.gatewayauth.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(

        @NotBlank(message = "Employee name is required")
        @Size(max = 100, message = "Employee name cannot exceed 100 characters")
        String employeeName,

        @NotBlank(message = "Department is required")
        @Size(max = 100, message = "Department cannot exceed 100 characters")
        String department
) {}