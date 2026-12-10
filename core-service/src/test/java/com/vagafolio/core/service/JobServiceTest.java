package com.vagafolio.core.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.vagafolio.core.domain.entity.JobMatchEntity;
import com.vagafolio.core.domain.entity.JobOpportunityEntity;
import com.vagafolio.core.domain.enums.UserRole;
import com.vagafolio.core.dto.job.JobCardResponse;
import com.vagafolio.core.dto.job.JobDetailResponse;
import com.vagafolio.core.exception.ResourceNotFoundException;
import com.vagafolio.core.repository.JobMatchRepository;
import com.vagafolio.core.repository.JobOpportunityRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JobServiceTest {

    private static final UUID USER_ID = UUID.randomUUID();
    private static final UUID JOB_ID = UUID.randomUUID();

    @Mock
    private JobOpportunityRepository jobOpportunityRepository;
    @Mock
    private JobMatchRepository jobMatchRepository;

    private ObjectMapper objectMapper;
    private JobService jobService;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        jobService = new JobService(jobOpportunityRepository, jobMatchRepository, objectMapper);
    }

    @Test
    void userResponsesDoNotSerializeAdminMetadata() throws Exception {
        JobOpportunityEntity job = jobWithAttributes(
                "{\"region\":\"São Paulo\",\"api_key\":\"private\",\"accessToken\":\"private\"}");
        when(jobOpportunityRepository.findVisibleJobById(JOB_ID, USER_ID)).thenReturn(Optional.of(job));
        when(jobOpportunityRepository.findVisibleForUser(USER_ID)).thenReturn(List.of(job));
        when(jobMatchRepository.findByUserIdAndJobId(USER_ID, JOB_ID)).thenReturn(Optional.empty());
        when(jobMatchRepository.findByUserId(USER_ID)).thenReturn(List.of());

        JobDetailResponse detail = jobService.getJob(USER_ID, JOB_ID, UserRole.USER);
        JsonNode detailJson = objectMapper.readTree(objectMapper.writeValueAsString(detail));
        assertFalse(detailJson.has("externalId"));
        assertFalse(detailJson.has("attributes"));
        assertFalse(detailJson.has("adminMetadata"));
        assertTrue(detailJson.has("score"));
        assertFalse(detailJson.has("matchScore"));

        JobCardResponse card = jobService.listJobs(USER_ID, null, null, null, null).get(0);
        JsonNode cardJson = objectMapper.readTree(objectMapper.writeValueAsString(card));
        assertFalse(cardJson.has("externalId"));
        assertFalse(cardJson.has("attributes"));
        assertFalse(cardJson.has("adminMetadata"));
    }

    @Test
    void adminDetailIncludesExternalIdAndSanitizedAttributes() throws Exception {
        JobOpportunityEntity job = jobWithAttributes(
                "{\"region\":\"São Paulo\",\"api_key\":\"private\",\"Access-Token\":\"private\","
                        + "\"privateKey\":\"private\",\"access_key\":\"private\","
                        + "\"password\":\"private\",\"client_secret\":\"private\","
                        + "\"session_tokens\":\"private\",\"credential\":\"private\","
                        + "\"schedule\":\"Full time\"}");
        when(jobOpportunityRepository.findVisibleJobById(JOB_ID, USER_ID)).thenReturn(Optional.of(job));
        when(jobMatchRepository.findByUserIdAndJobId(USER_ID, JOB_ID)).thenReturn(Optional.empty());

        JobDetailResponse detail = jobService.getJob(USER_ID, JOB_ID, UserRole.ADMIN);
        JsonNode detailJson = objectMapper.readTree(objectMapper.writeValueAsString(detail));
        JsonNode metadata = detailJson.path("adminMetadata");

        assertTrue(metadata.isObject());
        assertEquals("external-123", metadata.path("externalId").asText());
        JsonNode attributes = metadata.path("attributes");
        assertAll("key attributes must be excluded",
                () -> assertFalse(attributes.has("privateKey")),
                () -> assertFalse(attributes.has("access_key")));
        assertEquals("São Paulo", attributes.path("region").asText());
        assertEquals("Full time", attributes.path("schedule").asText());
        assertEquals(2, attributes.size());
        assertFalse(attributes.has("api_key"));
        assertFalse(attributes.has("Access-Token"));
        assertFalse(attributes.has("password"));
        assertFalse(attributes.has("client_secret"));
        assertFalse(attributes.has("session_tokens"));
        assertFalse(attributes.has("credential"));
    }

    @Test
    void detailIncludesDescriptionAndMatchScoreForTheApi() throws Exception {
        JobOpportunityEntity job = jobWithAttributes(null);
        job.setDescription("Atuação em desenvolvimento de software.");
        when(jobOpportunityRepository.findVisibleJobById(JOB_ID, USER_ID)).thenReturn(Optional.of(job));
        when(jobMatchRepository.findByUserIdAndJobId(USER_ID, JOB_ID)).thenReturn(Optional.of(
                JobMatchEntity.builder().jobId(JOB_ID).score(4).reason("Experiência compatível").build()));

        JobDetailResponse detail = jobService.getJob(USER_ID, JOB_ID, UserRole.USER);
        JsonNode detailJson = objectMapper.readTree(objectMapper.writeValueAsString(detail));

        assertEquals("Atuação em desenvolvimento de software.", detailJson.path("description").asText());
        assertEquals(4, detailJson.path("score").asInt());
        assertEquals("Experiência compatível", detailJson.path("matchReason").asText());
    }

    @Test
    void adminMetadataIsEmptyWhenAttributesAreMissingOrMalformed() {
        for (String attributesJson : Arrays.asList(null, "", "{invalid")) {
            JobOpportunityEntity job = jobWithAttributes(attributesJson);
            when(jobOpportunityRepository.findVisibleJobById(JOB_ID, USER_ID)).thenReturn(Optional.of(job));
            when(jobMatchRepository.findByUserIdAndJobId(USER_ID, JOB_ID)).thenReturn(Optional.empty());

            JobDetailResponse detail = jobService.getJob(USER_ID, JOB_ID, UserRole.ADMIN);

            assertNotNull(detail.getAdminMetadata());
            assertTrue(detail.getAdminMetadata().getAttributes().isEmpty());
        }
    }

    @Test
    void inaccessibleJobIsReportedAsNotFoundWithoutLookingUpMatch() {
        when(jobOpportunityRepository.findVisibleJobById(JOB_ID, USER_ID)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> jobService.getJob(USER_ID, JOB_ID, UserRole.ADMIN));
        verifyNoInteractions(jobMatchRepository);
    }

    private JobOpportunityEntity jobWithAttributes(String attributesJson) {
        JobOpportunityEntity job = new JobOpportunityEntity();
        job.setId(JOB_ID);
        job.setExternalId("external-123");
        job.setTitle("Software Engineer");
        job.setCompany("Example Co.");
        job.setAttributesJson(attributesJson);
        return job;
    }
}
