
package com.ims.gatewayauth.approval.service;

import com.ims.gatewayauth.approval.dto.ApprovalDecisionRequest;
import com.ims.gatewayauth.approval.dto.PendingApprovalResponse;
import com.ims.gatewayauth.approval.entity.AdminSignupApproval;
import com.ims.gatewayauth.approval.repository.AdminSignupApprovalRepository;
import com.ims.gatewayauth.employee.entity.Employee;
import com.ims.gatewayauth.employee.repository.EmployeeRepository;
import com.ims.gatewayauth.role.entity.Role;
import com.ims.gatewayauth.role.repository.RoleRepository;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ApprovalService {

    private final AdminSignupApprovalRepository approvalRepository;
    private final EmployeeRepository employeeRepository;
    private final RoleRepository roleRepository;

    public ApprovalService(
            AdminSignupApprovalRepository approvalRepository,
            EmployeeRepository employeeRepository,
            RoleRepository roleRepository
    ) {
        this.approvalRepository = approvalRepository;
        this.employeeRepository = employeeRepository;
        this.roleRepository = roleRepository;
    }

    @Transactional(readOnly = true)
    public List<PendingApprovalResponse> getPendingRequests(Long managerId) {

        return approvalRepository
                .findByManager_EmployeeIdAndStatusOrderByCreatedAtDesc(
                        managerId,
                        "PENDING"
                )
                .stream()
                .map(approval -> new PendingApprovalResponse(
                        approval.getApprovalId(),
                        approval.getEmployee().getEmployeeId(),
                        approval.getEmployee().getEmployeeName(),
                        approval.getEmployee().getEmail(),
                        approval.getEmployee().getTeamName(),
                        approval.getEmployee().getRequestedRole(),
                        approval.getCreatedAt()
                ))
                .toList();
    }

    @Transactional
    public String approveRequest(
            Long managerId,
            Long approvalId,
            ApprovalDecisionRequest request
    ) {

        AdminSignupApproval approval = approvalRepository
                .findByIdForUpdate(approvalId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Approval request not found"
                        )
                );

        verifyManagerAndPendingStatus(approval, managerId);

        Employee employee = approval.getEmployee();

        if (!"PENDING_APPROVAL".equalsIgnoreCase(employee.getStatus())) {
            throw new IllegalStateException(
                    "Employee is not awaiting approval"
            );
        }

        Role adminRole = roleRepository.findByRoleName("ADMIN")
                .orElseThrow(() ->
                        new IllegalStateException(
                                "ADMIN role is not configured"
                        )
                );

        employee.getRoles().add(adminRole);
        employee.setStatus("ACTIVE");

        approval.setStatus("APPROVED");
        approval.setComments(
                request == null ? null : request.comments()
        );
        approval.setDecidedAt(LocalDateTime.now());

        employeeRepository.save(employee);
        approvalRepository.save(approval);

        return "ADMIN access approved successfully";
    }

    @Transactional
    public String rejectRequest(
            Long managerId,
            Long approvalId,
            ApprovalDecisionRequest request
    ) {

        AdminSignupApproval approval = approvalRepository
                .findByIdForUpdate(approvalId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Approval request not found"
                        )
                );

        verifyManagerAndPendingStatus(approval, managerId);

        Employee employee = approval.getEmployee();

        if (!"PENDING_APPROVAL".equalsIgnoreCase(employee.getStatus())) {
            throw new IllegalStateException(
                    "Employee is not awaiting approval"
            );
        }

        employee.setStatus("REJECTED");

        approval.setStatus("REJECTED");
        approval.setComments(
                request == null ? null : request.comments()
        );
        approval.setDecidedAt(LocalDateTime.now());

        employeeRepository.save(employee);
        approvalRepository.save(approval);

        return "ADMIN access request rejected successfully";
    }

    private void verifyManagerAndPendingStatus(
            AdminSignupApproval approval,
            Long managerId
    ) {

        if (!approval.getManager().getEmployeeId().equals(managerId)) {
            throw new AccessDeniedException(
                    "You are not authorized to decide this request"
            );
        }

        if (!"PENDING".equalsIgnoreCase(approval.getStatus())) {
            throw new IllegalStateException(
                    "This approval request has already been decided"
            );
        }
    }
}
