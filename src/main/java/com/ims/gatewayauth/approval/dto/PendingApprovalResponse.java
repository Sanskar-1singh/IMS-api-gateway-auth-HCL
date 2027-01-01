
package com.ims.gatewayauth.approval.dto;

import java.time.LocalDateTime;

public record PendingApprovalResponse(
        Long approvalId,
        Long employeeId,
        String employeeName,
        String email,
        String department,
        String requestedRole,
        LocalDateTime requestedAt
) {
}
