package com.example.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.example.dto.GameLogDto;
import com.example.kafka.GameLogProducer;
import com.example.repository.GameLogRepository;
import com.example.util.DtoEntityUtil;

@Service
public class IngestionService {

    private final GameLogRepository gameLogRepository;
    private final GameLogProducer gameLogProducer;

    public IngestionService(GameLogRepository gameLogRepository, GameLogProducer gameLogProducer) {
        this.gameLogRepository = gameLogRepository;
        this.gameLogProducer = gameLogProducer;
    }

    @Transactional
    public void receiveLog(GameLogDto logDto) {
        // 1. On sauvegarde le log brut (Archivage)
        gameLogRepository.save(DtoEntityUtil.gameLogDtoToEntity(logDto));

        // 2. COMMUNICATION : Push Event Kafka vers l'Analyzer, mais seulement APRÈS le
        // commit DB réussi. Choix pragmatique : on s'appuie sur le hook afterCommit de
        // Spring plutôt que sur un Transactional Outbox complet (trop lourd ici) — ça
        // évite qu'un événement Kafka parte pour un log qui n'a en réalité jamais été
        // persisté (rollback DB après l'envoi Kafka).
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    gameLogProducer.sendGameLog(logDto);
                }
            });
        } else {
            // Pas de transaction active (ex. appel hors contexte transactionnel) :
            // on retombe sur un envoi direct plutôt que de perdre l'événement.
            gameLogProducer.sendGameLog(logDto);
        }
    }
}
