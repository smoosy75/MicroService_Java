# ADR-002 — Detection sépare "signaler" de "sanctionner"

**Date :** 22 mai 2026
**Statut :** Décidé

---

## Contexte

Une règle de détection identifie un comportement suspect. Faut-il que le service qui détecte soit aussi celui qui bannit ?

## Options considérées

**Option A : Detection bannit directement**

- Avantage : boucle fermée, réaction immédiate à la triche détectée
- Risque : un faux positif (lag réseau, désync client) bannit un joueur légitime sans intervention humaine ; toute règle bugguée devient un bug de bannissement de masse

**Option B : Detection signale, un service distinct (Pilotage) décide**

- Avantage : point de contrôle humain avant toute conséquence ; une règle buggée produit des alertes bruyantes, pas des bans
- Risque : latence entre détection et sanction (le temps qu'un modérateur regarde le dashboard) ; la triche n'est pas bloquée en temps réel

## Décision

**Option B : séparation stricte Detection / Pilotage**

## Justification

Le brief pose explicitement qu'un faux positif est coûteux (voir `01-project-brief.md`). Les 4 règles actuelles sont des seuils simples (distance, vitesse, ratio); assez robustes pour signaler, pas assez pour justifier une sanction automatique sans recours. Séparer les deux services rend cette garantie structurelle plutôt que déclarative : même un bug qui ferait déclencher `DetectionService` en boucle ne peut techniquement pas bannir qui que ce soit, parce que `DetectionService` n'a ni le rôle, ni l'appel réseau vers `PilotageService.executeBan()`.

## Conséquences

- `POST /api/pilotage/ban` est le seul point d'entrée pour un ban, protégé par `hasRole("MODERATOR")`
- `DetectionService` n'a aucune dépendance sortante vers `PilotageService` : la séparation est vérifiable en lisant les imports, pas seulement en confiance
- Contrepartie assumée : un tricheur détecté reste en jeu jusqu'à l'action d'un modérateur — pas de kick/ban automatique même sur alerte `CRITICAL`
