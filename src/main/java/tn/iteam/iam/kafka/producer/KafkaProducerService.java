package tn.iteam.iam.kafka.producer;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import tn.iteam.iam.kafka.events.UserCreatedEvent;

@Slf4j
@Service
@RequiredArgsConstructor
public class KafkaProducerService {
    private final KafkaTemplate<String, UserCreatedEvent> kafkaTemplate;
    private static final String TOPIC = "user-created";

    public void sendUserCreatedEvent(UserCreatedEvent event) {
        log.info("Sending user created event: {}", event);
        kafkaTemplate.send(TOPIC, event.getUserId().toString(), event);
    }
}
