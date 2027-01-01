
package com.ims.gatewayauth.approval.controller;

import com.ims.gatewayauth.approval.dto.ApprovalDecisionRequest;
import com.ims.gatewayauth.approval.dto.PendingApprovalResponse;
import com.ims.gatewayauth.approval.service.ApprovalService;

import jakarta.validation.Valid;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;


@RestController
@RequestMapping("/api/approvals")
@PreAuthorize("hasRole('ADMIN')")
public class ApprovalController {

    private final ApprovalService approvalService;

    public ApprovalController(ApprovalService approvalService) {
        this.approvalService = approvalService;
    }

    @GetMapping("/pending")
    public List<PendingApprovalResponse> getPendingRequests(
            @AuthenticationPrincipal Jwt jwt
    ) {

        Long managerId = Long.valueOf(jwt.getSubject());

        return approvalService.getPendingRequests(managerId);
    }

    @PutMapping("/{approvalId}/approve")
    public String approveRequest(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long approvalId,
            @Valid @RequestBody(required = false)
            ApprovalDecisionRequest request
    ) {

        Long managerId = Long.valueOf(jwt.getSubject());

        return approvalService.approveRequest(
                managerId,
                approvalId,
                request
        );
    }

    @PutMapping("/{approvalId}/reject")
    public String rejectRequest(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long approvalId,
            @Valid @RequestBody(required = false)
            ApprovalDecisionRequest request
    ) {

        Long managerId = Long.valueOf(jwt.getSubject());

        return approvalService.rejectRequest(
                managerId,
                approvalId,
                request
        );
    }
}
