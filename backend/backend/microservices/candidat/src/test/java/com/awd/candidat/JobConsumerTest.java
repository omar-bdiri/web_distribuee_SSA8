package com.awd.candidat;

import com.awd.candidat.config.RabbitMQConfig;
import com.awd.candidat.consumer.JobConsumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.amqp.core.Queue;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(OutputCaptureExtension.class)
class JobConsumerTest {

    @Test
    void queueIsDurable() {
        Queue queue = new RabbitMQConfig().jobQueue();
        assertThat(queue.getName()).isEqualTo("jobQueue");
        assertThat(queue.isDurable()).isTrue();
    }

    @Test
    void messageIsShownInTheConsole(CapturedOutput output) {
        new JobConsumer().recevoirNotification("Nouvelle offre disponible : Data Analyst");
        assertThat(output).contains("NOUVELLE NOTIFICATION", "Nouvelle offre disponible : Data Analyst");
    }
}