
package com.ims.gatewayauth.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SignupRequest(

        @NotBlank
        @Size(max = 100)
        String employeeName,

        @NotBlank
        @Email
        @Size(max = 255)
        String email,

        @NotBlank
        @Size(min = 8, max = 72)
        String password,

        @NotBlank
        @Size(max = 100)
        String department,

        @Email
        @Size(max = 255)
        String managerEmail,

        @NotBlank
        @Pattern(
                regexp = "EMPLOYEE|ADMIN",
                flags = Pattern.Flag.CASE_INSENSITIVE
        )
        String requestedRole

) {}
