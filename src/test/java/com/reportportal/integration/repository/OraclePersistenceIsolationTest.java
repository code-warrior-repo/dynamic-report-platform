package com.reportportal.integration.repository;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.reportportal.client.Remote;
import com.reportportal.domain.parameter.ParameterTypeDefinition;
import com.reportportal.mapper.OpenApiMapper;
import com.reportportal.repository.ReportStateRepository;
import com.reportportal.repository.ParameterDefinitionRepository;
import com.reportportal.repository.OperationalEventRepository;
import com.reportportal.repository.file.FilePortalRepository;
import com.reportportal.repository.oracle.adapter.OracleDocuments;
import com.reportportal.repository.oracle.adapter.OraclePortalRepository;
import com.reportportal.service.audit.OperationalEvents;
import com.reportportal.service.parameter.ParameterTypes;
import com.reportportal.service.report.Registry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.BeansException;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;
import java.nio.file.*;
import java.util.List;
import java.util.Map;
import static com.reportportal.domain.PublicationModels.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Exercises the real profile-selected adapter using a mocked Oracle transaction boundary. */
class OraclePersistenceIsolationTest {
    @TempDir Path temporary;

    private AnnotationConfigApplicationContext context(Path dataDirectory, boolean oracle, OracleDocuments database) {
        var context = new AnnotationConfigApplicationContext();
        context.getEnvironment().setActiveProfiles(oracle ? "oracle" : "default");
        context.getEnvironment().getPropertySources().addFirst(new MapPropertySource("test", Map.of("portal.data-dir", dataDirectory.toString())));
        context.registerBean(ObjectMapper.class, ObjectMapper::new);
        if (database != null) context.registerBean(OracleDocuments.class, () -> database);
        context.register(FilePortalRepository.class, OraclePortalRepository.class);
        return context;
    }

    @Test void oracleOperationsNeverInitializeFileStorage() throws Exception {
        Path dir = temporary.resolve("must-not-exist");
        var db = mock(OracleDocuments.class);
        try (var context = context(dir, true, db)) {
            context.refresh();
            assertTrue(context.getBeansOfType(FilePortalRepository.class).isEmpty());
            var json = context.getBean(ObjectMapper.class);
            var repository = context.getBean(ReportStateRepository.class);
            var types = new ParameterTypes(List.of(), context.getBean(ParameterDefinitionRepository.class));
            var registry = new Registry(json, repository, new OpenApiMapper(), mock(Remote.class), types, "http://localhost:8080", false);
            registry.saveGroup(new CatalogGroup("test", "Test", null, 10, true));
            types.save(new ParameterTypeDefinition("TEST_TEXT", "Test text", "TEXT", true, false), false);
            var events = new OperationalEvents(json, context.getBean(OperationalEventRepository.class));
            events.record(true,"exec","test","admin","DOWNLOAD","SUCCESS","text/csv",System.nanoTime(),0);
            events.record(false,"sync","test","admin","REFRESH","SUCCESS",null,System.nanoTime(),0);
            verify(db, times(2)).saveState(any(),anyString());
            verify(db).saveTypes(isNull(),anyString());
            verify(db).operationalEvent(eq(true),any());
            verify(db).operationalEvent(eq(false),any());
            assertFalse(Files.exists(dir));
        }
    }

    @Test void oracleWithoutAdapterFailsClosed() {
        Path dir = temporary.resolve("must-not-exist");
        try (var context = context(dir, true, null)) {
            assertThrows(BeansException.class, context::refresh);
            assertFalse(Files.exists(dir));
        }
    }

    @Test void fileProfileSelectsOnlyFileRepository() throws Exception {
        Path dir = temporary.resolve("file-mode");
        try (var context = context(dir, false, null)) {
            context.refresh();
            assertTrue(context.getBeansOfType(OraclePortalRepository.class).isEmpty());
            context.getBean(ReportStateRepository.class).loadState();
            assertTrue(Files.isDirectory(dir));
        }
    }

    @Test void failedOracleCommitDoesNotAdvanceInMemoryState() throws Exception {
        var json = new ObjectMapper();
        var db = mock(OracleDocuments.class);
        var repository = new OraclePortalRepository(json, db);
        var types = new ParameterTypes(List.of(), repository);
        var registry = new Registry(json, repository, new OpenApiMapper(), mock(Remote.class), types, "http://localhost:8080", false);
        doThrow(new IllegalStateException("database failure")).when(db).saveState(anyString(),anyString());
        assertThrows(IllegalStateException.class, () -> registry.saveGroup(new CatalogGroup("test", "Test", null, 10, true)));
        assertTrue(registry.groups().isEmpty());
        assertTrue(registry.audit().isEmpty());
    }
}
