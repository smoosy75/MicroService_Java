package com.example.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.example.entity.GameLog;

@Repository
public interface GameLogRepository extends JpaRepository<GameLog, Long> {
}
