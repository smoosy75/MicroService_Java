# 07 — Registre de Dette Technique

Dettes identifiées en cours de projet : soit héritées de la structure de départ, soit assumées volontairement pour tenir le scope démo. Chaque entrée documente pourquoi et le plan de remboursement.

---

## DETTE-01 — `IngestionService` et `DetectionService` partagent le schéma `monitoring`

**Description :** Contrairement à ADR-003 (un schéma par service), ces deux services pointent vers la même base MySQL `monitoring`.

**Pourquoi présente :** Les deux services ont été initialisés depuis le même gabarit `application.properties` ; la valeur `spring.datasource.url` n'a jamais été différenciée.

**Risque :** Opérationnel plutôt que fonctionnel, aucune jointure SQL cross-service n'existe dans le code, mais une migration de schéma sur l'un peut techniquement impacter l'autre, et il n'y a plus d'isolation de charge d'écriture entre `game_logs` (haut volume) et `alerts`.

**Plan de remboursement :** créer un schéma `ingestion_db` dédié, migrer `game_logs`, mettre à jour `IngestionService/application.properties`.

---

## DETTE-02 — Lecture des alertes non restreinte au rôle `MODERATOR`

**Description :** `GET /api/pilotage/alerts` n'est protégé que par `.anyRequest().authenticated()` : un `PLAYER` authentifié peut consulter la file d'alertes de modération, alors que seul le ban (`POST /api/pilotage/ban`) est explicitement gated `hasRole("MODERATOR")`.

**Pourquoi présente :** Le rôle a été ajouté en priorité sur l'action irréversible (le ban) ; la restriction de lecture n'a pas suivi.

**Risque :** Fuite d'information = un joueur authentifié peut voir qui d'autre est signalé et pourquoi, avant toute décision de modération.

**Plan de remboursement :** ajouter `.requestMatchers(HttpMethod.GET, "/api/pilotage/alerts").hasRole("MODERATOR")` dans `PilotageService/SecurityConfig.java`.

---

## DETTE-03 — `metadata` stocké en string `clé:valeur` plutôt qu'en JSON structuré

**Description :** `GameLog.metadata` est une chaîne libre parsée à la volée par `DetectionService.parseMetadata()` (split sur virgules puis deux-points), pas un type `JSON` MySQL ni des colonnes dédiées.

**Pourquoi acceptée :** Le champ n'est jamais interrogé en SQL, seulement lu applicativement après un `SELECT *` le format actuel suffit au besoin réel et évite une colonne différente par type d'événement (kill, mouvement, etc.).

**Risque :** Un parsing manuel silencieusement tolérant (`parseIntSafely`) peut ignorer une valeur malformée sans erreur explicite.

**Plan de remboursement :** si de nouveaux types d'événements apparaissent, migrer vers une colonne `JSON` MySQL avec validation de schéma côté `IngestionService` à la réception.

---

## DETTE-04 — Fenêtre glissante headshot en mémoire, non persistée

**Description :** `DetectionService.headshotHistory` (`ConcurrentHashMap<String, Deque<Boolean>>`) vit en mémoire du process. Un redémarrage du service perd l'historique de tous les joueurs.

**Pourquoi acceptée :** Suffisant pour la démo (un test de charge ou une session de démonstration ne redémarre pas le service en cours de route). Documenté explicitement dans un commentaire du code source.

**Risque :** En usage réel prolongé, un déploiement (rolling update) réinitialiserait la détection aimbot pour tous les joueurs en cours de partie.

**Plan de remboursement :** externaliser dans Redis (`LPUSH` + `LTRIM` sur une clé par joueur), cohérent avec l'ordre garanti par partition Kafka (ADR-001).

---

## DETTE-05 — Pas de CI/CD sur ce repo

**Description :** Aucun pipeline GitHub Actions (lint, tests, build) n'est branché, contrairement à MK Team Paris.

**Pourquoi acceptée :** Projet solo à un instant donné, priorité mise sur le fonctionnement end-to-end réel plutôt que sur l'outillage : vérifié manuellement (compilation, tests de charge, vérification navigateur) à chaque changement.

**Risque :** Aucune garde-fou automatique contre une régression avant un futur push.

**Plan de remboursement :** ajouter un workflow `ci.yml` par service (`./mvnw test` + `./mvnw compile`), sur le modèle de celui de MK Team Paris.

---

## DETTE-06 — `jwt.secret` en clair dans `application.properties`

**Description :** La clé de signature JWT est commitée en dur, pas injectée via variable d'environnement.

**Pourquoi acceptée :** Environnement de démo local, aucun secret réel en jeu.

**Risque :** Inacceptable tel quel pour tout déploiement au-delà d'une démo locale.

**Plan de remboursement :** externaliser via `.env` + variable Docker Compose avant toute exposition au-delà de `localhost`.
