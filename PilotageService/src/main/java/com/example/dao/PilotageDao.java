package com.example.dao;

import org.springframework.stereotype.Repository;
import com.example.entity.Sanction;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Repository
public class PilotageDao {

    @PersistenceContext
    private EntityManager entityManager;

    /**
     * Sauvegarde une sanction
     */
    public void saveSanction(Sanction sanction) {
        entityManager.persist(sanction);
    }
}
