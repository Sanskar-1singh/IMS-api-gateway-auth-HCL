package com.ims.gatewayauth.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record EmployeeStatusRequest(

        @NotBlank(message = "Status is required")
        @Pattern(
                regexp = "ACTIVE|INACTIVE",
                flags = Pattern.Flag.CASE_INSENSITIVE,
                message = "Status must be ACTIVE or INACTIVE"
        )
        String status
) {}