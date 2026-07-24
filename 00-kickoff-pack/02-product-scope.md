# 02 — Product Scope & MVP

## User Stories (MoSCoW)

### Must Have (MVP)

- En tant que **serveur de jeu**, je veux envoyer un événement (kill/tir) sans attendre la réponse de la détection afin de ne jamais ralentir le jeu.
- En tant que **système**, je veux détecter un tir à portée d'arme physiquement impossible (ex : couteau à 50m) afin de signaler une triche évidente.
- En tant que **modérateur**, je veux me connecter avec un compte JWT afin d'accéder au dashboard d'alertes.
- En tant que **modérateur**, je veux voir la liste des alertes avec le pseudo du joueur concerné afin d'enquêter.
- En tant que **modérateur**, je veux bannir un joueur signalé afin de le sanctionner.
- En tant que **product owner**, je veux un dashboard qui montre le volume d'alertes par règle et par niveau de gravité afin de suivre l'activité de triche réelle, pas juste la santé de l'infra.

### Should Have (v1 livré)

- En tant que **système**, je veux détecter une vitesse de déplacement supérieure au possible humain (speed hack) afin d'élargir la couverture au-delà des armes.
- En tant que **système**, je veux détecter un ratio de headshots anormal sur une fenêtre de tirs récents (aimbot) afin de repérer une triche progressive, pas juste un événement isolé.
- En tant que **système**, je veux détecter un kill sans ligne de vue valide (wallbang) afin de couvrir les tricheurs qui voient à travers les murs.
- En tant que **modérateur**, je veux que le ban déclenche un webhook best-effort vers le serveur de jeu afin que la sanction soit appliquée en jeu, pas seulement enregistrée en base.

### Could Have (v1+)

- En tant que **modérateur**, je veux consulter l'historique des sanctions d'un joueur afin de repérer la récidive.
- En tant que **product owner**, je veux exporter les alertes en CSV afin de les analyser hors dashboard.

### Won't Have (hors scope)

- Détection côté client (scan mémoire, kernel-level)
- Vrai serveur de jeu / matchmaking
- Cluster Kafka multi-broker haute disponibilité
- Authentification OAuth/SSO
- Détection par machine learning

---

## MVP — Scope IN / OUT

### IN

- 4 services Spring Boot indépendants (Ingestion, Detection, Pilotage, Profil)
- Pipeline Kafka réel : Ingestion publie, Detection consomme (pas d'appel HTTP direct entre les deux)
- 4 règles de détection actives, chacune avec sa métrique Prometheus dédiée
- Frontend Angular/PrimeNG : login, file d'alertes, ban avec confirmation, simulateur de scénarios de triche
- Ban réservé au rôle `MODERATOR` (vérifié côté `PilotageService`)
- Dashboard Grafana orienté métier (alertes par règle, bans, répartition CRITICAL/WARNING) en plus des métriques infra
- Validé par test de charge (1000+ événements simulés)

### OUT (volontaire, documenté)

- Intégration à un vrai serveur de jeu (webhook de ban en best-effort non testé en conditions réelles)
- Fenêtre glissante des headshots persistée (actuellement en mémoire, perdue au redémarrage de `DetectionService`)
- CI/CD automatisé sur ce repo
- Tests end-to-end frontend
- Isolation stricte des bases par service (voir DETTE-01)

---

## Definition of Done du MVP

- [ ] `docker compose up` lance toute la stack (4 services + Kafka + Zookeeper + MySQL + Prometheus + Grafana) sans erreur
- [ ] Un log simulé envoyé depuis le frontend traverse Ingestion → Kafka → Detection et l'alerte apparaît dans le dashboard en quelques secondes
- [ ] Un modérateur peut bannir un joueur signalé depuis l'UI ; un `PLAYER` non-modérateur reçoit 403 sur la même action
- [ ] Grafana affiche le volume d'alertes par règle avec du trafic réel, pas des valeurs figées
- [ ] Un test de charge (1000+ événements) passe sans erreur et les compteurs Prometheus reflètent le volume réel
