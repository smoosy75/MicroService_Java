# ADR-003 — Un schéma MySQL par service (database-per-service)

**Date :** 22 mai 2026
**Statut :** Décidé, partiellement respecté (voir Conséquences)

---

## Contexte

4 services indépendants ont chacun besoin de persister des données (profils, logs bruts, alertes, sanctions). Faut-il une base partagée avec des tables séparées, ou un schéma par service ?

## Options considérées

**Option A : Une seule base, tables séparées**

- Avantage : jointures SQL possibles entre domaines, plus simple à opérer (une seule instance MySQL à sauvegarder)
- Risque : un service peut lire/écrire directement dans les tables d'un autre en contournant sa logique métier ; un pic d'écriture sur `game_logs` peut ralentir les lectures du dashboard sur `alerts`

**Option B : Un schéma par service**

- Avantage : chaque service ne peut techniquement pas contourner l'API d'un autre ; isolation de charge (un service lent n'affecte pas les autres)
- Risque : pas de jointure SQL cross-domaine : toute donnée liée à un autre service se résout par appel API (`playerId` non-FK, résolu via `ProfilService`/`DetectionService` à l'exécution)

## Décision

**Option B : un schéma par service**, cohérent avec la séparation Detection/Pilotage (ADR-002) : si les données sont dans des bases distinctes, aucun raccourci SQL ne peut recréer un couplage que l'architecture cherche justement à éviter.

## Justification

Avec 4 services qui évoluent indépendamment (ADR-001), partager une base recréerait un couplage caché : un changement de schéma dans un service casserait silencieusement un autre qui lirait directement ses tables. Isoler par schéma force toute communication inter-domaine à passer par une API explicite et versionnée.

## Conséquences

- `ProfilService` → schéma `identity`, `PilotageService` → schéma `gestion_activite_db` : isolation respectée
- **Écart assumé et documenté :** `IngestionService` et `DetectionService` pointent aujourd'hui vers le même schéma `monitoring` (voir `04-database.md`). Ce n'est pas voulu par cette décision — c'est une dette (DETTE-01), née du fait que les deux services ont été bootstrappés depuis le même gabarit de configuration sans que la valeur `spring.datasource.url` soit différenciée. Le code applicatif ne fait aucune jointure cross-service : le risque réel est opérationnel (un schéma à surveiller pour deux services), pas fonctionnel.
- Plan de remboursement : voir `07-tech-debt-register.md` DETTE-01
