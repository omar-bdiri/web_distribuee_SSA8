package com.awd.job.producer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

/** Producer: puts a message in jobQueue and does not wait for any answer. */
@Service
public class JobProducer {

    private static final Logger log = LoggerFactory.getLogger(JobProducer.class);

    /** Same name as the queue declared by the candidat microservice. */
    private static final String JOB_QUEUE = "jobQueue";

    private final RabbitTemplate rabbitTemplate;

    public JobProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void sendMessage(String message) {
        try {
            rabbitTemplate.convertAndSend(JOB_QUEUE, message);
            log.info("Message envoye dans {} : {}", JOB_QUEUE, message);
        } catch (AmqpException ex) {
            // RabbitMQ is down: the job is still created, only the notification is lost
            log.warn("RabbitMQ indisponible, notification non envoyee : {}", ex.getMessage());
        }
    }
}
