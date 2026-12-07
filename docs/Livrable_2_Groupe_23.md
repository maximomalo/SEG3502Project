<div align="center">

# Livrable 2 : Domaine

## Système de gestion des événements de randonnée du Cairn (CAR-HMS)

**SEG3502 - Architecture et Conception de logiciels**

**Université d’Ottawa - Automne 2026**

**Professeur : Kalonji Kalala**

**Groupe 23**

**Nicola Baker - 300360908 - [GitHub](https://github.com/NicolaBaker)**

**Maxime Malouf - 300238380 - [GitHub](https://github.com/maximomalo)**

**4 décembre 2026**

</div>

---
## 1. Sommaire exécutif

Dans ce deuxième livrable, nous avons poursuivi la conception du système CAR-HMS qui permet au Club de randonnée Cairn de gérer les événements et les inscriptions des membres. Ce document s’adresse au professeur et aux personnes qui vont développer le projet, nous présentons nos hypothèses, nos choix de conception, les diagrammes du domaine et les réalisations des cas d’utilisation.

## 2. Description de l’équipe et des rôles

Pour ce deuxième livrable, nous avons séparé le travail en 2 parties égales. Nicola s’est occupé de la partie 1, soit le rapport et les diagrammes UML. Maxime s’est occupé de la partie 2, soit le code et l’implémentation du domaine.

| Membre | Travail effectué pour ce livrable | Contribution |
|---|---|---|
| Nicola Baker | Partie 1 : Rapport, hypothèses, décisions de conception, diagrammes de classes et diagrammes de séquence de niveau 1 et 2. | 50 % |
| Maxime Malouf | Partie 2 : Code Kotlin, implémentation du domaine, contrats Cucumber et tests. | 50 % |

Répartition du travail, nous avons choisi de séparer le travail de cette façon pour que chacun puisse se concentrer sur sa partie. Nous avons aussi travaillé ensemble pour nous assurer que les diagrammes et le code correspondent aux exigences du projet.

## 3. Hypothèses et décisions de conception

### 3.1 Hypothèses reprises du premier livrable

Nous avons conservé les hypothèses de départ parce qu’elles expliquent plusieurs règles. Nous les avons utilisées comme points de comparaison avec nos diagrammes.

| ID | Hypothèse |
|---|---|
| H1 | Un code d’invitation fonctionne une seule fois. Nous le marquons comme utilisé seulement quand le compte est bien créé. |
| H2 | Un randonneur ne peut pas avoir 2 inscriptions actives pour la même randonnée. Après une annulation, il peut se réinscrire si les conditions le permettent. |
| H3 | Une randonnée complète reste affichée parce qu’un membre peut quand même rejoindre la liste d’attente. |
| H4 | Nous conservons les randonnées et les inscriptions annulées pour garder un historique et préparer les rapports. |
| H5 | Les rappels partent à une heure fixe la veille de la randonnée, selon l’heure d’Ottawa-Gatineau. |
| H6 | Si la Commission de la capitale nationale ne répond pas, nous utilisons les dernières informations enregistrées. S’il manque des informations sur un sentier, nous ne pouvons pas créer de randonnée sur ce sentier. |
| H7 | Avant de donner une place à quelqu’un sur la liste d’attente, nous vérifions encore son admissibilité. Sinon, nous passons à la personne suivante. |
| H8 | Les administrateurs voient seulement les renseignements personnels nécessaires à la gestion. Les autres randonneurs n’ont pas accès aux coordonnées privées. |
| H9 | Le club distribue les codes d’invitation en dehors de CAR-HMS. Le système sert à les vérifier. |
| H10 | CAR-HMS suit le statut d’adhésion mais ne gère pas les paiements, les renouvellements ou l’adhésion au club elle-même. |
| H11 | Un membre peut choisir une randonnée de son niveau, plus facile, ou d’un niveau au-dessus. Les niveaux sont débutant, intermédiaire, avancé et expert. |
| H12 | Une certification qui expire le jour d’une randonnée reste valide jusqu’à la fin de cette journée. |
| H13 | Pour les changements automatiques, nous enregistrons le système comme responsable. |
| H14 | Le nombre de participants dans les rapports correspond aux inscriptions confirmées des randonnées non annulées, pas aux présences sur place. |
| H15 | Si un courriel ne part pas, nous gardons le message pour pouvoir réessayer sans annuler l’action principale. |
| H16 | La date limite d’inscription doit être dans les 14 jours avant la randonnée, ne pas dépasser son début et ne pas être passée au moment de la création. |

### 3.2 Décisions de conception proposées dans nos diagrammes

| ID | Décision proposée | Explication dans nos mots | Diagrammes concernés |
|---|---|---|---|
| D1 | Séparer le domaine en 7 sous-domaines | Cela permet de garder ensemble les classes qui servent au même travail et de réduire les dépendances. | Diagrammes de classes 01 à 07 |
| D2 | Utiliser des racines d’agrégat dont Randonnée, Inscription et Randonneur | Nous voulons que les changements passent par un objet principal qui protège les règles de son ensemble. | Diagrammes 01, 02, 03 |
| D3 | Référencer les autres agrégats par leur identifiant | Cela évite de relier directement toutes les entités et facilite la séparation du domaine. | Diagrammes 01, 02, 03, 04 |
| D4 | Passer par des façades de sous-domaine | Les commandes applicatives peuvent ainsi appeler le domaine sans connaître tous ses détails. | CU-01 à CU-11 concernés |
| D5 | Utiliser des fabriques et des dépôts | Les fabriques préparent les nouveaux objets et les dépôts servent à retrouver ou enregistrer les objets. | Modèle et séquences |
| D6 | Émettre des événements de domaine après les modifications | Cela permet de représenter les faits, par exemple une inscription confirmée ou une randonnée annulée. | Séquences de niveau 2 |
| D7 | Conserver des éléments d’historique pour les statuts | Nous voulons pouvoir retrouver les modifications et répondre aux besoins de traçabilité. | Diagrammes 01 et 02 |
| D8 | Garder les notifications indépendantes des actions principales | Si le service de courriel échoue, la modification métier ne doit pas être perdue. | Diagramme 05 et CU-09 |
| D9 | Faire une vérification d’admissibilité avant une promotion en liste d’attente | Un membre qui n’a plus le droit de participer ne doit pas recevoir une place. | CU-06 |
| D10 | Séparer la lecture de rapport des changements métier | La consultation d’un rapport ne doit pas modifier les données. | Diagramme 06 |

Nous avons aussi considéré le cas où plusieurs randonneurs essaient de prendre la dernière place disponible. Notre conception doit permettre de vérifier les places restantes avant de confirmer une inscription pour éviter de dépasser la capacité maximale d'une randonnée.

## 4. Modèle du domaine

Nous avons séparé le système en plusieurs sous-domaines pour mieux organiser les classes. Dans nos diagrammes nous avons identifié les entités, les objets-valeurs et les racines d’agrégat. Nous avons aussi ajouté les relations et les multiplicités pour montrer comment les classes sont liées entre elles.

Chaque diagramme est affiché en image directement dans le rapport. Nous avons aussi ajouté un lien vers le fichier .puml pour consulter le code PlantUML (pour voir le diagramme comme une image, il faut le rendre avec PlantUML dans VS Code ou exporter le .puml en PNG).

### 4.1 Gestion des randonnées - cœur

Diagramme : 
[`01-gestion-randonnees.puml`](../diagrammes/classes/01-gestion-randonnees.puml) ![alt text](image-26.png)

Ce diagramme montre comment nous avons organisé les informations des randonnées, comme le sentier, la date, le nombre de places et le statut. Nous gardons aussi un historique des changements pour savoir ce qui a été modifié, quand et par qui. Le sentier et l’organisateur sont liés à la randonnée par leurs identifiants.

### 4.2 Gestion des inscriptions - cœur

Diagramme : [`02-gestion-inscriptions.puml`](../diagrammes/classes/02-gestion-inscriptions.puml) ![alt text](image-2.png)

Ce diagramme montre comment les inscriptions aux randonnées sont organisées. Chaque inscription est liée à un randonneur et à une randonnée avec leurs identifiants. Le statut permet de savoir si une personne est inscrite, en attente ou si elle a annulé son inscription. Nous utilisons aussi une liste d'attente pour garder l'ordre des demandes et donner une place à la prochaine personne admissible lorsqu'une place se libère.

### 4.3 Gestion des randonneurs - support

Diagramme : [`03-gestion-randonneurs.puml`](../diagrammes/classes/03-gestion-randonneurs.puml) ![alt text](image-3.png)

Ce diagramme montre comment nous avons organisé les informations des randonneurs. Chaque randonneur possède un profil avec son nom, son courriel, son niveau et son statut d'adhésion. Nous avons aussi ajouté les contacts d'urgence, la décharge et les certifications pour les organisateurs. Le code d'invitation est séparé du profil pour vérifier qu'il est valide et qu'il n'a pas déjà été utilisé lors de la création d'un compte.

### 4.4 Gestion des sentiers - support

Diagramme : [`04-gestion-sentiers.puml`](../diagrammes/classes/04-gestion-sentiers.puml) ![alt text](image-27.png)

Ce diagramme montre comment nous avons organisé les informations des sentiers. Nous utilisons les données de la Commission de la capitale nationale pour connaître le nom, la difficulté et les périodes d'ouverture des sentiers. Nous gardons aussi les dernières informations enregistrées pour pouvoir les utiliser si le service ne fonctionne pas. Avant de créer une randonnée, le système vérifie si le sentier est accessible et si les randonnées sont permises.

### 4.5 Notifications et rappels - support

Diagramme : [`05-notifications-rappels.puml`](../diagrammes/classes/05-notifications-rappels.puml) ![alt text](image-5.png)

Ce diagramme montre comment le système gère les notifications et les rappels envoyés aux randonneurs. Chaque notification contient les informations du message et son statut. Le système permet d’envoyer des courriels de confirmation, d’annulation et des rappels avant les randonnées. Il utilise aussi un service météo pour avertir les randonneurs si de la pluie ou de la neige est prévue. Si un courriel ne peut pas être envoyé, le système garde le message pour réessayer plus tard, sans annuler l’inscription ou l’annulation déjà enregistrée.

### 4.6 Rapports d’utilisation - support

Diagramme : [`06-rapports-utilisation.puml`](../diagrammes/classes/06-rapports-utilisation.puml) ![alt text](image-6.png)

Ce diagramme montre comment le système génère les rapports d’utilisation des sentiers. L’administrateur choisit un sentier et une période pour voir le nombre de randonnées, de participants confirmés et de randonnées annulées. Le rapport permet de consulter les statistiques sans modifier les données du système.

### 4.7 Authentification et autorisation - générique

Diagramme : [`07-authentification-autorisation.puml`](../diagrammes/classes/07-authentification-autorisation.puml) ![alt text](image-7.png)

Ce diagramme montre comment le système gère les comptes et les connexions. Chaque utilisateur possède un compte avec des rôles qui déterminent ce qu’il peut faire. Le système utilise aussi les sessions pour gérer les connexions et les déconnexions.

### 4.8 Vérification de nos diagrammes de classes

Nous avons vérifié que nos diagrammes respectent les concepts du projet comme les entités, les objets-valeurs et les agrégats. Nous avons aussi vérifié les relations, les multiplicités et les identifiants.

## 5. Réalisations des cas d’utilisation

Pour chaque cas d’utilisation demandé nous avons fait 2 diagrammes de séquence. Le niveau 1 montre comment la commande est envoyée à la bonne façade. Le niveau 2 montre les étapes plus en détail comme la vérification des conditions, la recherche des données, la création ou la modification des objets et l’enregistrement des changements.

Nous n’avons pas fait de diagrammes pour Se connecter (CU-03), Se déconnecter (CU-04) et Générer un rapport d’utilisation des sentiers (CU-12), car ils ne sont pas demandés dans les consignes du livrable 2.

### 5.1 CU-01 - Parcourir les randonnées

- **Niveau 1 :** [`CU-01-niveau-1.puml`](../diagrammes/sequences/CU-01-niveau-1.puml) 

![alt text](image-8.png)
- **Niveau 2 :** [`CU-01-niveau-2.puml`](../diagrammes/sequences/CU-01-niveau-2.puml) 

![alt text](image-9.png)

Ce cas d'utilisation permet au visiteur ou au randonneur de consulter les randonnées disponibles et de faire une recherche selon certains critères. Le niveau 1 montre comment la demande passe par la façade. Le niveau 2 montre comment le système récupère les randonnées et les informations des sentiers pour afficher les résultats. Aucune donnée n'est modifiée.

### 5.2 CU-02 - Enregistrer un randonneur

- **Niveau 1 :** [`CU-02-niveau-1.puml`](../diagrammes/sequences/CU-02-niveau-1.puml) 

![alt text](image-10.png)
- **Niveau 2 :** [`CU-02-niveau-2.puml`](../diagrammes/sequences/CU-02-niveau-2.puml) 

![alt text](image-11.png)

Ce cas d'utilisation permet à un membre de créer son compte avec un code d'invitation. Le niveau 1 montre comment la demande est envoyée à la façade. Le niveau 2 montre les vérifications du code, du courriel et des informations du membre avant de créer le compte. Si tout est valide, le système enregistre le randonneur et marque le code d'invitation comme utilisé. Sinon, le compte n'est pas créé.

### 5.3 CU-05 - S’inscrire à une randonnée

- **Niveau 1 :** [`CU-05-niveau-1.puml`](../diagrammes/sequences/CU-05-niveau-1.puml)

![alt text](image-12.png)
- **Niveau 2 :** [`CU-05-niveau-2.puml`](../diagrammes/sequences/CU-05-niveau-2.puml)

![alt text](image-13.png)

Ce cas d'utilisation permet à un randonneur de s'inscrire à une randonnée. Le niveau 1 montre comment la demande passe par la façade. Le niveau 2 montre comment le système vérifie si le randonneur peut s'inscrire, s'il respecte la date limite et s'il n'est pas déjà inscrit. S'il reste des places, son inscription est confirmée. Sinon, il est ajouté à la liste d'attente. Le système enregistre ensuite l'inscription et envoie une notification.

### 5.4 CU-06 - Annuler une inscription

- **Niveau 1 :** [`CU-06-niveau-1.puml`](../diagrammes/sequences/CU-06-niveau-1.puml)

![alt text](image-14.png)
- **Niveau 2 :** [`CU-06-niveau-2.puml`](../diagrammes/sequences/CU-06-niveau-2.puml)

![alt text](image-15.png)

Ce cas d'utilisation permet à un randonneur d'annuler son inscription. Le niveau 1 montre comment la demande passe par la façade. Le niveau 2 montre comment le système vérifie si l'annulation est possible et enregistre le changement. Si une place se libère, le système vérifie la liste d'attente pour donner la place à la première personne qui respecte encore les conditions. Il met ensuite à jour les inscriptions et les positions dans la liste d'attente.

### 5.5 CU-07 - Mettre à jour un randonneur

- **Niveau 1 :** [`CU-07-niveau-1.puml`](../diagrammes/sequences/CU-07-niveau-1.puml)

![alt text](image-16.png)
- **Niveau 2 :** [`CU-07-niveau-2.puml`](../diagrammes/sequences/CU-07-niveau-2.puml)

![alt text](image-17.png)

Ce cas d'utilisation permet à un randonneur de modifier les informations de son profil. Le niveau 1 montre comment la demande passe par la façade. Le niveau 2 montre comment le système vérifie les permissions avant d'enregistrer les changements. L'administrateur peut aussi modifier le statut d'adhésion et ajouter des certifications. Si l'utilisateur n'a pas les droits nécessaires, la modification est refusée.

### 5.6 CU-08 - Fermer une randonnée

- **Niveau 1 :** [`CU-08-niveau-1.puml`](../diagrammes/sequences/CU-08-niveau-1.puml)

![alt text](image-18.png)
- **Niveau 2 :** [`CU-08-niveau-2.puml`](../diagrammes/sequences/CU-08-niveau-2.puml)

![alt text](image-19.png)

Ce cas d'utilisation permet au système de fermer automatiquement une randonnée lorsque la date limite est atteinte. Le niveau 1 montre comment la demande passe par la façade. Le niveau 2 montre comment le système vérifie la date avant de changer le statut de la randonnée. Une fois fermée, les inscriptions et les annulations ne sont plus possibles.

### 5.7 CU-09 - Envoyer un rappel de randonnée

- **Niveau 1 :** [`CU-09-niveau-1.puml`](../diagrammes/sequences/CU-09-niveau-1.puml)

![alt text](image-20.png)
- **Niveau 2 :** [`CU-09-niveau-2.puml`](../diagrammes/sequences/CU-09-niveau-2.puml)

![alt text](image-21.png)

Ce cas d'utilisation permet au système d'envoyer automatiquement un rappel la veille d'une randonnée. Le niveau 1 montre comment la demande passe par la façade. Le niveau 2 montre comment le système trouve les randonnées du lendemain, les participants confirmés et les prévisions météo. Il prépare ensuite les rappels et les envoie par courriel. Si un courriel ne fonctionne pas, le système le garde pour réessayer plus tard.

### 5.8 CU-10 - Créer une randonnée

- **Niveau 1 :** [`CU-10-niveau-1.puml`](../diagrammes/sequences/CU-10-niveau-1.puml)

![alt text](image-22.png)
- **Niveau 2 :** [`CU-10-niveau-2.puml`](../diagrammes/sequences/CU-10-niveau-2.puml)

![alt text](image-23.png)

Ce cas d'utilisation permet à un organisateur de créer une nouvelle randonnée. Le niveau 1 montre comment la demande passe par la façade. Le niveau 2 montre comment le système vérifie la certification de l'organisateur, le sentier, les dates et le nombre de places. Si tout est correct, la randonnée est créée et enregistrée. Sinon, le système refuse la création.

### 5.9 CU-11 — Annuler une randonnée

- **Niveau 1 :** [`CU-11-niveau-1.puml`](../diagrammes/sequences/CU-11-niveau-1.puml)

![alt text](image-24.png)
- **Niveau 2 :** [`CU-11-niveau-2.puml`](../diagrammes/sequences/CU-11-niveau-2.puml)

![alt text](image-25.png)

Ce cas d'utilisation permet à un organisateur ou à un administrateur d'annuler une randonnée. Le niveau 1 montre comment la demande passe par la façade. Le niveau 2 montre comment le système vérifie si la personne a le droit d'annuler la randonnée et si elle n'a pas encore commencé. Si tout est correct, la randonnée et les inscriptions sont annulées. Le système envoie ensuite une notification aux participants pour les informer de l'annulation.

### 5.10 Vérifications générales des séquences

Nous avons vérifié que les diagrammes de niveau 2 montrent plus de détails que ceux du niveau 1. Nous avons aussi vérifié que les changements sont représentés par des événements de domaine et que les erreurs sont bien gérées. Les opérations doivent aussi correspondre à notre code.

## 6. Déclaration d’utilisation de l’IA générative

Pour ce travail nous avons utilisé Chatgpt GPT-6 pour corriger les fautes d’orthographe de grammaire et améliorer certaines phrases de notre rapport afin que le texte soit plus clair.

Pour le code nous avons aussi utilisé Chatgpt lorsque nous avions des erreurs que nous ne comprenions pas. Il nous a aidés à trouver les problèmes et à proposer des corrections. Nous avons ensuite vérifié les solutions et testé le code pour nous assurer que tout fonctionnait.


Aussi onta a intégré le code progressivement et vérifié sa compilation avec Gradle. Nous avons ensuite exécuté les scénarios séparément, puis l’ensemble des tests avec .\gradlew.bat clean test, qui s’est terminé avec succès.
## 7. Références

1. Kalala, K. (2026). *Système de gestion des événements de randonnée du Cairn (CAR-HMS) – Document des exigences initiales, CAR-Req-01*. Université d’Ottawa. Référence déjà indiquée dans notre livrable 1.
2. Université d’Ottawa. (2026). *SEG3502 – Projet de l’automne 2026 : Livrable 2 – Domaine*. Énoncé du travail.
3. Somé, S. (2026). *Vue de Concurrence* et *Vue de Déploiement*. Supports de cours fournis. Ces notes portent sur des vues architecturales.
4. PlantUML. (2026). Documentation officielle de PlantUML. https://plantuml.com/fr/ Utilisée pour créer les diagrammes de classes et les diagrammes de séquence UML.

## 8. Bonus : intégration continue


