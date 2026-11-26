package com.vagafolio.ingestion.service;

import com.vagafolio.events.dto.JobIngestedEvent;
import com.vagafolio.ingestion.messaging.IngestionEventPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Orquestra a ingestão periódica ou manual de APIs externas e e-mails IMAP,
 * aplica o filtro de prioridade e publica os eventos aprovados no RabbitMQ.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class IngestionOrchestratorService {

    private final ExternalJobApiClientService externalJobApiClientService;
    private final ImapEmailReaderService imapEmailReaderService;
    private final JobPriorityFilterService priorityFilterService;
    private final IngestionEventPublisher eventPublisher;

    public IngestionSummary runIngestion() {
        List<JobIngestedEvent> allCollected = new ArrayList<>();
        allCollected.addAll(externalJobApiClientService.fetchAllEnabledSources());
        allCollected.addAll(imapEmailReaderService.fetchAllActiveEmailSources());

        int published = 0;
        int discarded = 0;

        for (JobIngestedEvent event : allCollected) {
            boolean priority = priorityFilterService.isPriorityTarget(
                    event.getLocation(), event.getWorkMode(), event.getLevel()
            );
            if (priority) {
                eventPublisher.publish(event);
                published++;
            } else {
                discarded++;
            }
        }

        log.info("Ciclo de ingestão concluído: coletadas={}, publicadas={}, descartadas={}",
                allCollected.size(), published, discarded);
        return new IngestionSummary(allCollected.size(), published, discarded);
    }

    public record IngestionSummary(int collected, int published, int discarded) {
    }
}
