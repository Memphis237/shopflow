# REPONSES.md — Partie 0 : Mise en place

## Q0.1 — Pourquoi interdit-on de pousser directement sur `main` ? Donnez deux raisons, dont une qui concerne le travail en binôme.

On interdit les pushes directs sur `main` pour protéger la branche principale et éviter d’y intégrer des changements non vérifiés ou qui pourraient casser le projet. Le passage par une Pull Request permet de relire les modifications et de vérifier qu’elles fonctionnent avant de les fusionner.

En binôme, la Pull Request permet à l’autre étudiant de consulter les changements, de les comprendre, de donner son avis et de repérer d’éventuelles erreurs. Cela facilite la collaboration et évite que chacun modifie la branche principale sans contrôle.

## Q0.2 — La collection Bruno est faite de fichiers texte rangés dans le dépôt. Qu'est-ce que cela change pour la relecture d'une Pull Request ?

Comme les requêtes et les tests Bruno sont stockés sous forme de fichiers texte dans le dépôt, ils apparaissent directement dans la Pull Request. Le binôme peut donc relire précisément les URL, les méthodes HTTP, les paramètres, les corps des requêtes et les assertions des tests, voir les différences avec la version précédente et commenter les changements.

La collection est ainsi versionnée avec le code, ce qui rend les tests plus faciles à partager, à relire et à reproduire sur les deux machines.


## Partie 1

### Q1.1.2 — Résultats observés

Après avoir arrêté catalog-service, j'ai envoyé cinq fois une requête de création de commande depuis Bruno. Les cinq requêtes ont retourné le code HTTP 503 (Service Unavailable).

La première requête a pris 4,62 secondes, tandis que les suivantes ont répondu entre 100 et 201 ms. Cela montre que order-service tente de contacter catalog-service, mais que l'appel échoue puisque le catalogue est indisponible.

### Q1.1 — Catalogue lent

Avec un `readTimeout` de 2 secondes, chaque commande attend au maximum 2 secondes la réponse du catalogue. Si le catalogue est très lent, la requête échoue après ce délai.

Si 200 clients passent des commandes en même temps, les requêtes peuvent toutes attendre ces 2 secondes. Cela mobilise les ressources de `order-service` et peut le surcharger, ralentir les autres requêtes ou provoquer une saturation. Le problème du catalogue peut donc se propager au service de commandes.

### Q1.2 — Image du disjoncteur électrique

Le Circuit Breaker fonctionne comme un disjoncteur électrique : il protège `order-service` en coupant les appels vers `catalog-service` lorsque trop d'erreurs sont détectées. Il évite ainsi de continuer à solliciter un service indisponible et de surcharger les ressources.

Après une période d'attente, le disjoncteur passe en mode semi-ouvert (HALF-OPEN) et autorise quelques appels de test. Si ces appels réussissent, il se referme (CLOSED) et les appels normaux reprennent. Si les tests échouent, il s'ouvre à nouveau (OPEN) et bloque les appels.

### Q1.3
On place l'annotation dans CatalogGateway pour protéger uniquement l'appel au catalogue, sans prendre en compte les autres erreurs
liées à la création d'une commande.

### Q1.4
Un appel depuis la même classe ne passe pas par le proxy Spring. Le circuit breaker ne serait donc pas appliqué et le fallback
ne serait pas exécuté.

### Q1.5
Non, un produit inconnu est une erreur métier et non une panne du catalogue. Il faut donc ignorer l'exception
`com.shopflow.order.exception.InvalidOrderException`.

### Q1.6
Retenter un POST de paiement risque de débiter plusieurs fois le client si le premier paiement a réussi mais que sa réponse
a été perdue. Contrairement au GET, le POST n'est pas nécessairement idempotent.

### Q1.7
Le circuit breaker voit passer 3 tentatives pour une seule commande, car le Retry englobe le circuit breaker.
Si le circuit est ouvert, les appels sont bloqués sans contacter le catalogue.

### Q1.8
Non, il n'est pas nécessaire d'ouvrir une nouvelle Pull Request. On effectue les corrections sur la même branche, puis on fait
un git add, un git commit et un git push. La Pull Request est automatiquement mise à jour et le binôme
peut relire et approuver les modifications.


## Partie 2

### Q2.1
optional: permet de démarrer même si le Config Server est inaccessible. Le service risque de démarrer avec une configuration incomplète.
 
### Q2.2
La configuration est externalisée : on peut modifier les logs Feign  et redémarrer sans recompiler. À vérifier en local.

