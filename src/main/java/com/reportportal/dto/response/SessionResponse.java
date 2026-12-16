package com.reportportal.dto.response;

import java.util.List;
import java.util.Set;

public record SessionResponse(String username, String displayName, List<String> roles, Set<String> permissions,
                              boolean admin, String csrf, String header, String businessZone) {
    @Override public String toString() { return "SessionResponse[username=" + username + ", csrf=<redacted>]"; }
}
