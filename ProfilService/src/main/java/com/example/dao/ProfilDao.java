package com.example.dao;

import org.springframework.stereotype.Repository;

import com.example.entity.Profil;

import jakarta.persistence.EntityManager;
import jakarta.persistence.NoResultException;
import jakarta.persistence.PersistenceContext;

@Repository
public class ProfilDao {

    @PersistenceContext
    private EntityManager entityManager;

    public Profil save(Profil profil) {
        entityManager.persist(profil);
        return profil;
    }

    public Profil findById(Long id) {
        return entityManager.find(Profil.class, id);
    }

    public Profil findByName(String name) {
        try {
            return entityManager.createQuery(
                "SELECT p FROM Profil p WHERE p.name = :name", Profil.class)
                .setParameter("name", name)
                .getSingleResult();
        } catch (NoResultException e) {
            return null;
        }
    }
}
