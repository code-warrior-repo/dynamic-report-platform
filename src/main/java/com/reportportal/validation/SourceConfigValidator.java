package com.reportportal.validation;

import com.reportportal.client.Remote;
import com.reportportal.domain.Models.Source;
import java.util.List;
import java.util.Set;

/** Source allowlist and credential configuration checks. */
public final class SourceConfigValidator {
    private SourceConfigValidator() {}
    private static String origin(String url){var u=Remote.uri(url);return u.getScheme()+"://"+u.getRawAuthority();}
    public static void validate(Source s, Set<String> allowedOrigins, boolean production){
        if(s==null||s.id()==null||!s.id().matches("[A-Za-z0-9_-]{1,80}")||s.name()==null||s.name().isBlank())throw new IllegalArgumentException("Invalid source ID or name");
        if(s.specUrl()==null||s.baseUrl()==null||s.authType()==null)throw new IllegalArgumentException("Source URLs and authentication type required");
        if(!allowedOrigins.contains(origin(s.specUrl()))||!allowedOrigins.contains(origin(s.baseUrl())))throw new IllegalArgumentException("Source origin not in portal.allowed-origins");
        Remote.base(s);
        if(production&&(!s.specUrl().startsWith("https://")||!s.baseUrl().startsWith("https://")))throw new IllegalArgumentException("Production sources require HTTPS");
        if(!List.of("NONE","BASIC","BEARER","API_KEY").contains(s.authType()))throw new IllegalArgumentException("Invalid authentication type");
        if(!s.authType().equals("NONE")&&(!origin(s.specUrl()).equals(origin(s.baseUrl()))||s.credentialEnv()==null||!s.credentialEnv().matches("[A-Z][A-Z0-9_]*")))throw new IllegalArgumentException("Authenticated source requires same origin and credential environment name");
        if(production&&!s.authType().equals("NONE")&&!s.credentialEnv().startsWith("REPORT_SOURCE_"))throw new IllegalArgumentException("Production credential names must start with REPORT_SOURCE_");
        if(s.authType().equals("API_KEY")&&(s.apiKeyHeader()==null||!s.apiKeyHeader().matches("[A-Za-z0-9-]+")))throw new IllegalArgumentException("Invalid API key header");
    }
}
