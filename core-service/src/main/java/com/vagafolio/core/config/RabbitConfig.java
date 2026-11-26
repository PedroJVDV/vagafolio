package com.vagafolio.core.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.vagafolio.events.RabbitMQConstants;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    @Bean
    public TopicExchange vagafolioEventsExchange() {
        return new TopicExchange(RabbitMQConstants.EXCHANGE_EVENTS, true, false);
    }

    @Bean
    public Queue jobIngestedQueue() {
        return new Queue(RabbitMQConstants.QUEUE_JOB_INGESTED, true);
    }

    @Bean
    public Queue resumeUploadedQueue() {
        return new Queue(RabbitMQConstants.QUEUE_RESUME_UPLOADED, true);
    }

    @Bean
    public Queue jobMatchResultQueue() {
        return new Queue(RabbitMQConstants.QUEUE_JOB_MATCH_RESULT, true);
    }

    @Bean
    public Queue apiConfigSyncQueue() {
        return new Queue(RabbitMQConstants.QUEUE_API_CONFIG_SYNC, true);
    }

    @Bean
    public Binding jobIngestedBinding(Queue jobIngestedQueue, TopicExchange vagafolioEventsExchange) {
        return BindingBuilder.bind(jobIngestedQueue)
                .to(vagafolioEventsExchange)
                .with(RabbitMQConstants.ROUTING_KEY_JOB_INGESTED);
    }

    @Bean
    public Binding resumeUploadedBinding(Queue resumeUploadedQueue, TopicExchange vagafolioEventsExchange) {
        return BindingBuilder.bind(resumeUploadedQueue)
                .to(vagafolioEventsExchange)
                .with(RabbitMQConstants.ROUTING_KEY_RESUME_UPLOADED);
    }

    @Bean
    public Binding jobMatchResultBinding(Queue jobMatchResultQueue, TopicExchange vagafolioEventsExchange) {
        return BindingBuilder.bind(jobMatchResultQueue)
                .to(vagafolioEventsExchange)
                .with(RabbitMQConstants.ROUTING_KEY_JOB_MATCH_RESULT);
    }

    @Bean
    public Binding apiConfigSyncBinding(Queue apiConfigSyncQueue, TopicExchange vagafolioEventsExchange) {
        return BindingBuilder.bind(apiConfigSyncQueue)
                .to(vagafolioEventsExchange)
                .with(RabbitMQConstants.ROUTING_KEY_API_CONFIG_SYNC);
    }

    @Bean
    public MessageConverter jackson2JsonMessageConverter() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return new Jackson2JsonMessageConverter(mapper);
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory, MessageConverter messageConverter) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(messageConverter);
        return template;
    }
}
