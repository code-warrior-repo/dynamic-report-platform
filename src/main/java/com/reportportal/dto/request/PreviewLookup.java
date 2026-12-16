package com.reportportal.dto.request;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import static com.reportportal.domain.Models.*;
public record PreviewLookup(Lookup lookup, Map<String,JsonNode> values) {}
