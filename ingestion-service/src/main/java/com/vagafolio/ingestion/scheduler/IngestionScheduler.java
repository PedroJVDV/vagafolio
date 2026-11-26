package com.vagafolio.ingestion.scheduler;

import com.vagafolio.ingestion.service.IngestionOrchestratorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class IngestionScheduler {

    private final IngestionOrchestratorService orchestratorService;

    @Scheduled(cron = "${ingestion.cron:0 */30 * * * *}")
    public void scheduledIngestion() {
        log.info("Iniciando ciclo agendado de ingestão de vagas");
        orchestratorService.runIngestion();
    }
}
