package com.awd.job.producer;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Service
public class JobProducer {

    private final RabbitTemplate rabbitTemplate;

    public JobProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void envoyerNotification(String message) {
        // exchange par defaut : le message est route vers la queue "jobQueue"
        rabbitTemplate.convertAndSend("jobQueue", message);
        System.out.println("Notification envoyée à RabbitMQ : " + message);
    }
}
