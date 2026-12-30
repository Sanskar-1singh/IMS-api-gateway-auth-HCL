package com.ims.gatewayauth.auth.dto;

import java.util.Set;

public record SignupResponse(
        Long employeeId,
        String employeeName,
        String email,
        String department,
        String status,
        Set<String> roles
) {}