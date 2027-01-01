package com.ims.gatewayauth.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(

        @NotBlank
        @Size(max = 100)
        String employeeName,

        @NotBlank
        @Size(max = 100)
        String teamName

) {}