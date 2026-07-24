# 03 — Modèle Métier

## Rôles (RBAC)

| Rôle        | Description                                                                                               |
| ----------- | --------------------------------------------------------------------------------------------------------- |
| `PLAYER`    | Rôle par défaut à l'inscription (`ProfilService`). Aucun privilège de modération.                         |
| `MODERATOR` | Peut exécuter un ban. Rôle embarqué dans le claim JWT (`JwtTokenProvider.generateToken(username, role)`). |

### Matrice des permissions

| Action                                              | PLAYER                                | MODERATOR |
| --------------------------------------------------- | ------------------------------------- | --------- |
| S'inscrire / se connecter                           | ✅                                    | ✅        |
| Envoyer un log de jeu (`POST /api/ingest`)          | ✅ (authentifié)                      | ✅        |
| Voir la file d'alertes (`GET /api/pilotage/alerts`) | ⚠️ ✅ (voir DETTE-02)                 | ✅        |
| Bannir un joueur (`POST /api/pilotage/ban`)         | ❌ (403)                              | ✅        |
| Consulter un profil (`GET /internal/profils/{id}`)  | interne uniquement, pas de JWT relayé | —         |

**Note honnête :** la lecture des alertes n'est aujourd'hui pas restreinte à `MODERATOR` : seule l'action de ban l'est. N'importe quel joueur authentifié peut voir la file d'alertes du dashboard. C'est documenté comme dette (DETTE-02), pas caché.

---

## Règles Métier : Détection

Implémentées dans `DetectionService.java`, chacune productrice d'une alerte + d'une métrique Prometheus `sentinel_alerts_total{rule, level}`.

**BR-01 : Portée d'arme (`weapon_range`, CRITICAL)**
Un kill à l'arme `KNIFE` avec une distance déclarée supérieure à `KNIFE_MAX_RANGE_METERS = 5` est physiquement impossible → alerte.

**BR-02 Vitesse de déplacement (`speed_hack`, CRITICAL)**
Une vitesse déclarée supérieure à `MAX_HUMAN_SPEED_MPS = 15.0` m/s dépasse la vitesse de sprint humaine réaliste → alerte.

**BR-03 Ligne de vue (`wallbang`, CRITICAL)**
Un kill avec le flag `lineOfSight:false` signifie que le tir a traversé un obstacle qui aurait dû bloquer la trajectoire → alerte.

**BR-04 Ratio de headshots (`aimbot_suspicion`, WARNING)**
Fenêtre glissante des `HEADSHOT_WINDOW_SIZE = 10` derniers tirs par joueur (`Deque<Boolean>` en mémoire, clé = `playerId`). Si le ratio de headshots sur cette fenêtre dépasse `SUSPICIOUS_HEADSHOT_RATIO = 0.8` → alerte. Seule règle à fenêtre glissante — les 3 autres se déclenchent sur un événement isolé.

**BR-05 Une alerte ne bannit jamais seule.**
`DetectionService` ne fait qu'écrire dans `alerts` et incrémenter une métrique. Aucun appel vers `PilotageService` n'est déclenché automatiquement. Le ban exige une action explicite d'un modérateur authentifié avec le rôle `MODERATOR`.

**BR-06 Le ban reste valide même si le webhook jeu échoue.**
`PilotageService.executeBan()` enregistre la sanction en base (étape critique) puis tente un POST webhook vers le serveur de jeu en best-effort. Un échec du webhook est loggé mais n'annule pas la sanction déjà enregistrée — l'audit reste la source de vérité, pas la notification au jeu.

---

## Cycle de vie d'une alerte

```
[Événement de jeu simulé]
        │  POST /api/ingest (Ingestion, authentifié)
        ▼
┌───────────────────┐
│  game_logs (DB)    │  archivage brut (Ingestion)
└───────────────────┘
        │  publish Kafka (fire-and-forget)
        ▼
┌───────────────────┐
│   topic: game-logs │
└───────────────────┘
        │  consume (Detection)
        ▼
   règle déclenchée ? ── non ──▶ (rien, log ignoré)
        │ oui
        ▼
┌───────────────────┐
│   alerts (DB)       │  + métrique sentinel_alerts_total{rule,level}
└───────────────────┘
        │  GET /internal/alerts (Pilotage lit à la demande)
        ▼
   Dashboard modérateur (Angular)
        │  action manuelle MODERATOR
        ▼
┌───────────────────┐        ┌─────────────────────┐
│  sanctions (DB)     │──────▶│ webhook best-effort   │
└───────────────────┘        │ vers serveur de jeu   │
                              └─────────────────────┘
```

**Point clé :** il n'y a aucune transition automatique entre "alerte créée" et "joueur banni" — le passage par le dashboard et une décision humaine est obligatoire (BR-05).
