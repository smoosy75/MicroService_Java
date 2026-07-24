# 05 — Architecture

## Schéma des composants

```
[Frontend démo — simulateur de scénarios]
       │
       │ HTTPS (dev: HTTP) — Angular 21 / PrimeNG :4200
       ▼
┌───────────────────────────┐   ┌───────────────────────────┐
│   ProfilService :8080      │   │  IngestionService :8082    │
│   auth (JWT + rôle), CRUD  │   │  reçoit les logs, archive, │
│   profils                  │   │  publie sur Kafka          │
└──────────┬────────────────┘   └──────────┬────────────────┘
           │                                │ fire-and-forget
           │ MySQL (identity)               ▼
           ▼                     ┌───────────────────┐
     [identity]                  │  topic: game-logs   │
                                  │  (Kafka + Zookeeper) │
                                  └──────────┬─────────┘
                                             │ consume
                                             ▼
                                  ┌───────────────────────────┐
                                  │  DetectionService :8083     │
                                  │  4 règles → alertes +       │
                                  │  métriques Prometheus       │
                                  └──────────┬────────────────┘
                                             │ MySQL (monitoring)
                                             ▼
                                       [monitoring]
                                             ▲
                                             │ GET /internal/alerts
                                  ┌───────────────────────────┐
                                  │  PilotageService :8081       │
                                  │  enrichit alertes (pseudo    │
                                  │  via ProfilService), exécute │
                                  │  bans (rôle MODERATOR)       │
                                  └──────────┬────────────────┘
                                             │ MySQL (gestion_activite_db)
                                             ▼
                                    [gestion_activite_db]
                                             │
                                             │ webhook best-effort
                                             ▼
                                   [Serveur de jeu — simulé]

┌───────────────────────────────────────────────────────────┐
│  Prometheus :9090 → scrape /actuator/prometheus (4 services) │
│  Grafana :3001 → dashboards infra + business                │
└───────────────────────────────────────────────────────────┘
```

---

## Pourquoi cette forme (et pas un monolithe)

| Contrainte réelle                                          | Réponse architecturale                                                                     |
| ---------------------------------------------------------- | ------------------------------------------------------------------------------------------ |
| L'ingestion ne doit jamais bloquer le jeu                  | Kafka découple Ingestion (publish fire-and-forget) de Detection (consomme à son rythme)    |
| Les règles de détection évoluent en permanence             | Detection déployable seul, nouvelle règle sans toucher Ingestion ni Pilotage               |
| Un faux positif qui bannit coûte cher                      | Detection lève une alerte, jamais un ban ; Pilotage exige une action explicite `MODERATOR` |
| Chaque service ne doit pas attendre les autres pour écrire | Un schéma MySQL par service (avec l'exception documentée en 04-database.md / DETTE-01)     |

---

## Séparation des couches (par service, pattern identique sur les 4)

| Couche               | Fichier               | Responsabilité                                              |
| -------------------- | --------------------- | ----------------------------------------------------------- |
| **Controller**       | `*/controller/*.java` | Reçoit HTTP, délègue, retourne DTO                          |
| **Service**          | `*/service/*.java`    | Logique métier (règles de détection, calcul de statut, ban) |
| **DAO / Repository** | `*/dao/*.java`        | Accès BDD via `EntityManager` ou Spring Data JPA            |
| **Entity**           | `*/entity/*.java`     | Mapping table ↔ objet uniquement                            |

**Règle :** aucune règle métier dans un `Controller`. `DetectionService.analyzeLog()` et `PilotageService.executeBan()` concentrent toute la logique.

---

## Communication inter-services

| De        | Vers           | Mécanisme                         | Pourquoi                                                                           |
| --------- | -------------- | --------------------------------- | ---------------------------------------------------------------------------------- |
| Ingestion | Detection      | Kafka (topic `game-logs`)         | Découplage, absorbe les rafales sans bloquer le producteur                         |
| Pilotage  | Detection      | HTTP `GET /internal/alerts`       | Lecture ponctuelle à la demande du dashboard, pas un flux continu → REST suffit    |
| Pilotage  | Profil         | HTTP `GET /internal/profils/{id}` | Idem — résout le pseudo à l'affichage                                              |
| Pilotage  | Serveur de jeu | Webhook HTTP POST, best-effort    | Notification, pas critique — le ban reste valide même si le webhook échoue (BR-06) |

Les endpoints `/internal/**` sont `permitAll()` côté Spring Security : ils ne relaient pas le JWT du modérateur, car c'est un appel service-à-service interne au réseau Docker, pas exposé publiquement.

---

## Sécurité

| Réflexe                                     | Statut | Implémentation                                                                                                                                       |
| ------------------------------------------- | ------ | ---------------------------------------------------------------------------------------------------------------------------------------------------- |
| Secrets en variables d'env                  | ⚠️     | `jwt.secret` en dur dans `application.properties` en dev — à externaliser avant tout déploiement réel                                                |
| Mots de passe hashés                        | ✅     | BCrypt (`ProfilService`)                                                                                                                             |
| Auth JWT avec rôle embarqué                 | ✅     | `JwtTokenProvider.generateToken(username, role)`, claim `role` lu par chaque `JwtAuthenticationFilter`                                               |
| RBAC sur action sensible                    | ✅     | `POST /api/pilotage/ban` → `hasRole("MODERATOR")`                                                                                                    |
| RBAC sur lecture sensible                   | ❌     | `GET /api/pilotage/alerts` accessible à tout authentifié, pas seulement `MODERATOR` (DETTE-02)                                                       |
| CORS configuré                              | ✅     | Bean CORS explicite sur les 4 services                                                                                                               |
| Protection SQL injection                    | ✅     | JPA/Hibernate (requêtes préparées)                                                                                                                   |
| Endpoints internes non exposés publiquement | ⚠️     | `permitAll()` sur `/internal/**` — protégé par le réseau Docker interne, pas par une vérification applicative (ex. secret partagé service-à-service) |
| HTTPS                                       | ❌     | HTTP en dev uniquement, non traité (hors scope démo)                                                                                                 |

---

## Observabilité

- **Infra** (Micrometer → Prometheus, par défaut Spring Boot Actuator) : requêtes/sec, mémoire JVM, CPU, threads, latence p95 par endpoint
- **Métier** (ajouté explicitement) : `sentinel_alerts_total{rule, level}` incrémenté à chaque alerte, `sentinel_bans_total` incrémenté à chaque ban exécuté
- **Dashboard Grafana** structuré en 2 sections : panneaux business en haut (alertes par règle, total alertes/bans, répartition CRITICAL/WARNING), panneaux infra en dessous (le dashboard par défaut ne montrait que ces derniers avant refonte)

---

## Scalabilité prévue

**Aujourd'hui :** 1 broker Kafka, 1 instance par service, MySQL mono-instance : suffisant pour la démo et les tests de charge menés (1000+ événements).

**Prochaine étape si volumétrie réelle :** partitionner le topic `game-logs` par `playerId` (déjà utilisé comme clé Kafka dans `GameLogProducer.sendGameLog()`) pour paralléliser plusieurs instances de `DetectionService` sans perdre l'ordre par joueur : la fenêtre glissante headshot (BR-04) dépend de cet ordre.
