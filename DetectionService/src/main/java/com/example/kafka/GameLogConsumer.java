package com.example.kafka;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import com.example.dto.GameLogDto;
import com.example.service.DetectionService;

@Service
public class GameLogConsumer {

    private static final Logger logger = LoggerFactory.getLogger(GameLogConsumer.class);

    private final DetectionService detectionService;

    public GameLogConsumer(DetectionService detectionService) {
        this.detectionService = detectionService;
    }

    @KafkaListener(topics = "${kafka.topic.game-logs}", groupId = "${spring.kafka.consumer.group-id}")
    public void consumeGameLog(GameLogDto gameLog) {
        logger.info(">>> KAFKA CONSUMER : Réception d'un log depuis Kafka (playerId={})", gameLog.getPlayerId());

        try {
            detectionService.analyzeLog(gameLog);
            logger.info(">>> KAFKA CONSUMER : Log analysé avec succès.");
        } catch (RuntimeException e) {
            logger.error("Échec de l'analyse du log Kafka (playerId={})", gameLog.getPlayerId(), e);
            // On relance pour laisser le DefaultErrorHandler du conteneur Kafka (KafkaConfig) gérer les
            // retries puis, en cas d'échec persistant, router le message vers le DLT (game-logs-dlt) au
            // lieu de l'ignorer silencieusement (offset committé malgré l'échec).
            throw e;
        }
    }
}
