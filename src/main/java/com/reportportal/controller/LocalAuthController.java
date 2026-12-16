package com.reportportal.controller;

import com.reportportal.auth.LocalAuth;
import com.reportportal.dto.request.LoginRequest;
import com.reportportal.dto.response.SessionResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
public class LocalAuthController {
    private final LocalAuth auth;
    private final String zone;

    public LocalAuthController(LocalAuth auth, @Value("${portal.business-zone:America/New_York}") String zone) {
        this.auth = auth;
        this.zone = zone;
    }

    @GetMapping("/api/auth/csrf")
    Map<String, String> csrf(HttpServletRequest request) {
        return Map.of("csrf", LocalAuth.csrf(request.getSession()), "header", "X-CSRF-TOKEN");
    }

    @PostMapping("/api/auth/login")
    ResponseEntity<?> login(@RequestBody LoginRequest credentials, HttpServletRequest request) {
        if (credentials == null) return ResponseEntity.badRequest().body(Map.of("error", "Credentials required"));
        if (!auth.allowed(request.getRemoteAddr())) {
            return ResponseEntity.status(429).body(Map.of("error", "Too many attempts; try again later"));
        }
        var user = auth.authenticate(credentials.username(), credentials.password());
        if (user == null) return ResponseEntity.status(401).body(Map.of("error", "Invalid username or password"));
        request.changeSessionId();
        var session = request.getSession(true);
        session.removeAttribute(LocalAuth.CSRF);
        session.setAttribute(LocalAuth.USER, user);
        return ResponseEntity.ok(session(request));
    }

    @GetMapping({"/api/session", "/api/auth/me"})
    SessionResponse session(HttpServletRequest request) {
        var user = LocalAuth.identity(request);
        return new SessionResponse(user.username(), user.displayName(), user.roles(), user.permissions(),
                user.permissions().contains("REPORT_MANAGE"), LocalAuth.csrf(request.getSession()), "X-CSRF-TOKEN", zone);
    }

    @PostMapping("/api/auth/logout")
    void logout(HttpServletRequest request) {
        var session = request.getSession(false);
        if (session != null) session.invalidate();
    }
}
