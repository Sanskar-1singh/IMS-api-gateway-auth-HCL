package com.ims.gatewayauth.auth.service;

import com.ims.gatewayauth.auth.dto.UpdateProfileRequest;
import com.ims.gatewayauth.auth.dto.EmployeeProfileResponse;
import com.ims.gatewayauth.employee.entity.Employee;
import com.ims.gatewayauth.employee.repository.EmployeeRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import jakarta.validation.Valid;
import com.ims.gatewayauth.auth.dto.UpdateProfileRequest;
@Service
public class EmployeeService {

    private final EmployeeRepository employeeRepository;

    public EmployeeService(EmployeeRepository employeeRepository) {
        this.employeeRepository = employeeRepository;
    }

    @Transactional(readOnly = true)
    public EmployeeProfileResponse getMyProfile(Long employeeId) {

        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Employee not found"));

        if (!"ACTIVE".equalsIgnoreCase(employee.getStatus())) {
            throw new AccessDeniedException("Employee account is not active");
        }

        return new EmployeeProfileResponse(
                employee.getEmployeeId(),
                employee.getEmployeeName(),
                employee.getEmail(),
                employee.getDepartment(),
                employee.getStatus(),
                employee.getRoles()
                        .stream()
                        .map(role -> role.getRoleName())
                        .collect(java.util.stream.Collectors.toSet()),
                employee.getCreatedAt()
        );
    }

    @Transactional
    public EmployeeProfileResponse updateMyProfile(
            Long employeeId,
            UpdateProfileRequest request) {

        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Employee not found"));

        if (!"ACTIVE".equalsIgnoreCase(employee.getStatus())) {
            throw new AccessDeniedException("Employee account is not active");
        }

        employee.setEmployeeName(request.employeeName().trim());
        employee.setDepartment(request.department().trim());

        Employee updatedEmployee = employeeRepository.save(employee);

        return new EmployeeProfileResponse(
                updatedEmployee.getEmployeeId(),
                updatedEmployee.getEmployeeName(),
                updatedEmployee.getEmail(),
                updatedEmployee.getDepartment(),
                updatedEmployee.getStatus(),
                updatedEmployee.getRoles()
                        .stream()
                        .map(role -> role.getRoleName())
                        .collect(java.util.stream.Collectors.toSet()),
                updatedEmployee.getCreatedAt()
        );
    }
}