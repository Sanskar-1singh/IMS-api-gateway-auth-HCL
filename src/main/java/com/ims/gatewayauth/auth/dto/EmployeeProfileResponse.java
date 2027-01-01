
package com.ims.gatewayauth.auth.dto;

import java.time.LocalDateTime;
import java.util.Set;

public record EmployeeProfileResponse(
        Long employeeId,
        String employeeName,
        String email,
        String department,
        String status,
        Set<String> roles,
        LocalDateTime createdAt,
        Long managerId,
        String managerName,
        String managerEmail
) {}
