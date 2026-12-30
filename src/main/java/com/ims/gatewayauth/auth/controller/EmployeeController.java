package com.ims.gatewayauth.auth.controller;

import com.ims.gatewayauth.auth.dto.ChangePasswordRequest;
import com.ims.gatewayauth.auth.dto.ChangePasswordResponse;
import com.ims.gatewayauth.auth.dto.UpdateProfileRequest;
import com.ims.gatewayauth.auth.dto.EmployeeProfileResponse;
import com.ims.gatewayauth.auth.service.EmployeeService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import com.ims.gatewayauth.auth.service.AuthService;
@RestController
@RequestMapping("/api/employees")
public class EmployeeController {

    private final EmployeeService employeeService;
    private final AuthService authService;

    public EmployeeController(EmployeeService employeeService, AuthService authService) {
        this.employeeService = employeeService;
        this.authService = authService;
    }

    @GetMapping("/me")
    public EmployeeProfileResponse getMyProfile(
            @AuthenticationPrincipal Jwt jwt) {

        Long employeeId = Long.valueOf(jwt.getSubject());

        return employeeService.getMyProfile(employeeId);
    }

    @PutMapping("/me")
    public EmployeeProfileResponse updateMyProfile(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UpdateProfileRequest request) {

        Long employeeId = Long.valueOf(jwt.getSubject());

        return employeeService.updateMyProfile(employeeId, request);
    }

    @PutMapping("/me/password")
    public ChangePasswordResponse changePassword(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ChangePasswordRequest request) {

        Long employeeId = Long.valueOf(jwt.getSubject());

        return authService.changePassword(employeeId, request);
    }
}