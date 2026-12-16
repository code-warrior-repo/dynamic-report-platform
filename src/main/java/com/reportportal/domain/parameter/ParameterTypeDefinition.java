package com.reportportal.domain.parameter;

public record ParameterTypeDefinition(String id, String displayName, String renderer,
                                      boolean enabled, boolean builtIn) { }
