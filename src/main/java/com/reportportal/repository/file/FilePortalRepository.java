package com.reportportal.repository.file;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.reportportal.domain.Models.Source;
import com.reportportal.domain.PublicationModels.Store;
import com.reportportal.domain.parameter.ParameterTypeDefinition;
import com.reportportal.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.util.List;
import java.util.Map;

/** JSON storage is only available outside the Oracle profile. */
@Repository
@Profile("!oracle")
public class FilePortalRepository implements ReportStateRepository, ParameterDefinitionRepository, OperationalEventRepository {
    private final ObjectMapper json;
    private final Path directory;

    public FilePortalRepository(ObjectMapper json, @Value("${portal.data-dir:./data}") String directory) {
        this.json = json;
        this.directory = Path.of(directory);
    }

    @Override
    public synchronized Store loadState() throws IOException {
        Files.createDirectories(directory);
        Path file = directory.resolve("platform-state.json");
        if (Files.exists(file)) return json.readValue(file.toFile(), Store.class);
        Path seed = directory.resolve("sources.json");
        List<Source> sources = Files.exists(seed)
                ? json.readerForListOf(Source.class).readValue(seed.toFile()) : List.of();
        return new Store(Map.of(), Map.of(), Map.of(), Map.of(), Map.of(), sources, List.of(), 0);
    }

    @Override
    public synchronized void saveState(Store previous, Store next) throws IOException {
        // The application has one active state owner. Preserve the atomic replace contract.
        atomicWrite("platform-state.json", next);
    }

    @Override
    public synchronized List<ParameterTypeDefinition> loadDefinitions() throws IOException {
        Path file = directory.resolve("parameter-types.json");
        return Files.exists(file) ? json.readerForListOf(ParameterTypeDefinition.class).readValue(file.toFile()) : List.of();
    }

    @Override
    public synchronized void saveDefinitions(List<ParameterTypeDefinition> definitions) throws IOException {
        atomicWrite("parameter-types.json", definitions);
    }

    @Override
    public synchronized void append(boolean execution, JsonNode event) throws IOException {
        Files.createDirectories(directory);
        Files.writeString(directory.resolve(execution ? "execution-log.jsonl" : "sync-log.jsonl"),
                event.toString() + System.lineSeparator(), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    private void atomicWrite(String filename, Object value) throws IOException {
        Files.createDirectories(directory);
        Path temporary = Files.createTempFile(directory, "portal-", ".tmp");
        try {
            json.writerWithDefaultPrettyPrinter().writeValue(temporary.toFile(), value);
            try (var channel = FileChannel.open(temporary, StandardOpenOption.WRITE)) {
                channel.force(true);
            }
            Files.move(temporary, directory.resolve(filename), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
