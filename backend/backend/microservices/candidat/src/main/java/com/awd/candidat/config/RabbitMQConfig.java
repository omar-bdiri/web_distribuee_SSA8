package com.awd.candidat.config;

import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String JOB_QUEUE = "jobQueue";

    /** durable = true: the queue survives a RabbitMQ restart. */
    @Bean
    public Queue jobQueue() {
        return new Queue(JOB_QUEUE, true);
    }
}
