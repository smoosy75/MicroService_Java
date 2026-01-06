package com.example.dao;

import org.springframework.stereotype.Repository;
import com.example.entity.Alert;
import com.example.entity.Sanction;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;

@Repository
public class PilotageDao {

    @PersistenceContext
    private EntityManager entityManager;

    public List<Alert> findCriticalAlerts() {
        return entityManager.createQuery(
            "SELECT a FROM Alert a WHERE a.level = :level ORDER BY a.detectedAt DESC", Alert.class)
            .setParameter("level", "CRITICAL")
            .getResultList();
    }


    public void saveSanction(Sanction sanction) {
        entityManager.persist(sanction);
    }
}
