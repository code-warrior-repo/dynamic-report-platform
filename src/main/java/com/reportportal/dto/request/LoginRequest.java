package com.reportportal.dto.request;

public record LoginRequest(String username, String password) {
    // Prevent accidental password disclosure if this DTO is logged.
    @Override public String toString() { return "LoginRequest[username=" + username + ", password=<redacted>]"; }
}
