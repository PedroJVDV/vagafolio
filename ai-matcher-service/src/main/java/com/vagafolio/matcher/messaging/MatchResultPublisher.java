package com.vagafolio.matcher.messaging;

import com.vagafolio.events.RabbitMQConstants;
import com.vagafolio.events.dto.JobMatchResultEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class MatchResultPublisher {

    private final RabbitTemplate rabbitTemplate;

    public void publish(JobMatchResultEvent event) {
        rabbitTemplate.convertAndSend(
                RabbitMQConstants.EXCHANGE_EVENTS,
                RabbitMQConstants.ROUTING_KEY_JOB_MATCH_RESULT,
                event
        );
        log.debug("Publicado JobMatchResultEvent: userId={}, jobId={}, score={}",
                event.getUserId(), event.getJobId(), event.getScore());
    }
}
