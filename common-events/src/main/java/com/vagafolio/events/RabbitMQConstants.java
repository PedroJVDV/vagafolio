package com.vagafolio.events;

/**
 * Constantes centralizadas de exchanges, filas e routing keys do RabbitMQ.
 */
public final class RabbitMQConstants {

    private RabbitMQConstants() {
    }

    public static final String EXCHANGE_EVENTS = "vagafolio.events";

    public static final String QUEUE_JOB_INGESTED = "vagafolio.job.ingested.queue";
    public static final String QUEUE_JOB_INGESTED_MATCHER = "vagafolio.job.ingested.matcher.queue";
    public static final String ROUTING_KEY_JOB_INGESTED = "job.ingested";

    public static final String QUEUE_RESUME_UPLOADED = "vagafolio.resume.uploaded.queue";
    public static final String ROUTING_KEY_RESUME_UPLOADED = "resume.uploaded";

    public static final String QUEUE_JOB_MATCH_RESULT = "vagafolio.job.match.result.queue";
    public static final String ROUTING_KEY_JOB_MATCH_RESULT = "job.match.result";

    public static final String QUEUE_API_CONFIG_SYNC = "vagafolio.api.config.sync.queue";
    public static final String ROUTING_KEY_API_CONFIG_SYNC = "api.config.sync";
}
