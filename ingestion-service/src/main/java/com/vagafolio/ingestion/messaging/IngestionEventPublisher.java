package com.vagafolio.ingestion.messaging;

import com.vagafolio.events.RabbitMQConstants;
import com.vagafolio.events.dto.JobIngestedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/**
 * Publica vagas normalizadas na fila/exchange do RabbitMQ.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class IngestionEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public void publish(JobIngestedEvent event) {
        if (event == null) {
            return;
        }
        rabbitTemplate.convertAndSend(
                RabbitMQConstants.EXCHANGE_EVENTS,
                RabbitMQConstants.ROUTING_KEY_JOB_INGESTED,
                event
        );
        log.debug("JobIngestedEvent publicado: externalId={}, sourceType={}, level={}, workMode={}",
                event.getExternalId(), event.getSourceType(), event.getLevel(), event.getWorkMode());
    }
}
