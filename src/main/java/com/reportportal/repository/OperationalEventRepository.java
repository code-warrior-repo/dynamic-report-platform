package com.reportportal.repository;

import com.fasterxml.jackson.databind.JsonNode;

/** Append operational records without mutating the published report cache. */
public interface OperationalEventRepository {
    void append(boolean execution, JsonNode event) throws Exception;
}
