package com.reportportal.repository;

import com.reportportal.domain.parameter.ParameterTypeDefinition;
import java.util.List;

/** Persists parameter renderer definitions separately from report publication state. */
public interface ParameterDefinitionRepository {
    List<ParameterTypeDefinition> loadDefinitions() throws Exception;
    void saveDefinitions(List<ParameterTypeDefinition> definitions) throws Exception;
}
