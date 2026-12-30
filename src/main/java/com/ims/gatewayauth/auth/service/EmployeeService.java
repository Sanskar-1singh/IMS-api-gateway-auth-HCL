
package com.ims.gatewayauth.auth.service;

import com.ims.gatewayauth.auth.dto.ChangeManagerRequest;
import com.ims.gatewayauth.auth.dto.EmployeeProfileResponse;
import com.ims.gatewayauth.auth.dto.UpdateProfileRequest;
import com.ims.gatewayauth.employee.entity.Employee;
import com.ims.gatewayauth.employee.repository.EmployeeRepository;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class EmployeeService {

    private final EmployeeRepository employeeRepository;

    public EmployeeService(EmployeeRepository employeeRepository) {
        this.employeeRepository = employeeRepository;
    }

    @Transactional(readOnly = true)
    public EmployeeProfileResponse getMyProfile(Long employeeId) {

        Employee employee = getEmployee(employeeId);
        validateActive(employee);

        return toProfileResponse(employee);
    }

    @Transactional
    public EmployeeProfileResponse updateMyProfile(
            Long employeeId,
            UpdateProfileRequest request
    ) {

        Employee employee = getEmployee(employeeId);
        validateActive(employee);

        employee.setEmployeeName(request.employeeName().trim());
        employee.setDepartment(request.department().trim());

        return toProfileResponse(employee);
    }

    @Transactional
    public EmployeeProfileResponse changeManager(
            Long employeeId,
            ChangeManagerRequest request
    ) {

        // 1. Fetch the authenticated employee.
        Employee employee = getEmployee(employeeId);
        validateActive(employee);

        // 2. Normalize the supplied manager email.
        String managerEmail = request.managerEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        // 3. Find the proposed manager.
        Employee newManager = employeeRepository.findByEmail(managerEmail)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Manager account was not found"
                        )
                );

        validateActive(newManager);

        // 4. Prevent an employee from managing themselves.
        if (employee.getEmployeeId().equals(newManager.getEmployeeId())) {
            throw new IllegalArgumentException(
                    "An employee cannot be their own manager"
            );
        }

        // 5. Prevent circular reporting relationships.
        validateNoCircularRelationship(employee, newManager);

        // 6. Update the manager relationship.
        employee.setManager(newManager);

        // Transaction commits the change.
        return toProfileResponse(employee);
    }

    private Employee getEmployee(Long employeeId) {

        return employeeRepository.findById(employeeId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Employee not found")
                );
    }

    private void validateActive(Employee employee) {

        if (!"ACTIVE".equalsIgnoreCase(employee.getStatus())) {
            throw new AccessDeniedException(
                    "Employee account is not active"
            );
        }
    }

    private void validateNoCircularRelationship(
            Employee employee,
            Employee proposedManager
    ) {

        Set<Long> visited = new HashSet<>();

        Employee current = proposedManager;

        while (current != null) {

            Long currentId = current.getEmployeeId();

            // Proposed manager must not be the employee
            // or one of their reporting descendants.
            if (employee.getEmployeeId().equals(currentId)) {
                throw new IllegalArgumentException(
                        "This manager change would create a circular reporting relationship"
                );
            }

            // Also detect an existing cycle in the hierarchy.
            if (!visited.add(currentId)) {
                throw new IllegalStateException(
                        "Existing circular reporting relationship detected"
                );
            }

            current = current.getManager();
        }
    }

    private EmployeeProfileResponse toProfileResponse(Employee employee) {

        Employee manager = employee.getManager();

        return new EmployeeProfileResponse(
                employee.getEmployeeId(),
                employee.getEmployeeName(),
                employee.getEmail(),
                employee.getDepartment(),
                employee.getStatus(),
                employee.getRoles()
                        .stream()
                        .map(role -> role.getRoleName())
                        .collect(Collectors.toSet()),
                employee.getCreatedAt(),
                manager != null ? manager.getEmployeeId() : null,
                manager != null ? manager.getEmployeeName() : null,
                manager != null ? manager.getEmail() : null
        );
    }
}
