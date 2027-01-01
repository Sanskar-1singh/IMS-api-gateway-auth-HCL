
package com.ims.gatewayauth.auth.service;

import com.ims.gatewayauth.auth.dto.*;
import com.ims.gatewayauth.approval.entity.AdminSignupApproval;
import com.ims.gatewayauth.approval.repository.AdminSignupApprovalRepository;
import com.ims.gatewayauth.employee.entity.Employee;
import com.ims.gatewayauth.employee.repository.EmployeeRepository;
import com.ims.gatewayauth.exception.EmailAlreadyRegisteredException;
import com.ims.gatewayauth.role.entity.Role;
import com.ims.gatewayauth.role.repository.RoleRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.Locale;
import java.security.MessageDigest;

import com.ims.gatewayauth.notification.event.AdminSignupNotificationEvent;
import org.springframework.context.ApplicationEventPublisher;

@Service
public class AuthService {

    private final EmployeeRepository employeeRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;
    private final RoleRepository roleRepository;
    private final AdminSignupApprovalRepository approvalRepository;

    @Value("${app.bootstrap.secret}")
    private String bootstrapSecret;

    @Value("${app.jwt.expiration}")
    private long expiration;

    private final ApplicationEventPublisher eventPublisher;

    public AuthService(
            EmployeeRepository employeeRepository,
            PasswordEncoder passwordEncoder,
            RoleRepository roleRepository,
            JwtEncoder jwtEncoder,
            AdminSignupApprovalRepository approvalRepository,
            ApplicationEventPublisher eventPublisher
    ) {
        this.employeeRepository = employeeRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtEncoder = jwtEncoder;
        this.roleRepository = roleRepository;
        this.approvalRepository = approvalRepository;
        this.eventPublisher = eventPublisher;
    }


    @Transactional
    public SignupResponse signup(
            SignupRequest request,
            String providedBootstrapSecret
    ) {
        String email = request.email()
                .trim()
                .toLowerCase(Locale.ROOT);

        String employeeCode = request.employeeCode()
                .trim()
                .toUpperCase(Locale.ROOT);

        String requestedRole = request.requestedRole()
                .trim()
                .toUpperCase(Locale.ROOT);

        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException(
                    "Password must not exceed 72 UTF-8 bytes"
            );
        }

        // Find an existing account using the email.
        Employee existingEmployee = employeeRepository
                .findByEmail(email)
                .orElse(null);

        // Only rejected accounts can submit a fresh signup.
        if (existingEmployee != null
                && !"REJECTED".equalsIgnoreCase(existingEmployee.getStatus())) {
            throw new EmailAlreadyRegisteredException(
                    "Email is already registered"
            );
        }

        // Check employee code uniqueness, excluding the rejected account itself.
        boolean duplicateEmployeeCode;

        if (existingEmployee == null) {
            duplicateEmployeeCode =
                    employeeRepository.existsByEmployeeCode(employeeCode);
        } else {
            duplicateEmployeeCode =
                    employeeRepository.existsByEmployeeCodeAndEmployeeIdNot(
                            employeeCode,
                            existingEmployee.getEmployeeId()
                    );
        }

        if (duplicateEmployeeCode) {
            throw new IllegalArgumentException(
                    "Employee code is already registered"
            );
        }

        // Existing rejected accounts mean this cannot be the first user.
        boolean isFirstUser = employeeRepository.count() == 0;

        if (isFirstUser && !"ADMIN".equals(requestedRole)) {
            throw new IllegalArgumentException(
                    "The first user must register as ADMIN"
            );
        }

        if (isFirstUser) {
            boolean validSecret =
                    providedBootstrapSecret != null
                            && MessageDigest.isEqual(
                            bootstrapSecret.getBytes(StandardCharsets.UTF_8),
                            providedBootstrapSecret.getBytes(StandardCharsets.UTF_8)
                    );

            if (!validSecret) {
                throw new AccessDeniedException(
                        "Invalid or missing initial ADMIN bootstrap secret"
                );
            }
        }

        Employee manager = null;

        String managerEmail = request.managerEmail();

