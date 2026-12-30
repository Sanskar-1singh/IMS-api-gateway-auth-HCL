
package com.ims.gatewayauth.auth.controller;

import com.ims.gatewayauth.auth.dto.LoginRequest;
import com.ims.gatewayauth.auth.dto.LoginResponse;
import com.ims.gatewayauth.auth.dto.SignupRequest;
import com.ims.gatewayauth.auth.dto.SignupResponse;
import com.ims.gatewayauth.auth.service.AuthService;

import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    @Value("${app.jwt.expiration}")
    private long expiration;

    @Value("${app.cookie.secure:false}")
    private boolean secureCookie;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/signup")
    public ResponseEntity<SignupResponse> signup(
            @Valid @RequestBody SignupRequest request,
            @RequestHeader(
                    value = "X-IMS-BOOTSTRAP-KEY",
                    required = false
            ) String bootstrapSecret
    ) {
        SignupResponse response =
                authService.signup(request, bootstrapSecret);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request) {

        String token = authService.login(request);

        ResponseCookie cookie = ResponseCookie.from("IMS_AUTH", token)
                .httpOnly(true)
                .secure(secureCookie)
                .path("/")
                .maxAge(expiration)
                .sameSite("Lax")
                .build();

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(new LoginResponse("Login successful"));
    }

    @PostMapping("/logout")
    public ResponseEntity<LoginResponse> logout() {

        ResponseCookie cookie = ResponseCookie.from("IMS_AUTH", "")
                .httpOnly(true)
                .secure(secureCookie)
                .path("/")
                .maxAge(0)
                .sameSite("Lax")
                .build();

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(new LoginResponse("Logout successful"));
    }
}
