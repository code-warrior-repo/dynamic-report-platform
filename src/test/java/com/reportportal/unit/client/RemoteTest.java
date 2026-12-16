package com.reportportal.unit.client;

import com.reportportal.client.Remote;
import com.reportportal.domain.Models.Source;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RemoteTest {
    @Test void rejectsUnconfiguredDestinationBeforeReadingCredentials() {
        var source = new Source("a", "Source", "https://example.test/spec", "https://example.test", "BEARER", "REPORT_SOURCE_TEST", null, true);
        var client = new Remote();
        assertThrows(IllegalArgumentException.class, () -> client.request(source, "https://different.test/orders"));
        assertThrows(IllegalArgumentException.class, () -> client.request(source, "http://example.test/orders"));
        assertThrows(IllegalArgumentException.class, () -> client.request(source, "https://example.test:8443/orders"));
    }

    @Test void unauthenticatedSourceCanUseExplicitSeparateSpecificationUrl() {
        var source = new Source("a", "Source", "https://spec.test/openapi.json", "https://api.test", "NONE", null, null, true);
        var client = new Remote();
        assertDoesNotThrow(() -> client.request(source, source.specUrl()).GET().build());
        assertDoesNotThrow(() -> client.request(source, source.baseUrl()+"/orders").GET().build());
        assertThrows(IllegalArgumentException.class, () -> client.request(source, "https://spec.test/other"));
    }
}
