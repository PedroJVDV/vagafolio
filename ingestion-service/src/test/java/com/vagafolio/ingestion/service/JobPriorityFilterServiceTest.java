package com.vagafolio.ingestion.service;

import com.vagafolio.events.enums.JobLevel;
import com.vagafolio.events.enums.WorkMode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JobPriorityFilterServiceTest {

    private final JobPriorityFilterService service = new JobPriorityFilterService();

    @Test
    void shouldIdentifySpCapitalAndRejectInteriorOrOtherStates() {
        assertTrue(service.isSpCapital("São Paulo, SP"));
        assertTrue(service.isSpCapital("Sao Paulo"));
        assertTrue(service.isSpCapital("Vila Olímpia - SP"));

        assertFalse(service.isSpCapital("Campinas, SP"));
        assertFalse(service.isSpCapital("São José dos Campos - SP"));
        assertFalse(service.isSpCapital("Osasco, SP"));
        assertFalse(service.isSpCapital("Rio de Janeiro, RJ"));
        assertFalse(service.isSpCapital(""));
    }

    @Test
    void shouldClassifyJobLevelCorrectly() {
        assertEquals(JobLevel.ESTAGIO, service.classifyJobLevel("Estágio em Desenvolvimento Java", ""));
        assertEquals(JobLevel.JUNIOR, service.classifyJobLevel("Desenvolvedor Backend Júnior", ""));
        assertEquals(JobLevel.PLENO, service.classifyJobLevel("Engenheiro de Software Pleno", ""));
        assertEquals(JobLevel.SENIOR, service.classifyJobLevel("Tech Lead / Senior Java", ""));
        assertEquals(JobLevel.OUTRO, service.classifyJobLevel("Pessoa Desenvolvedora", "Atuação com APIs REST"));
    }

    @Test
    void shouldPrioritizeSpCapitalOrRemoteWithEstagioOrJunior() {
        assertTrue(service.isPriorityTarget("São Paulo, SP", WorkMode.HIBRIDO, JobLevel.ESTAGIO));
        assertTrue(service.isPriorityTarget("São Paulo, SP", WorkMode.PRESENCIAL, JobLevel.JUNIOR));
        assertTrue(service.isPriorityTarget("Belo Horizonte, MG", WorkMode.REMOTO, JobLevel.JUNIOR));
        assertTrue(service.isPriorityTarget("", WorkMode.REMOTO, JobLevel.ESTAGIO));

        assertFalse(service.isPriorityTarget("Campinas, SP", WorkMode.HIBRIDO, JobLevel.JUNIOR));
        assertFalse(service.isPriorityTarget("São Paulo, SP", WorkMode.PRESENCIAL, JobLevel.SENIOR));
        assertFalse(service.isPriorityTarget("Remoto", WorkMode.REMOTO, JobLevel.PLENO));
    }
}
