# 08 — Definition of Done

Checklist de cadrage — rédigée a posteriori pour documenter l'existant, sur le même format que le kickoff pack de MK Team Paris.

---

## Cadrage

- [x] Brief rédigé (problème ≠ idée ≠ solution) → `01-project-brief.md`
- [x] User stories priorisées en MoSCoW → `02-product-scope.md`
- [x] MVP défini avec liste IN / OUT explicite → `02-product-scope.md`
- [x] Definition of Done du MVP rédigée → `02-product-scope.md`

## Modèle métier

- [x] Rôles RBAC structurés (PLAYER / MODERATOR) → `03-domain-model.md`
- [x] Règles métier numérotées (BR-01 à BR-06) → `03-domain-model.md`
- [x] Cycle de vie de l'alerte schématisé → `03-domain-model.md`
- [x] Gap de permission identifié et documenté, pas caché → `03-domain-model.md` + DETTE-02

## Base de données

- [x] ERD dessiné avec les 4 entités → `04-database.md`
- [x] Dictionnaire de données complet → `04-database.md`
- [x] Écart database-per-service identifié et assumé → `04-database.md` + DETTE-01
- [x] Anti-pattern `metadata` en string documenté → `04-database.md` + DETTE-03

## Architecture

- [x] Schéma composants dessiné → `05-architecture.md`
- [x] Séparation 4 couches (Controller / Service / DAO / Entity) → `05-architecture.md`
- [x] Tableau contrainte → réponse architecturale → `05-architecture.md`
- [x] Communication inter-services justifiée mécanisme par mécanisme → `05-architecture.md`

## Sécurité

- [x] Mots de passe hashés → BCrypt (`ProfilService`)
- [x] Auth JWT avec rôle embarqué → `JwtTokenProvider`
- [x] RBAC sur l'action irréversible (ban) → `hasRole("MODERATOR")`
- [x] CORS explicite sur les 4 services
- [x] Protection SQL injection → JPA/Hibernate
- [ ] RBAC sur la lecture sensible (alertes) → DETTE-02, non fait
- [ ] Secrets externalisés → DETTE-06, non fait

## Infrastructure

- [x] Dockerfile fonctionnel par service (4/4)
- [x] `docker-compose.yml` complet (4 services + Kafka + Zookeeper + MySQL + Prometheus + Grafana)
- [x] Provisioning Grafana automatique (datasource + dashboard)

## Observabilité

- [x] Métriques infra par défaut (Actuator/Micrometer)
- [x] Métriques métier ajoutées explicitement (`sentinel_alerts_total`, `sentinel_bans_total`)
- [x] Dashboard Grafana restructuré business-first, pas seulement infra

## Décisions documentées

- [x] ADR-001 : Kafka vs appel HTTP synchrone → `06-adr/`
- [x] ADR-002 : Detection séparée de Pilotage → `06-adr/`
- [x] ADR-003 : Database-per-service → `06-adr/`

## Dette technique

- [x] Registre de dette documenté (6 entrées) → `07-tech-debt-register.md`
- [x] Chaque dette a une cause identifiée et un plan de remboursement
- [x] Dette distinguée entre "héritée" (DETTE-01, -02) et "assumée volontairement" (DETTE-03, -04, -05, -06)

## Validation

- [x] Pipeline Ingestion → Kafka → Detection vérifié par curl direct, pas seulement par lecture du code
- [x] Test de charge : 1000+ événements simulés, 200 sur toute la ligne
- [x] Vérification navigateur du dashboard modérateur avec trafic réel (pas de données figées)
