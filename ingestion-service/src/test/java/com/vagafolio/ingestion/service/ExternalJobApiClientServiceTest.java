package com.vagafolio.ingestion.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vagafolio.ingestion.config.EncryptionService;
import com.vagafolio.ingestion.domain.entity.CachedApiSourceEntity;
import com.vagafolio.ingestion.repository.CachedApiSourceRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class ExternalJobApiClientServiceTest {

    @Mock
    private CachedApiSourceRepository repository;

    @Mock
    private RestClient restClient;

    private ExternalJobApiClientService createService() {
        return new ExternalJobApiClientService(
                repository,
                new EncryptionService("12345678901234567890123456789012"),
                restClient,
                new JobPriorityFilterService(),
                new ObjectMapper()
        );
    }

    @Test
    void shouldBlockSsrfUrls() {
        ExternalJobApiClientService service = createService();

        assertThrows(IllegalArgumentException.class, () -> service.validateUrlAgainstSsrf("http://example.com/jobs"));
        assertThrows(IllegalArgumentException.class, () -> service.validateUrlAgainstSsrf("https://localhost/jobs"));
        assertThrows(IllegalArgumentException.class, () -> service.validateUrlAgainstSsrf("https://127.0.0.1/jobs"));
        assertThrows(IllegalArgumentException.class, () -> service.validateUrlAgainstSsrf("https://10.0.0.5/jobs"));
        assertThrows(IllegalArgumentException.class, () -> service.validateUrlAgainstSsrf("https://192.168.1.10/jobs"));
        assertThrows(IllegalArgumentException.class, () -> service.validateUrlAgainstSsrf("https://169.254.169.254/latest/meta-data"));
        assertThrows(IllegalArgumentException.class, () -> service.validateUrlAgainstSsrf("https://100.64.0.1/jobs"));
        assertThrows(IllegalArgumentException.class, () -> service.validateUrlAgainstSsrf("https://user:pass@example.com/jobs"));
    }

    @Test
    void shouldIgnoreSourceWhenNotEnabledForAllUsers() {
        ExternalJobApiClientService service = createService();
        CachedApiSourceEntity disabledSource = CachedApiSourceEntity.builder()
                .id(UUID.randomUUID())
                .name("Disabled API")
                .baseUrl("https://api.example.com/jobs")
                .enabledForAllUsers(false)
                .build();

        assertTrue(service.fetchFromSource(disabledSource).isEmpty());
    }

    @Test
    void shouldDecodeAndStripHtmlFromJobDescription() {
        ExternalJobApiClientService service = createService();

        String cleaned = service.cleanDescription(
                "&amp;nbsp;Oportunidade para &lt;b&gt;estágio&lt;/b&gt; &amp;amp; benefícios."
        );

        assertEquals("Oportunidade para estágio & benefícios.", cleaned);
        assertEquals(
                "Oportunidade para estágio.",
                service.cleanDescription("&nbsp;Oportunidade para <b>estágio</b>.")
        );
    }
}
