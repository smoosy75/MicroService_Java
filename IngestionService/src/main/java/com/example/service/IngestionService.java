package com.example.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.dao.GameLogDao;
import com.example.dto.GameLogDto;
import com.example.kafka.GameLogProducer;

@Service
public class IngestionService {

    private final GameLogDao gameLogDao;
    private final GameLogProducer gameLogProducer;

    public IngestionService(GameLogDao gameLogDao, GameLogProducer gameLogProducer) {
        this.gameLogDao = gameLogDao;
        this.gameLogProducer = gameLogProducer;
    }

    @Transactional
    public void receiveLog(GameLogDto logDto) {
        // 1. On sauvegarde le log brut (Archivage)
        gameLogDao.save(logDto);

        // 2. COMMUNICATION : Push Event Kafka (fire & forget) vers l'Analyzer, plutôt qu'un appel REST synchrone
        gameLogProducer.sendGameLog(logDto);
    }
}
