package com.vagafolio.ingestion.config;

import com.vagafolio.events.RabbitMQConstants;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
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
    public TopicExchange eventsExchange() {
        return new TopicExchange(RabbitMQConstants.EXCHANGE_EVENTS, true, false);
    }

    @Bean
    public Queue jobIngestedQueue() {
        return QueueBuilder.durable(RabbitMQConstants.QUEUE_JOB_INGESTED).build();
    }

    @Bean
    public Queue apiConfigSyncQueue() {
        return QueueBuilder.durable(RabbitMQConstants.QUEUE_API_CONFIG_SYNC).build();
    }

    @Bean
    public Binding jobIngestedBinding(Queue jobIngestedQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(jobIngestedQueue)
                .to(eventsExchange)
                .with(RabbitMQConstants.ROUTING_KEY_JOB_INGESTED);
    }

    @Bean
    public Binding apiConfigSyncBinding(Queue apiConfigSyncQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(apiConfigSyncQueue)
                .to(eventsExchange)
                .with(RabbitMQConstants.ROUTING_KEY_API_CONFIG_SYNC);
    }

    @Bean
    public MessageConverter jacksonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory, MessageConverter jacksonMessageConverter) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jacksonMessageConverter);
        return template;
    }
}
