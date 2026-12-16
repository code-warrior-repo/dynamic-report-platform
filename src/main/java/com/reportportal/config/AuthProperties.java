package com.reportportal.config;
import org.springframework.boot.context.properties.ConfigurationProperties;
import java.util.*;
@ConfigurationProperties("portal.auth")
public record AuthProperties(Map<String,List<String>> roles,List<User> users) {
 public record User(String username,String displayName,String passwordHash,List<String> roles) {}
}
