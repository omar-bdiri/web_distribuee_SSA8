package com.awd.candidat.consumer;

import com.awd.candidat.config.RabbitMQConfig;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

/** Consumer: Spring calls this method each time a message arrives in jobQueue. */
@Service
public class JobConsumer {

    @RabbitListener(queues = RabbitMQConfig.JOB_QUEUE)
    public void receiveMessage(String message) {
        System.out.println("====================================");
        System.out.println("NOUVELLE NOTIFICATION");
        System.out.println(message);
        System.out.println("====================================");
    }
}