### Q2.3
Spring Cloud LoadBalancer utilise les instances connues par le client Eureka pour choisir une adresse au moment de l’appel Feign.

### Q2.4
Résultat attendu : les appels sont répartis entre les deux instances du catalogue (round-robin par défaut). À vérifier dans les logs après enregistrement des deux instances.

### Q2.5
lb:// indique que la Gateway utilise le load balancing pour résoudre le nom du service.

### Q2.6
Authentification, limitation du débit et journalisation des requêtes.

### Q2.7
Trois pull request faciliteraient la relecture et les tests de chaque brique, mais augmenteraient le nombre de fusions et la coordination entre les briques dépendantes.


## Partie 3

### Q3.1
La clé orderId dirige les événements d’une même commande vers la même partition, ce qui conserve leur ordre de publication.

### Q3.2
Une bibliothèque partagée couplerait les versions des services. Chaque service garde son record et respecte le contrat JSON.

### Q3.3
Inventory devrait appeler order-service pour récupérer les lignes, ce qui réintroduirait  un couplage synchrone et une dépendance à sa disponibilité.

### Q3.4
Un envoi avant le commit pourrait annoncer une commande dont la transaction est ensuite annulée. On publie après validation de la transaction.

### Q3.5
Le Transactional Outbox enregistre l’événement dans la même transaction que la commande. Un processus le publie ensuite dans Kafka avec des nouvelles tentatives en cas d’échec.

### Q3.6
Les groupes inventory et notification ont chacun leurs offsets et reçoivent tous les événements. Avec le même groupe, ils se partageraient les partitions et donc les messages.

### Q3.7
Non, order-service publie dans Kafka sans appeler inventory-service. Celui-ci peut traiter les événements à son redémarrage.

### Q3.8
--force-with-lease refuse d’écraser une branche distante qui a changé depuis la dernière référence connue, contrairement à --force.


## Partie 4

### Q4.1
La première étape compile avec le JDK et Gradle ; la seconde ne contient que le JRE et le JAR, donc elle est plus légère. Comparer les tailles réelles après construction avec `docker images` (mesure non effectuée).

### Q4.2
Compiler dans Docker rend la construction reproductible avec le JDK et le wrapper du projet, sans dépendre d'un JAR local potentiellement ancien.

### Q4.3
Chaque utilisateur ne peut accéder qu'à sa base. Cela empêche les accès directs aux données des autres services 
et préserve leur autonomie.

### Q4.4
Un seul serveur réduit les ressources et simplifie le TP. En production, il constitue un point de panne commun et 
peut créer une contention.

### Q4.5
Avec optional:, un service peut démarrer sans la configuration distante et utiliser des valeurs incorrectes. Si MySQL n'est pas prêt, la connexion JPA peut échouer. service_healthy attend que les dépendances répondent à 
leurs tests de santé avant le démarrage.

### Q4.6
Un nom de conteneur fixe doit être unique ; un port hôte fixe ne peut être occupé par deux instances. Sans ces contraintes, Compose peut créer plusieurs réplicas.

### Q4.7
docker compose Down supprime les conteneurs et réseaux mais conserve les volumes nommés. docker compose Down -v supprime aussi ces volumes et donc les données. H2 en mémoire perdait ses données à chaque arrêt, sans volume à gérer.

 ## Partie 5 — Bilan

### Q5.1 — Architecture finale

```mermaid
flowchart TD
    Client --> Gateway
    Gateway --> Catalog
    Gateway --> Order
    Gateway --> Inventory
    Gateway --> Payment
    Gateway --> Notification

    Order -->|Feign| Catalog
    Order -.-> Kafka
    Kafka -.-> Inventory
    Kafka -.-> Notification

    Gateway & Catalog & Order & Inventory & Payment & Notification --> Eureka
    Gateway & Catalog & Order & Inventory & Payment & Notification --> ConfigServer

    subgraph MySQL
        C[(catalog_db)]
        O[(order_db)]
        I[(inventory_db)]
        P[(payment_db)]
    end

    Catalog --> C
    Order --> O
    Inventory --> I
    Payment --> P
```

- Flèches continues : communications synchrones.
- Flèches pointillées : communications asynchrones.

### Q5.2

Utiliser Kafka pour maintenir une copie locale du catalogue dans order-service. On gagne en disponibilité, mais on perd la cohérence
immédiate des données.

### Q5.3

La partie 3 (Kafka), car même lorsque notification-service est arrêté, la création d'une commande dans Bruno retourne 201.
Les notifications sont traitées après son redémarrage.

