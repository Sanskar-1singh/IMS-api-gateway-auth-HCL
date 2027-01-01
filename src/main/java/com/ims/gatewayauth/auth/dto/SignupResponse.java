package com.ims.gatewayauth.auth.dto;

import java.util.Set;

public record SignupResponse(
        Long employeeId,
        String employeeCode,
        String employeeName,
        String email,
        String teamName,
        String status,
        Set<String> roles
) {}