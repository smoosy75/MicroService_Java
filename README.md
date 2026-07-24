# Sentinel : détection anti-triche temps réel

Backend de détection anti-triche pour jeu vidéo, en microservices Spring Boot 3 connectés par Kafka, avec un frontend Angular/PrimeNG pour la modération et un dashboard Grafana orienté métier.

Le raisonnement complet (pourquoi cette architecture, quels compromis, quelle dette assumée) est dans `00-kickoff-pack/`.

## Schéma initial

Ce schéma a servi de point de départ pour cadrer le projet.

![Schéma d'architecture initial](docs/architecture-diagram-initial.png)

Les noms sont simplifiés par rapport au code final (pas de "API Gateway" ni de PostgreSQL). Le schéma qui reflète l'implémentation réelle, avec les vrais noms de services, ports et schémas MySQL, est dans `00-kickoff-pack/05-architecture.md`.

## Stack

- Spring Boot 3, Spring Security (JWT avec rôle embarqué), Spring Data JPA
- Apache Kafka + Zookeeper (bus d'événements entre Ingestion et Detection)
- MySQL (un schéma par service, voir `00-kickoff-pack/04-database.md`)
- Prometheus + Grafana (métriques infra et métier)
- Angular 21 + PrimeNG 21 (frontend de modération)
- Docker Compose (orchestration locale)

## Services

| Service | Port | Rôle |
|---|---|---|
| ProfilService | 8080 | Authentification (JWT), gestion des profils |
| IngestionService | 8082 | Reçoit les logs de jeu, publie sur Kafka |
| DetectionService | 8083 | Consomme Kafka, applique les règles de détection, lève les alertes |
| PilotageService | 8081 | Agrège les alertes, exécute les bans (rôle MODERATOR requis) |

## Règles de détection actives

Portée d'arme impossible, vitesse de déplacement suspecte (speed hack), tir sans ligne de vue (wallbang), ratio de headshots anormal (aimbot). Détail dans `00-kickoff-pack/03-domain-model.md`.

## Lancer le projet

```bash
docker compose up -d
```

Frontend sur `localhost:4200`, Grafana sur `localhost:3001`.

## Cadrage complet

Le dossier `00-kickoff-pack/` contient le brief, le scope MVP, le modèle métier, le schéma de base de données, l'architecture détaillée, 3 ADR et le registre de dette technique (y compris les écarts non résolus entre l'intention de conception et l'état réel du code).
