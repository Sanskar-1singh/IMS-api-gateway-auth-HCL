
package com.ims.gatewayauth.auth.service;

import com.ims.gatewayauth.auth.dto.*;
import com.ims.gatewayauth.employee.entity.Employee;
import com.ims.gatewayauth.employee.repository.EmployeeRepository;

import com.ims.gatewayauth.exception.EmailAlreadyRegisteredException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ims.gatewayauth.role.entity.Role;
import com.ims.gatewayauth.role.repository.RoleRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.nio.charset.StandardCharsets;
import java.util.Set;

import java.time.Instant;
import java.util.List;

@Service
public class AuthService {

    private final EmployeeRepository employeeRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;
    private final RoleRepository roleRepository;
    @Value("${app.jwt.expiration}")
    private long expiration;

    public AuthService(
            EmployeeRepository employeeRepository,
            PasswordEncoder passwordEncoder,
            RoleRepository roleRepository,
            JwtEncoder jwtEncoder
    ) {
        this.employeeRepository = employeeRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtEncoder = jwtEncoder;
        this.roleRepository = roleRepository;
    }

    @Transactional
    public SignupResponse signup(SignupRequest request) {

        String email = request.email().trim().toLowerCase();

        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException(
                    "Password must not exceed 72 UTF-8 bytes"
            );
        }

        if (employeeRepository.existsByEmail(email)) {
            throw new EmailAlreadyRegisteredException(
                    "Email is already registered"
            );
        }

        Role employeeRole = roleRepository.findByRoleName("EMPLOYEE")
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Default EMPLOYEE role is not configured"
                        )
                );

        Employee employee = new Employee();

        employee.setEmployeeName(request.employeeName().trim());
        employee.setEmail(email);
        employee.setPasswordHash(passwordEncoder.encode(request.password()));
        employee.setDepartment(request.department().trim());
        employee.setStatus("ACTIVE");
        employee.setCreatedAt(LocalDateTime.now());

        employee.getRoles().add(employeeRole);

        Employee savedEmployee = employeeRepository.save(employee);

        Set<String> roles = savedEmployee.getRoles()
                .stream()
                .map(Role::getRoleName)
                .collect(java.util.stream.Collectors.toSet());

        return new SignupResponse(
                savedEmployee.getEmployeeId(),
                savedEmployee.getEmployeeName(),
                savedEmployee.getEmail(),
                savedEmployee.getDepartment(),
                savedEmployee.getStatus(),
                roles
        );
    }


    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {

        Employee employee = employeeRepository
                .findByEmail(request.email())
                .orElseThrow(() ->
                        new BadCredentialsException("Invalid email or password")
                );

        if (!passwordEncoder.matches(
                request.password(),
                employee.getPasswordHash()
        )) {
            throw new BadCredentialsException("Invalid email or password");
        }

        if (!"ACTIVE".equalsIgnoreCase(employee.getStatus())) {
            throw new BadCredentialsException("Account is inactive");
        }

        List<String> roles = employee.getRoles()
                .stream()
                .map(role -> role.getRoleName())
                .toList();

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("ims-auth-service")
                .subject(employee.getEmployeeId().toString())
                .issuedAt(now)
                .expiresAt(now.plusSeconds(expiration))
                .claim("email", employee.getEmail())
                .claim("roles", roles)
                .build();

        JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256)
                .keyId("ims-auth-key")
                .build();

        String token = jwtEncoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();

        return new LoginResponse(token, "Bearer");
    }

    @Transactional
    public ChangePasswordResponse changePassword(
            Long employeeId,
            ChangePasswordRequest request) {

        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Employee not found"));

        if (!"ACTIVE".equalsIgnoreCase(employee.getStatus())) {
            throw new AccessDeniedException("Employee account is not active");
        }

        if (!passwordEncoder.matches(
                request.currentPassword(),
                employee.getPasswordHash())) {
            throw new BadCredentialsException("Current password is incorrect");
        }

        if (passwordEncoder.matches(
                request.newPassword(),
                employee.getPasswordHash())) {
            throw new IllegalArgumentException(
                    "New password must be different from current password");
        }

        if (request.newPassword()
                .getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException(
                    "Password cannot exceed 72 UTF-8 bytes");
        }

        employee.setPasswordHash(
                passwordEncoder.encode(request.newPassword()));

        employeeRepository.save(employee);

        return new ChangePasswordResponse("Password changed successfully");
    }
}
