package com.example.dao;

import org.springframework.stereotype.Repository;
import com.example.entity.Alert;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;

@Repository
public class AlertDao {

    @PersistenceContext
    private EntityManager entityManager;

    public void save(Alert alert) {
        entityManager.persist(alert);
    }

    public List<Alert> findCriticalAlerts() {
        return entityManager.createQuery(
            "SELECT a FROM Alert a WHERE a.level = :level ORDER BY a.detectedAt DESC", Alert.class)
            .setParameter("level", "CRITICAL")
            .getResultList();
    }
}