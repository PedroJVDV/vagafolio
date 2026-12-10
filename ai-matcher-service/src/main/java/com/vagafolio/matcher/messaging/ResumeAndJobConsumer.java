package com.vagafolio.matcher.messaging;

import com.vagafolio.events.RabbitMQConstants;
import com.vagafolio.events.dto.JobIngestedEvent;
import com.vagafolio.events.dto.ResumeUploadedEvent;
import com.vagafolio.matcher.service.MatchingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ResumeAndJobConsumer {

    private final MatchingService matchingService;

    @RabbitListener(queues = RabbitMQConstants.QUEUE_RESUME_UPLOADED)
    public void onResumeUploaded(ResumeUploadedEvent event) {
        if (event == null) {
            return;
        }
        log.info("Recebido ResumeUploadedEvent: userId={}, fileName={}", event.getUserId(), event.getFileName());
        matchingService.processResumeUploaded(event);
    }

    @RabbitListener(queues = RabbitMQConstants.QUEUE_JOB_INGESTED_MATCHER)
    public void onJobIngested(JobIngestedEvent event) {
        if (event == null) {
            return;
        }
        log.info("Recebido JobIngestedEvent: externalId={}, title={}", event.getExternalId(), event.getTitle());
        matchingService.processJobIngested(event);
    }
}
