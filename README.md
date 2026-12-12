# CAR-HMS — Livrable 3

Application de gestion des randonnées du club Cairn, développée avec Angular, Kotlin/Spring Boot et PostgreSQL.

## Compiler et exécuter

Avec Docker Desktop démarré, ouvrir un terminal à la racine du projet :

```powershell
docker compose up --build -d
```

Cette commande compile et démarre l’application et ses dépendances.

- Application : http://localhost:4200
- Courriels de test dans Mailpit : http://localhost:8025

Pour arrêter l’application sans supprimer les données :

```powershell
docker compose down
```

## Comptes de test

| Rôle | Courriel | Mot de passe |
|---|---|---|
| Administrateur | admin@cairn.local | CairnDemo123! |
| Organisateur | organisateur@cairn.local | CairnDemo123! |
| Randonneur | randonneur@cairn.local | CairnDemo123! |

## Codes d’invitation

Chaque code peut servir une seule fois pour créer un compte :

- CAIRN-INVITATION-001
- CAIRN-INVITATION-002
- CAIRN-INVITATION-003

Un code déjà utilisé pendant les essais ne redevient pas disponible après un redémarrage.

## Tests

Avec JDK 21 installé et la base de données démarrée :

```powershell
.\gradlew.bat test integrationTest
```

## Déclencher les tâches manuellement

Connectez-vous comme administrateur, puis ouvrez **Administration** :

- **Fermer les randonnées arrivées à échéance** : traite les randonnées dont la date limite est atteinte.
- **Envoyer les rappels** : sélectionnez comme date d’exécution la veille de la randonnée visée.

Les courriels sont capturés dans Mailpit et ne sont pas livrés aux véritables boîtes courriel.
