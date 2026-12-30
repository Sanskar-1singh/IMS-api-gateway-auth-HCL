package com.ims.gatewayauth.config;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;

import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;

public class CookieBearerTokenResolver implements BearerTokenResolver {

    private static final String COOKIE_NAME = "IMS_AUTH";

    @Override
    public String resolve(HttpServletRequest request) {

        Cookie[] cookies = request.getCookies();

        if (cookies == null) {
            return null;
        }

        String token = null;

        for (Cookie cookie : cookies) {
            if (COOKIE_NAME.equals(cookie.getName())) {

                if (token != null) {
                    throw new InvalidBearerTokenException(
                            "Multiple authentication cookies found"
                    );
                }

                token = cookie.getValue();
            }
        }

        return token;
    }
}