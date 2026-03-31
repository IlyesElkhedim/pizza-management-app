# Sources de code pour les TP TIW - Intergiciels et Services 2025-2026

Les différentes versions du code seront dans les branches nommées en fonction des TPs.

## Ce qui change au TP5

### Nouveaux projets

- projet messaging : doit tourner tel quel
- projet client : à adapter à votre code (voir plus bas)

### Nouveaux fichiers à rajouter aux projets existants

- projet root -> `prometheus.yml` : sera utilisé pour faire de la supervision du broker RabbiMQ (export de métriques)
- projet pizzas -> `tiw.is.pizzas.handlers.CommandHandler` : à adapter à votre code (composant de l'annuaire qui dépend de `CommandRepository`)
- projet pizzas -> `test/resources/logback-test.xml` (remplace `src/main/resources/logback.xml`)
- projet pizzas -> `tiw.is.pizzas.dto.OrderedPizzaDto` : représente une pizza à préparer ; uniquement échangé par message AMQP entre pizzaiolo et `CommandHandler`

### Fichiers existants modifiés qui doivent être adaptés dans votre code

- projet root -> `docker-compose.yaml` : ajouté un broker RabbitMQ + une chaîne d'outils de monitoring : Prometheus & Grafana 
- projet root -> `pom.xml` : rajouté les projets messaging et client en tant que modules + dépendance à RabbitMQ
- projet root -> `checkstyle.xml` : parce que bon...
- projet pizzas -> `pom.xml` : rajouté la dépendance au projet messaging
- projet pizzas -> `tiw.is.pizzas.entities.Command` : rajouté un booléen `pickedUp` et ses accesseurs
- projet pizzas -> contrôleurs : j'ai rajouté des commentaires devant les nouvelles méthodes + fourni les méthodes `process()`
- projet pizzas -> `tiw.is.pizzas.handlers.CommandService` :
  - dépend de `CommandHandler`
  - commentaires pour signaler les nouvelles méthodes appelées par les contrôleurs
  - commentaire pour signaler une méthode modifiée (changement du workflow de validation)

### Fonctionnement du projet `client`

- classe `App` : crée un serveur, le passe en paramètre à la classe `Client` et lance le scénario général dans la classe `Client` 
- classe `Client` : déroule le scénario général en appelant les méthodes `runScenario()` des acteurs
  - ces méthodes se déroulent dans des threads séparées
  - le deuxième paramètre indique si l'appel est bloquant (on attend la fin du scénario) ou pas
- package `actor` : définit les fonctionnalités offertes (scénarios) par les acteurs
  - les scénarios sont définis sous forme d'`AtomicFunction`s (voir plus bas)
  - un scénario est lié à l'interrogation d'une méthode du serveur
  - l'interrogation d'un serveur positionne les paramètres et appelle la méthode `process()` ; il faudra probablement retirer le paramètre `transactional`
  - la classe `Scenario` représente la façon d'exécuter une tâche : elle crée une thread à partir d'une `AtomicFunction` et l'exécute
  - mais la classe `Scenario` est dans le package `actor` plutôt que `task` car elle expose des méthodes package-private
  (on ne veut pas pouvoir exécuter des tâches "en dehors" des acteurs) 
- classe `tiw.is.client.task.AtomicFunction`
  - annotée avec `@FunctionalInterface` pour définir une lambda function qui correspond à une tâche
  - expose une méthode qui permet de l'exécuter (`apply()`)
  - la méthode `andThen()` n'est pas utilisée

## Réponse aux questions

### 1. Quel type d'exchange avez-vous utilisé ?

Nous avons utilisé un exchange de type "direct" pour router les messages entre le client et le gestionnaire de commandes. 
Cela permet de diriger les messages vers des files d'attente spécifiques en fonction de la clé de routage, qui correspond ici à l'identifiant de la commande.

### 2. Quelles instructions avez-vous utilisées côté producer et consumer pour mettre en place ce routage ?

- Côté producer (le CommandHandler), nous avons utilisé la méthode `basicPublish` de la classe `Channel` pour envoyer les messages à l'exchange avec une clé de routage spécifique.
- Côté consumer (le Pizzaiolo), nous avons utilisé la méthode `queueBind` pour lier la file d'attente du pizzaiolo à l'exchange avec la même clé de routage, afin de recevoir uniquement les messages qui lui sont destinés.

### 3. Combien de topics avez-vous mis en place (3 ou 4) ? Quels sont les avantages de ce choix sur l'autre ?

Nous avons mis en place 2 topics : un pour les pizzas a préparer et un pour les pizzas prête.

### 4. Quel fonctionnement / mécanisme avez-vous utilisé ?

J'ai mis en place une queue pour gérer l'annonce d'une pizza en fanout (ANNOUNCE_PIZZA)
Une queue en topic exchange pour gérer le claim d'une pizza par un pizzaiolo (CLAIM_PIZZA)
Et une queue pour gérer l'assignation d'une pizza après le claim (ASSIGN_PIZZA)

### 6. Décrivez et collez une image d'un dashboard Grafana qui monitore les différentes informations indiquées en 6.1.

![Dashboard Grafana](graphes.png)

### 7. Proposez une solution (sans l'implémenter) permettant d'améliorer les KPI de la pizzéria.

Pour améliorer les KPI de la pizzéria, nous pourrions implémenter un système de priorisation des commandes. 
Cela permettrait de traiter en priorité des commandes "urgentes" par exemple : 
- Client VIP
- Commandes ayant dépassé un certain temps d'attente
- Commandes spéciales, etc...
