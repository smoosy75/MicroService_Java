package com.example.kafka;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import com.example.dto.GameLogDto;

@Service
public class GameLogProducer {

    private static final Logger log = LoggerFactory.getLogger(GameLogProducer.class);

    private final KafkaTemplate<String, GameLogDto> kafkaTemplate;

    @Value("${kafka.topic.game-logs}")
    private String topic;

    public GameLogProducer(KafkaTemplate<String, GameLogDto> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void sendGameLog(GameLogDto gameLog) {
        log.info("Envoi du log vers le topic '{}' (playerId={})", topic, gameLog.getPlayerId());

        kafkaTemplate.send(topic, gameLog.getPlayerId(), gameLog)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Échec de l'envoi du log Kafka (playerId={}, topic={})",
                                gameLog.getPlayerId(), topic, ex);
                    } else {
                        log.info("Log envoyé avec succès vers Kafka (playerId={}, partition={}, offset={})",
                                gameLog.getPlayerId(),
                                result.getRecordMetadata().partition(),
                                result.getRecordMetadata().offset());
                    }
                });
    }
}
