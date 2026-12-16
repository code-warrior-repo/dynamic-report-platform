package com.reportportal.repository.oracle.adapter;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.reportportal.domain.PublicationModels.Store;
import com.reportportal.domain.parameter.ParameterTypeDefinition;
import com.reportportal.repository.*;
import com.reportportal.exception.ConfigurationConflictException;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

/** Domain-facing adapter. OracleDocuments owns the actual row-level database transaction. */
@Repository
@Profile("oracle")
public class OraclePortalRepository implements ReportStateRepository, ParameterDefinitionRepository, OperationalEventRepository {
    private final ObjectMapper json;
    private final OracleDocuments database;
    private String statePayload;
    private String typesPayload;
    private boolean stateLoaded;
    private boolean typesLoaded;
    private long stateRevision;

    public OraclePortalRepository(ObjectMapper json, OracleDocuments database) {
        this.json = json;
        this.database = database;
    }

    @Override
    public synchronized Store loadState() throws Exception {
        String persisted = database.state();
        Store loaded;
        if (persisted == null) {
            loaded = new Store(Map.of(), Map.of(), Map.of(), Map.of(), Map.of(), List.of(), List.of(), 0);
            persisted = json.writeValueAsString(loaded);
            database.saveState(null, persisted);
        } else {
            loaded = json.readValue(persisted, Store.class);
        }
        statePayload = persisted;
        stateRevision = loaded.version();
        stateLoaded = true;
        return loaded;
    }

    @Override
    public synchronized void saveState(Store previous, Store next) throws Exception {
        if (!stateLoaded || previous.version() != stateRevision || next.version() != stateRevision + 1) {
            throw new ConfigurationConflictException("Configuration state changed; reload before editing");
        }
        String payload = json.writeValueAsString(next);
        // Do not advance adapter or in-memory catalog state until transaction commit returns.
        database.saveState(statePayload, payload);
        statePayload = payload;
        stateRevision = next.version();
    }

    @Override
    public synchronized List<ParameterTypeDefinition> loadDefinitions() throws Exception {
        typesPayload = database.types();
        List<ParameterTypeDefinition> loaded = typesPayload == null ? List.of()
                : json.readerForListOf(ParameterTypeDefinition.class).readValue(typesPayload);
        typesLoaded = true;
        return loaded;
    }

    @Override
    public synchronized void saveDefinitions(List<ParameterTypeDefinition> definitions) throws Exception {
        if (!typesLoaded) throw new IllegalStateException("Parameter types have not been loaded");
        String payload = json.writeValueAsString(definitions);
        database.saveTypes(typesPayload, payload);
        typesPayload = payload;
    }

    @Override
    public void append(boolean execution, JsonNode event) {
        database.operationalEvent(execution, event);
    }
}
