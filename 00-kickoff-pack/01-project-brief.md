# 01 — Project Brief

**Projet :** Sentinel : Détection anti-triche temps réel pour jeu vidéo
**Date :** 22 mai 2026
**Auteur :** Mustapha Said

---

## Problème

Un jeu multijoueur en ligne encaisse en permanence des tentatives de triche (aimbot, speed hack, tirs à travers les murs). Deux approches naïves échouent en pratique :

- **Détecter en synchrone** (le serveur de jeu attend la réponse d'un moteur de détection avant de valider une action) : un pic de trafic ou une règle un peu lourde ralentit directement l'expérience de jeu.
- **Bannir automatiquement sur un seul signal** : un faux positif (lag, mauvaise sync réseau) bannit un joueur légitime : dégât de réputation et perte de confiance.

Conséquences si non traité :

- La triche dégrade l'expérience des joueurs légitimes et la rétention
- Sans monitoring orienté métier, personne ne sait si le système de détection sert à quelque chose (on ne voit que du CPU/RAM, pas le volume de triche détecté)
- Sans séparation détection / sanction, un bug dans une règle peut bannir en masse des joueurs innocents

## Cible

Équipe Trust & Safety d'un studio (modérateurs qui traitent les signalements) + équipe backend qui opère le système. Pas un joueur final.

## Contexte et contraintes

- Projet personnel solo, pas de vrai serveur de jeu : la télémétrie (kills, tirs) est simulée depuis un frontend de démo
- Environnement Docker Compose mono-hôte (pas de cluster Kafka multi-broker, pas de Kubernetes)
- Pas de données personnelles sensibles réelles — pseudos et mots de passe de test uniquement

## Ce que ce projet N'est PAS

- Un anti-cheat côté client (scan mémoire, protection kernel-level, anti-debugging)
- Un vrai serveur de jeu ou un système de matchmaking
- Un cluster Kafka production (réplication, partitionnement multi-broker)
- Un système de détection par machine learning — les règles sont des seuils métier explicites, pas un modèle entraîné

## Definition of Done (projet)

Le projet est considéré comme livré quand :

1. Un événement de jeu simulé traverse réellement Ingestion → Kafka → Detection (pas un appel direct déguisé)
2. Une des 4 règles de détection se déclenche et l'alerte apparaît dans le dashboard modérateur en quelques secondes
3. Un modérateur peut bannir le joueur signalé depuis l'interface, action tracée (qui, quand, pourquoi)
4. Un dashboard Grafana montre le volume d'alertes par règle et le nombre de bans — pas seulement la santé infra des services
