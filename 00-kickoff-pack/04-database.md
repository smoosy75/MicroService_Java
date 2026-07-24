# 04 — Base de Données

## Choix : MySQL

MySQL est choisi pour sa simplicité d'exploitation en local (image Docker officielle légère) et parce qu'aucune des tables du projet n'a besoin des fonctionnalités avancées de PostgreSQL (JSONB indexé, extensions). Voir ADR-003 pour l'arbitrage database-per-service.

---

## Schémas réels (`docker-compose.yml` / `application.properties`)

| Service | Schéma | Port | Note |
|---|---|---|---|
| `ProfilService` | `identity` | 3306 | isolé, comme prévu |
| `PilotageService` | `gestion_activite_db` | 3306 | isolé, comme prévu |
| `IngestionService` | `monitoring` | 3306 | **partagé avec Detection** |
| `DetectionService` | `monitoring` | 3306 | **partagé avec Ingestion** |

`IngestionService` et `DetectionService` pointent aujourd'hui vers le **même schéma** `monitoring`. Ce n'est pas l'isolation database-per-service visée au départ — c'est documenté en DETTE-01, pas caché derrière le schéma ci-dessous.

---

## ERD — Entités et Relations

```
┌──────────────────┐            ┌──────────────────┐
│      Profil       │            │     GameLog       │
│  (schema: identity)│            │ (schema: monitoring)│
│───────────────────│            │───────────────────│
│ id (bigint) PK     │            │ id (bigint) PK     │
│ nom (unique)       │            │ source             │
│ password_hash      │            │ playerId  (string) │
│ role                │            │ action             │
└──────────────────┘            │ metadata (text)     │
                                  │ timestamp           │
                                  └──────────────────┘
                                  aucune FK vers Profil —
                                  playerId non typé, résolu
                                  à la volée par Pilotage

┌──────────────────┐            ┌──────────────────┐
│      Alert         │            │     Sanction       │
│  (schema: monitoring)│         │ (schema: gestion_  │
│───────────────────│            │   activite_db)      │
│ id (bigint) PK     │            │───────────────────│
│ level               │            │ id (bigint) PK     │
│ message             │            │ playerId (string)  │
│ relatedPlayerId     │◀── lu ─────│ reason              │
│   (string, non-FK)  │  via API   │ adminUser           │
│ detectedAt           │  interne   │ appliedAt           │
└──────────────────┘            └──────────────────┘
```

**Aucune clé étrangère inter-service** — chaque service n'a de FK que sur ses propres tables (aucune ici n'en a besoin, tables plates). Les relations `playerId` → `Profil` et `relatedPlayerId` → `Alert` sont résolues par appel API à l'exécution (`PilotageService` interroge `DetectionService` et `ProfilService`), jamais par jointure SQL cross-schéma. C'est le compromis attendu d'un database-per-service : la cohérence référentielle inter-domaine est applicative, pas garantie par la BDD.

---

## Dictionnaire de données

### `identity.profil`

| Colonne | Type | Contraintes | Description |
|---|---|---|---|
| id | bigint | PK, auto-increment | |
| nom | varchar | NOT NULL, UNIQUE | pseudo joueur |
| password_hash | varchar | NOT NULL | BCrypt |
| role | varchar | NOT NULL, default `PLAYER` | `PLAYER` \| `MODERATOR` |

### `monitoring.game_logs`

| Colonne | Type | Contraintes | Description |
|---|---|---|---|
| id | bigint | PK, auto-increment | |
| source | varchar | NOT NULL | ex. `demo-frontend` |
| player_id | varchar | NOT NULL | ID externe, non typé (string) |
| action | varchar | NOT NULL | ex. `KILL` |
| metadata | varchar(1000) | nullable | paire `clé:valeur` sérialisée, ex. `weapon:KNIFE,distance:42` |
| timestamp | timestamp | auto | |

### `monitoring.alerts`

| Colonne | Type | Contraintes | Description |
|---|---|---|---|
| id | bigint | PK, auto-increment | |
| level | varchar | NOT NULL | `WARNING` \| `CRITICAL` |
| message | varchar | NOT NULL | message humain, ex. "Attaque au couteau impossible (Distance: 42m)" |
| related_player_id | varchar | nullable | joueur visé |
| detected_at | timestamp | auto | |

### `gestion_activite_db.sanctions`

| Colonne | Type | Contraintes | Description |
|---|---|---|---|
| id | bigint | PK, auto-increment | |
| player_id | varchar | NOT NULL | |
| reason | varchar | nullable | message de l'alerte à l'origine du ban |
| admin_user | varchar | nullable | pseudo du modérateur |
| applied_at | timestamp | auto | |

---

## Anti-patterns évités

- **Pas de table fourre-tout** : `game_logs`, `alerts`, `sanctions` restent des entités séparées même si `Ingestion`/`Detection` partagent aujourd'hui un schéma physique
- **Pas de valeurs multiples dans une cellule** — sauf `metadata` (voir ci-dessous), assumé
- **Historique immuable** : `sanctions` n'est jamais modifié ni supprimé, uniquement inséré

## Anti-pattern assumé (documenté, pas évité)

- `GameLog.metadata` est une string `"clé:valeur,clé:valeur"` parsée à la volée (`DetectionService.parseMetadata()`) plutôt que des colonnes typées ou un JSON structuré. Acceptable ici car ce champ n'est jamais interrogé en SQL (`WHERE metadata LIKE ...`), seulement lu applicativement après un `SELECT *`. Voir DETTE-03.