        if (!isFirstUser) {
            if (managerEmail != null && !managerEmail.isBlank()) {
                managerEmail = managerEmail.trim()
                        .toLowerCase(Locale.ROOT);

                manager = employeeRepository.findByEmail(managerEmail)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Manager account was not found"
                                )
                        );
            } else {
                manager = employeeRepository
                        .findFirstByRoles_RoleNameAndStatusOrderByEmployeeIdAsc(
                                "ADMIN",
                                "ACTIVE"
                        )
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "Initial ADMIN account was not found"
                                )
                        );
            }

            if (!"ACTIVE".equalsIgnoreCase(manager.getStatus())) {
                throw new IllegalArgumentException(
                        "Selected manager is not active"
                );
            }
        }

        // Reuse rejected employee record, otherwise create a new one.
        Employee employee = existingEmployee != null
                ? existingEmployee
                : new Employee();

        employee.setEmployeeCode(employeeCode);
        employee.setEmployeeName(request.employeeName().trim());
        employee.setEmail(email);
        employee.setPasswordHash(
                passwordEncoder.encode(request.password())
        );
        employee.setTeamName(request.teamName().trim());
        employee.setManager(manager);
        employee.setRequestedRole(requestedRole);

        if (existingEmployee == null) {
            employee.setCreatedAt(LocalDateTime.now());
        }

        // Remove old roles before assigning the new signup role.
        employee.getRoles().clear();

        Set<String> assignedRoles;

        if ("EMPLOYEE".equals(requestedRole)) {
            Role employeeRole = roleRepository.findByRoleName("EMPLOYEE")
                    .orElseThrow(() ->
                            new IllegalStateException(
                                    "Default EMPLOYEE role is not configured"
                            )
                    );

            employee.setStatus("ACTIVE");
            employee.getRoles().add(employeeRole);

            assignedRoles = Set.of("EMPLOYEE");

        } else if (isFirstUser) {
            Role adminRole = roleRepository.findByRoleName("ADMIN")
                    .orElseThrow(() ->
                            new IllegalStateException(
                                    "Default ADMIN role is not configured"
                            )
                    );

            employee.setStatus("ACTIVE");
            employee.getRoles().add(adminRole);

            assignedRoles = Set.of("ADMIN");

        } else {
            employee.setStatus("PENDING_APPROVAL");

            assignedRoles = Set.of();
        }

        Employee savedEmployee = employeeRepository.save(employee);

        // Every new subsequent ADMIN signup gets a new approval record.
        if ("ADMIN".equals(requestedRole) && !isFirstUser) {
            AdminSignupApproval approval = new AdminSignupApproval();

            approval.setEmployee(savedEmployee);
            approval.setManager(manager);
            approval.setStatus("PENDING");
            approval.setCreatedAt(LocalDateTime.now());

            approvalRepository.save(approval);

            eventPublisher.publishEvent(
                    new AdminSignupNotificationEvent(
                            manager.getEmail(),
                            savedEmployee.getEmployeeName(),
                            savedEmployee.getEmail(),
                            savedEmployee.getTeamName()
                    )
            );
        }

        return new SignupResponse(
                savedEmployee.getEmployeeId(),
                savedEmployee.getEmployeeCode(),
                savedEmployee.getEmployeeName(),
                savedEmployee.getEmail(),
                savedEmployee.getTeamName(),
                savedEmployee.getStatus(),
                assignedRoles
        );
    }


    @Transactional(readOnly = true)
    public String login(LoginRequest request) {

        String email = request.email()
                .trim()
                .toLowerCase(Locale.ROOT);

        Employee employee = employeeRepository
                .findByEmail(email)
                .orElseThrow(() ->
                        new BadCredentialsException(
                                "Invalid email or password"
                        )
                );

        if (!passwordEncoder.matches(
                request.password(),
                employee.getPasswordHash()
        )) {
            throw new BadCredentialsException(
                    "Invalid email or password"
            );
        }

        if (!"ACTIVE".equalsIgnoreCase(employee.getStatus())) {
            throw new BadCredentialsException(
                    "Account is inactive or awaiting approval"
            );
        }

        List<String> roles = employee.getRoles()
                .stream()
                .map(Role::getRoleName)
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

        return jwtEncoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();
    }

    // Existing password-change implementation retained temporarily.
    // We will replace it with OTP-based implementation later.

    @Transactional
    public ChangePasswordResponse changePassword(
            Long employeeId,
            ChangePasswordRequest request
    ) {

        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Employee not found")
                );

        if (!"ACTIVE".equalsIgnoreCase(employee.getStatus())) {
            throw new AccessDeniedException(
                    "Employee account is not active"
            );
        }

        if (!passwordEncoder.matches(
                request.currentPassword(),
                employee.getPasswordHash()
        )) {
            throw new BadCredentialsException(
                    "Current password is incorrect"
            );
        }

        if (passwordEncoder.matches(
                request.newPassword(),
                employee.getPasswordHash()
        )) {
            throw new IllegalArgumentException(
                    "New password must be different from current password"
            );
        }

        if (request.newPassword()
                .getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException(
                    "Password cannot exceed 72 UTF-8 bytes"
            );
        }

        employee.setPasswordHash(
                passwordEncoder.encode(request.newPassword())
        );

        employeeRepository.save(employee);

        return new ChangePasswordResponse(
                "Password changed successfully"
        );
    }
}
