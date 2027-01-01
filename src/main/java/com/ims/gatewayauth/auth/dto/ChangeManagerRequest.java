
package com.ims.gatewayauth.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangeManagerRequest(

        @NotBlank(message = "Manager email is required")
        @Email(message = "Please provide a valid manager email")
        @Size(max = 255, message = "Manager email cannot exceed 255 characters")
        String managerEmail

) {}
