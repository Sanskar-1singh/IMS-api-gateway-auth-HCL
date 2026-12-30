package com.ims.gatewayauth.auth.dto;

public record LoginResponse(
        String accessToken,
        String tokenType
) {
}