package com.example.dao;

import com.example.entity.Alert;
import com.example.entity.AlertLevel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AlertRepository extends JpaRepository<Alert, Long> {

    List<Alert> findByLevelOrderByDetectedAtDesc(AlertLevel level);
}
