
package com.ims.gatewayauth.approval.repository;

import com.ims.gatewayauth.approval.entity.AdminSignupApproval;
import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AdminSignupApprovalRepository
        extends JpaRepository<AdminSignupApproval, Long> {

    // Find pending requests assigned to a particular manager.
    List<AdminSignupApproval>
    findByManager_EmployeeIdAndStatusOrderByCreatedAtDesc(
            Long managerId,
            String status
    );

    // Find the latest approval request for an employee.
    Optional<AdminSignupApproval>
    findFirstByEmployee_EmployeeIdOrderByCreatedAtDesc(Long employeeId);

    // Lock approval record while manager makes a decision.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT a
            FROM AdminSignupApproval a
            WHERE a.approvalId = :approvalId
            """)
    Optional<AdminSignupApproval> findByIdForUpdate(
            @Param("approvalId") Long approvalId
    );
}
