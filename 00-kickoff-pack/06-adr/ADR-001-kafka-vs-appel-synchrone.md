# ADR-001 — Kafka entre Ingestion et Detection, pas un appel HTTP synchrone

**Date :** 22 mai 2026
**Statut :** Décidé

---

## Contexte

`IngestionService` reçoit un événement de jeu (kill, tir) et doit le transmettre à `DetectionService` pour analyse. Deux options : appel HTTP synchrone direct, ou publication asynchrone sur un bus d'événements.

## Options considérées

**Option A — Appel HTTP synchrone (Ingestion → Detection)**

- Avantage : plus simple à écrire et à débugger, pas d'infra supplémentaire
- Risque : si Detection est lent (règle coûteuse, pic de charge) ou indisponible, Ingestion bloque ou échoue, et c'est directement le serveur de jeu qui attend

**Option B — Kafka (Ingestion publie, Detection consomme)**

- Avantage : Ingestion ne connaît jamais l'état de Detection, publie en fire-and-forget et répond immédiatement au serveur de jeu ; Detection absorbe les pics à son propre rythme
- Risque : latence de traitement non instantanée (l'alerte apparaît quelques secondes après l'événement, pas en millisecondes), infra supplémentaire (Kafka + Zookeeper) à opérer

## Décision

**Option B — Kafka**

## Justification

Le point non négociable du brief est que l'ingestion ne doit jamais ralentir le jeu (voir `01-project-brief.md`). Un appel synchrone viole cette contrainte par construction : la latence de Detection devient la latence perçue par le joueur. Kafka déplace ce risque du chemin critique (le jeu) vers un chemin asynchrone où quelques secondes de retard sur l'affichage d'une alerte sont acceptables, personne ne consulte le dashboard modérateur en temps réel milliseconde.

## Conséquences

- `IngestionService.receiveLog()` fait `gameLogDao.save()` + `gameLogProducer.sendGameLog()` puis retourne — aucune attente de Detection
- `GameLogProducer` utilise `playerId` comme clé Kafka, ce qui garantit l'ordre des événements par joueur au sein d'une partition, nécessaire pour la fenêtre glissante headshot (BR-04)
- Contrepartie assumée : si `DetectionService` est down un moment, les événements s'accumulent dans Kafka au lieu d'être perdus (pas de retry applicatif nécessaire côté Ingestion)
