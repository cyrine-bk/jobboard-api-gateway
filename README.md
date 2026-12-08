# 💼 JobBoard - Plateforme de Recrutement en Microservices

## 📝 Description du Projet

**JobBoard** est une plateforme de recrutement conçue selon une architecture microservices : gestion des candidats, des offres d'emploi, des candidatures, des entretiens et des notifications.

Dans le cas d'une montée en charge, chaque microservice peut être lancé en **plusieurs instances**. Il faut alors un **registre** de toutes les instances disponibles pour répartir la charge entre elles. C'est le rôle de **Netflix Eureka** : chaque microservice s'y enregistre au démarrage, puis les services se retrouvent grâce à leur **nom** (`spring.application.name`) au lieu d'une adresse écrite en dur.

Comme Eureka expose une **API REST**, des microservices écrits dans des langages différents (Java, JavaScript, Python) peuvent tous s'y enregistrer. C'est le cas de notre projet.

## 🎯 Atelier 1 : Implémentation « Eureka server »

### Objectifs
- ✅ Créer un serveur de découverte **Eureka**.
- ✅ Enregistrer les microservices Spring Boot **Candidat**, **Job** et **Candidature** comme clients Eureka.
- ✅ Instancier un microservice plusieurs fois et observer ses instances dans Eureka.
- ✅ Enregistrer les microservices **Node.js** (Meeting) et **Python** (Notification) dans Eureka.

## 🏗️ Architecture Globale

L'architecture repose sur les technologies suivantes :

- **Eureka Server** (Spring Cloud Netflix) pour la découverte de services.
- **Spring Boot** pour les microservices Candidat, Job et Candidature.
- **Node.js / Express** avec `eureka-js-client` pour le microservice Meeting.
- **Python / FastAPI** avec `py-eureka-client` pour le microservice Notification.
- **H2** et **MySQL** pour la persistance des données.

### Découpage des Microservices

| Microservice | Technologie | Port(s) | Base de données | Nom dans Eureka |
|---|---|---|---|---|
| **Eureka Server** (`discovery`) | Spring Boot | 8761 | – | – |
| **API Gateway** (`gateway`) | Spring Cloud Gateway | 8888 | – | `GATEWAY` |
| **Candidat** | Spring Boot | 8081 | H2 (en mémoire) | `CANDIDAT` |
| **Job** | Spring Boot | 8082 | MySQL | `JOB` |
| **Candidature** | Spring Boot | 8085 | – | `CANDIDATURE` |
| **Meeting** | Node.js / Express | 8083, 8093 | – | `MEETING` |
| **Notification** | Python / FastAPI | 8084, 8094 | – | `NOTIFICATION` |

## ⚙️ Configuration Eureka

### 🧭 Serveur Eureka (`discovery`)
- Dépendance `spring-cloud-starter-netflix-eureka-server`.
- Annotation `@EnableEurekaServer` sur la classe principale.
- `application.properties` :
  ```properties
  spring.application.name=discovery
  server.port=8761
  eureka.client.register-with-eureka=false
  eureka.client.fetch-registry=false
  ```

### ☕ Clients Spring Boot (Candidat, Job, Candidature)
- Dépendance `spring-cloud-starter-netflix-eureka-client` (avec la BOM Spring Cloud).
- Annotation `@EnableDiscoveryClient` sur la classe principale.
- `application.properties` :
  ```properties
  eureka.client.service-url.defaultZone=http://localhost:8761/eureka
  eureka.client.register-with-eureka=true
  eureka.client.fetch-registry=true
  eureka.instance.prefer-ip-address=true
  ```

### 🟩 Client Node.js (Meeting)
- Dépendance `eureka-js-client`.
- Enregistrement sous le nom `MEETING` au démarrage de l'application.
- Port lu dans la variable d'environnement `PORT`, ce qui permet de lancer plusieurs instances.

### 🐍 Client Python (Notification)
- Dépendance `py-eureka-client` dans `requirements.txt`.
- Enregistrement sous le nom `NOTIFICATION` au démarrage de FastAPI (événement `lifespan`), avec l'URL `http://localhost:8761/eureka`.
- Arrêt du client Eureka (désinscription) à l'arrêt de l'application.
- Port lu dans la variable `PORT` ou dans l'argument `--port` d'uvicorn, ce qui permet de lancer plusieurs instances.

## 📸 Dashboard Eureka

Les cinq microservices sont enregistrés en même temps, avec **deux instances de MEETING** (8083, 8093) et **deux instances de NOTIFICATION** (8084, 8094).

![Dashboard Eureka](documentation/captures/eureka-dashboard.png)

## 🩺 Atelier 2 : Observabilité avec Spring Boot Actuator

Eureka ne connaît que le **heartbeat** de chaque instance : si la base MySQL de Job tombe, le processus tourne toujours et l'instance reste UP. **Spring Boot Actuator** expose l'état interne d'un microservice (santé, informations, métriques) sous `/actuator`. Relié à Eureka, il fait remonter la **vraie santé** du service dans l'annuaire.

### Objectifs
- ✅ Ajouter **Spring Boot Actuator** à Candidat, Job et Candidature et choisir les endpoints exposés.
- ✅ Lire et interpréter `/actuator/health`, `/actuator/info` et `/actuator/metrics`.
- ✅ Publier le statut de santé dans Eureka et observer le passage **UP → DOWN** de Job quand MySQL s'arrête.
- ✅ Exposer des routes `/health` et `/info` pour **Meeting** (Node.js) et **Notification** (Python), déclarées dans Eureka.

### ☕ Configuration Actuator (Candidat, Job, Candidature)
Dépendance ajoutée dans chaque `pom.xml` :
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-actuator</artifactId>
</dependency>
```
Propriétés ajoutées dans chaque `application.properties` :
```properties
management.endpoints.web.exposure.include=health,info,metrics
management.endpoint.health.show-details=always
eureka.client.healthcheck.enabled=true
management.info.env.enabled=true

info.app.name=candidat
info.app.version=1.0.0
info.app.description=Microservice de gestion des candidats
```

### 🟩🐍 Santé de Meeting et Notification
| Microservice | `/health` | `/info` | Déclaré dans Eureka |
|---|---|---|---|
| Meeting (Node.js) | `{"status":"UP"}` (200) | nom, version, description lus dans `package.json` | `healthCheckUrl` et `statusPageUrl` dans `eureka-js-client` |
| Notification (Python) | `{"status":"UP"}` (200) | nom, version, description | `health_check_url` et `status_page_url` dans `eureka_client.init_async(...)` |

Le lien de chaque instance MEETING et NOTIFICATION dans le dashboard Eureka ouvre maintenant `/info`.

### ✅ Endpoints de supervision

| Microservice | Santé | Informations | Métriques |
|---|---|---|---|
| Candidat | http://localhost:8081/actuator/health | http://localhost:8081/actuator/info | http://localhost:8081/actuator/metrics |
| Job | http://localhost:8082/actuator/health | http://localhost:8082/actuator/info | http://localhost:8082/actuator/metrics |
| Candidature | http://localhost:8085/actuator/health | http://localhost:8085/actuator/info | http://localhost:8085/actuator/metrics |
| Meeting | http://localhost:8083/health | http://localhost:8083/info | – |
| Notification | http://localhost:8084/health | http://localhost:8084/info | – |
| Registre Notification | http://localhost:8761/eureka/apps/NOTIFICATION | | |

### 📸 Captures

**Santé de Job (MySQL démarré) : UP**

![Job health UP](documentation/captures/job-health-up.png)

**Panne de MySQL : Job passe DOWN**

![Job health DOWN](documentation/captures/job-health-down.png)

**Dashboard Eureka : JOB affiché DOWN**

![Eureka JOB DOWN](documentation/captures/eureka-job-down.png)

**Informations de Candidat (`/actuator/info`)**

![Candidat info](documentation/captures/candidat-info.png)

**Métrique `http.server.requests` de Candidat**

![Candidat metrics](documentation/captures/candidat-metrics.png)

**Métrique filtrée sur les requêtes réussies (`?tag=status:200`)**

![Candidat metrics status 200](documentation/captures/candidat-metrics-200.png)

**Santé et informations de Meeting (Node.js)**

![Meeting health](documentation/captures/meeting-health.png)

![Meeting info](documentation/captures/meeting-info.png)

**Santé et informations de Notification (Python)**

![Notification health](documentation/captures/notification-health.png)

![Notification info](documentation/captures/notification-info.png)

### ❓ Question sur les métriques
> Combien de requêtes HTTP Candidat a-t-il traitées (mesure COUNT) ? Quelle est la durée de la requête la plus lente (mesure MAX) ? Que donne `/actuator/metrics/http.server.requests?tag=status:200` ?

- **COUNT = 18** : Candidat a traité 18 requêtes HTTP (`/mic1/candidates` et `/actuator/info`), pour un temps total de 0,673 s (TOTAL_TIME).
- **MAX = 0,0129 s** (≈ 13 ms) : durée de la requête la plus lente sur la fenêtre de mesure récente.
- **`?tag=status:200`** : la même métrique filtrée sur les seules requêtes réussies (code HTTP 200). On obtient COUNT = 19 et MAX = 0,0631 s : toutes les requêtes ont réussi, donc le filtre n'en retire aucune. La requête supplémentaire est l'appel à `/actuator/metrics/http.server.requests` lui-même, qui apparaît dans le tag `uri`.

## 🚪 Atelier 3 : Mise en place d'une API Gateway avec Spring Cloud

Une **API Gateway** est le **point d'entrée unique** vers les microservices. Le client n'appelle plus chaque service sur son propre port : il appelle la Gateway (port **8888**), qui applique ses **routes** et transfère la requête au bon microservice.

Une route se compose d'un **id**, d'un ou plusieurs **prédicats** (condition sur la requête, ex. `Path=/mic1/**`), de **filtres** facultatifs (ex. `StripPrefix=2`) et d'une **URI** de destination.

### Objectifs
- ✅ Créer un projet **Spring Cloud Gateway** enregistré dans Eureka.
- ✅ **Configuration statique** : routes vers l'adresse fixe du microservice (`http://localhost:8081`).
- ✅ **Configuration dynamique** : découverte des microservices via Eureka (`lb://candidat`) et load balancing.
- ✅ Identifier l'algorithme de load balancing par défaut et appliquer **Random** au seul service Candidat.

### ⚙️ Projet `gateway`
- Dépendances : `spring-cloud-starter-gateway-server-webflux`, `spring-cloud-starter-netflix-eureka-client`, `spring-boot-starter-actuator`.
  > Avec Spring Boot 4 / Spring Cloud 2025.1, l'ancien starter `spring-cloud-starter-gateway` est remplacé par `spring-cloud-starter-gateway-server-webflux`, et le préfixe des propriétés devient `spring.cloud.gateway.server.webflux.*`.
- Annotation `@EnableDiscoveryClient` sur `GatewayApplication`.
- Port **8888** : le port 8085 proposé dans l'atelier est déjà utilisé par Candidature.

### 1️⃣ Configuration statique (`application.properties`)
La Gateway pointe directement vers l'adresse du microservice, **sans passer par Eureka**. Le filtre `StripPrefix=2` retire `/static/<service>` avant le transfert.
```properties
spring.cloud.gateway.server.webflux.routes[0].id=CANDIDAT-STATIC
spring.cloud.gateway.server.webflux.routes[0].uri=http://localhost:8081
spring.cloud.gateway.server.webflux.routes[0].predicates[0]=Path=/static/candidat/**
spring.cloud.gateway.server.webflux.routes[0].filters[0]=StripPrefix=2
```
`GET :8888/static/candidat/mic1/candidates` → `GET :8081/mic1/candidates`. Les mêmes routes existent pour Job (`/static/job/**` → 8082) et Candidature (`/static/candidature/**` → 8085).

### 2️⃣ Configuration dynamique avec Eureka (classe Java)
`lb://<nom>` demande au **Spring Cloud LoadBalancer** de résoudre le nom logique du service (son `spring.application.name`) en une instance enregistrée dans Eureka.
```java
@Bean
public RouteLocator gatewayRoutes(RouteLocatorBuilder builder) {
    return builder.routes()
            .route("candidat", r -> r.path("/mic1/**").uri("lb://candidat"))
            .route("job", r -> r.path("/api/jobs/**", "/api/categories/**").uri("lb://job"))
            .route("candidature", r -> r.path("/mic3/**").uri("lb://candidature"))
            .route("meeting", r -> r.path("/api/meetings/**").uri("lb://meeting"))
            .route("notification", r -> r.path("/api/notifications/**").uri("lb://notification"))
            .build();
}
```

### ✅ Tests d'accès à travers la Gateway

| Approche | Appel via la Gateway | Microservice atteint |
|---|---|---|
| Statique | http://localhost:8888/static/candidat/mic1/candidates | Candidat (8081) |
| Statique | http://localhost:8888/static/job/api/categories | Job (8082) |
| Statique | http://localhost:8888/static/candidature/mic3/candidature/hello | Candidature (8085) |
| Dynamique | http://localhost:8888/mic1/candidates | Candidat (8081 / 8091) |
| Dynamique | http://localhost:8888/api/categories | Job (8082) |
| Dynamique | http://localhost:8888/mic3/candidature/hello | Candidature (8085) |
| Dynamique | http://localhost:8888/api/meetings/hello | Meeting (8083 / 8093) |
| Dynamique | http://localhost:8888/api/notifications/hello | Notification (8084 / 8094) |
| – | http://localhost:8888/actuator/gateway/routes | Liste des 8 routes chargées |

### 📸 Captures

**Gateway enregistrée dans Eureka**

![Gateway dans Eureka](documentation/captures/gateway-eureka.png)

**Routes chargées par la Gateway (`/actuator/gateway/routes`)**

![Routes de la Gateway](documentation/captures/gateway-routes.png)

**Configuration statique : Candidat via `/static/candidat/mic1/candidates`**

![Route statique Candidat](documentation/captures/gateway-static-candidat.png)

**Configuration statique : Job via `/static/job/api/categories`**

![Route statique Job](documentation/captures/gateway-static-job.png)

**Configuration dynamique : Candidat via `/mic1/candidates`**

![Route dynamique Candidat](documentation/captures/gateway-dynamic-candidat.png)

**Configuration dynamique : Job via `/api/categories`**

![Route dynamique Job](documentation/captures/gateway-dynamic-job.png)

**Configuration dynamique : Candidature via `/mic3/candidature/hello`**

![Route dynamique Candidature](documentation/captures/gateway-dynamic-candidature.png)

### ❓ Question 2.b : quel algorithme de load balancing est utilisé ?
**Logs de routage activés** dans `application.properties` de la Gateway :
```properties
logging.level.org.springframework.cloud.gateway=DEBUG
logging.level.reactor.netty.http.client=DEBUG
# Ligne "LoadBalancerClientFilter url chosen: ..." = instance choisie (niveau TRACE)
logging.level.org.springframework.cloud.gateway.filter.ReactiveLoadBalancerClientFilter=TRACE
logging.file.name=gateway.log
```

**Expérience :** deux instances de Candidat (8081 et 8091), l'annotation `@LoadBalancerClient` mise en commentaire (algorithme par défaut), puis plusieurs appels à http://localhost:8888/mic1/candidates. Les instances choisies sont extraites des logs avec PowerShell :
```powershell
Get-ChildItem -Recurse -Filter gateway.log | Select-String -Pattern "url chosen: (\S+)" | ForEach-Object { $_.Matches[0].Groups[1].Value }
```

**Observation :** les instances sont choisies **strictement à tour de rôle** : 8081, 8091, 8081, 8091… sur plus de 30 requêtes.

➡️ L'algorithme par défaut de **Spring Cloud LoadBalancer** est le **Round Robin** (classe `RoundRobinLoadBalancer`) : les requêtes sont réparties de façon circulaire entre les instances disponibles.

![Logs Round Robin](documentation/captures/gateway-logs-round-robin.png)

### ❓ Question 3 : autres types de load balancing et algorithme Random
**Principaux algorithmes de load balancing :**
- **Round Robin** : les instances sont choisies à tour de rôle (défaut de Spring Cloud LoadBalancer).
- **Random** : une instance est tirée au hasard à chaque requête (`RandomLoadBalancer`).
- **Weighted (pondéré)** : chaque instance reçoit une part du trafic proportionnelle à son poids (`WeightedServiceInstanceListSupplier`).
- **Weighted Response Time** : favorise les instances qui répondent le plus vite.
- **Zone Preference / Zone Avoidance** : priorité aux instances de la même zone de disponibilité.
- **Health Check** : seules les instances en bonne santé sont proposées.
- **Same Instance Preference / Sticky Session** : un client est renvoyé vers la même instance.
- Hors Spring Cloud LoadBalancer (Nginx, HAProxy…) : **Least Connections**, **IP Hash**, **Least Response Time**.

**Configuration de l'algorithme Random uniquement pour Candidat :**
```java
// Classe SANS @Configuration, pour ne pas l'appliquer à tous les services
public class RandomLoadBalancerConfig {
    @Bean
    public ReactorLoadBalancer<ServiceInstance> randomLoadBalancer(Environment environment,
                                                                   LoadBalancerClientFactory factory) {
        String serviceId = environment.getProperty(LoadBalancerClientFactory.PROPERTY_NAME);
        return new RandomLoadBalancer(
                factory.getLazyProvider(serviceId, ServiceInstanceListSupplier.class), serviceId);
    }
}
```
```java
@SpringBootApplication
@EnableDiscoveryClient
@LoadBalancerClient(name = "candidat", configuration = RandomLoadBalancerConfig.class)
public class GatewayApplication { ... }
```
**Observation :** avec l'annotation active, l'ordre devient **irrégulier** : la même instance peut être choisie plusieurs fois de suite (par exemple 8091 quatre fois d'affilée, puis 8081 trois fois). Les requêtes vers `/mic1/**` sont donc réparties **au hasard** entre 8081 et 8091, alors que les autres services (Job, Candidature, Meeting, Notification) restent en Round Robin.

![Logs Random](documentation/captures/gateway-logs-random.png)

### ⚖️ Statique ou dynamique ?
| Approche | Utilise Eureka ? | Avantages | Inconvénients |
|---|---|---|---|
| Dynamique `lb://candidat` | ✅ Oui | Pas besoin de connaître l'URL exacte, load balancing entre instances | Dépendance à Eureka, temps de découverte initial |
| Statique `http://localhost:8081` | ❌ Non | Simple et rapide, fonctionne sans Eureka | Si l'IP ou le port change, la Gateway ne trouve plus le service |

## 🔗 Communication synchrone avec Eureka et OpenFeign

Le microservice **candidature** permet à un candidat de **postuler à une offre**. Une candidature relie un candidat et un job, mais ces deux objets n'appartiennent pas à candidature : ils sont stockés par **candidat** (H2) et **job** (MySQL). Candidature les demande donc par HTTP avec **OpenFeign**, en appelant les services **par leur nom Eureka**, sans URL ni port écrits en dur.

### Objectifs
- ✅ Déclarer des clients OpenFeign (`CandidatClient`, `JobClient`) qui appellent les services par leur nom Eureka.
- ✅ Convertir les réponses JSON des autres microservices en DTO Java (records).
- ✅ Implémenter la gestion des candidatures avec ses règles métier.
- ✅ Gérer les erreurs de communication distante (404, 409, 502, 503).

### ⚙️ Configuration de candidature
- Spring Boot **3.2.5** et Spring Cloud **2023.0.4** (mêmes versions que job).
- Dépendances : `spring-boot-starter-web`, `spring-boot-starter-data-jpa`, `spring-boot-starter-validation`, `spring-cloud-starter-netflix-eureka-client`, `spring-cloud-starter-openfeign`, `h2`.
- `@EnableFeignClients` sur `CanditatureApplication`.
- Nom Eureka : `spring.application.name=canditature` → **CANDITATURE** dans le dashboard. La route de la Gateway pointe donc vers `lb://canditature`.

```properties
# afficher chaque appel Feign dans la console
spring.cloud.openfeign.client.config.default.logger-level=basic
logging.level.esprit.canditature.feignClient=DEBUG
spring.cloud.openfeign.client.config.default.connect-timeout=2000
spring.cloud.openfeign.client.config.default.read-timeout=3000
```

### 📡 Clients OpenFeign
```java
@FeignClient(name = "CANDIDAT")
public interface CandidatClient {
    @GetMapping("/mic1/candidates/{id}")
    Candidate findById(@PathVariable("id") Long id);
}

@FeignClient(name = "JOB")
public interface JobClient {
    @GetMapping("/api/jobs/{id}")
    JobDto findById(@PathVariable("id") Long id);
}
```
Les DTO reprennent exactement les clés du JSON renvoyé par les services : `Candidate(id, firstname, lastname, email, address)`, `Address(id, street, houseNumber, zipCode, candidateId)` et `JobDto(id, name, description, available, date)`.

### 🗃️ Entité `Application`
| Champ | Type | Remarque |
|---|---|---|
| `id` | Long | Clé primaire |
| `candidateId` | Long | Identifiant d'un candidat de CANDIDAT (pas de `@ManyToOne`) |
| `jobId` | Long | Identifiant d'un job de JOB (pas de `@ManyToOne`) |
| `motivation` | String | Obligatoire |
| `applicationDate` | LocalDate | Facultative, date du jour par défaut |

Contrainte d'unicité sur le couple **(candidateId, jobId)**.

### 📏 Règles métier lors d'une création
| Règle | Vérification | Code si non respectée |
|---|---|---|
| 1 | Le candidat existe (appel `CandidatClient`) | 404 Not Found |
| 2 | Le job existe (appel `JobClient`) | 404 Not Found |
| 3 | Le job est disponible (`available = true`) | 409 Conflict |
| 4 | Un candidat ne postule qu'une fois au même job | 409 Conflict |
| 5 | `applicationDate` n'est pas dans le futur | 400 Bad Request |

Les règles **locales** (5 et 4) sont vérifiées en premier : si elles échouent, inutile d'appeler candidat et job.

### 🌐 API REST
| Méthode | URL | Description |
|---|---|---|
| GET | `/mic3/candidature/applications` | Liste des candidatures (filtres optionnels `candidateId`, `jobId`) |
| GET | `/mic3/candidature/applications/{id}` | Une candidature enrichie avec le candidat et le job (2 appels Feign) |
| POST | `/mic3/candidature/applications` | Postuler à un job (règles 1 à 5) |
| PUT | `/mic3/candidature/applications/{id}` | Modifier la motivation ou la date |
| DELETE | `/mic3/candidature/applications/{id}` | Retirer une candidature |
| GET | `/mic3/candidature/candidat/{id}` | Démonstration : candidat récupéré via Feign |

Swagger UI de candidature : http://localhost:8085/swagger-ui.html

Exemple de requête POST :
```json
{
  "candidateId": 1,
  "jobId": 1,
  "motivation": "Je suis très intéressée par ce poste de développeur Spring Boot."
}
```

### 🚨 Gestion des erreurs distantes (`GlobalExceptionHandler`)
| Situation | Exception | Réponse de candidature |
|---|---|---|
| Candidat ou job introuvable | `FeignException.NotFound` | 404 Not Found |
| Service arrêté ou absent d'Eureka | `RetryableException` / `FeignException` | 503 Service Unavailable |
| Réponse JSON illisible pour le DTO | `DecodeException` | 502 Bad Gateway |

Les codes 400 et 409 sont des **décisions métier** de candidature ; les codes 404, 502 et 503 traduisent **ce qui s'est passé chez un autre service**.

### 🧪 Tests réalisés
Ordre de démarrage : MySQL, Eureka Server, candidat et job, puis candidature (attendre que CANDIDAT et JOB apparaissent dans Eureka). Les requêtes POST ont été envoyées depuis le Swagger de candidature.

| N° | Scénario | Résultat attendu | Résultat obtenu |
|---|---|---|---|
| 1 | Postuler avec un candidat et un job existants | 201 Created | ✅ 201 |
| 2 | Postuler une deuxième fois au même job | 409 Conflict | ✅ 409 « Le candidat 2 a deja postule au job 1 » |
| 3 | Fermer le job 2 (`PATCH /api/jobs/2/availability?available=false`) puis postuler | 409 Conflict | ✅ 409 « Le job 2 n'est plus disponible » |
| 4 | Postuler avec un `candidateId` inexistant (99) | 404 Not Found | ✅ 404 « Candidat 99 introuvable » |
| 5 | Arrêter candidat, attendre son retrait d'Eureka, puis postuler | 503 Service Unavailable | ✅ 503 |
| 6 | Observer dans la console de candidature les lignes `---> GET http://CANDIDAT/…` | Appels Feign visibles | ✅ |

### 📸 Captures

**Dashboard Eureka : CANDIDAT, JOB et CANDITATURE**

![Eureka](documentation/captures/openfeign-eureka.png)

**Démonstration : candidat récupéré par candidature via OpenFeign (`/mic3/candidature/candidat/2`)**

![Démo Feign](documentation/captures/openfeign-demo-candidat.png)

**Test 1 : POST réussi (201 Created), réponse enrichie avec le candidat et le job**

![POST 201](documentation/captures/openfeign-post-201.png)

**Test 2 : deuxième candidature au même job (409 Conflict)**

![409 doublon](documentation/captures/openfeign-409.png)

**Test 3 : fermeture du job 2 sur le microservice job**

![Job fermé](documentation/captures/openfeign-job-ferme.png)

**Test 3 : candidature à un job fermé (409 Conflict)**

![409 job fermé](documentation/captures/openfeign-409-job-ferme.png)

**Test 4 : candidat inexistant (404 Not Found)**

![404](documentation/captures/openfeign-404.png)

**Test 5 : CANDIDAT retiré d'Eureka après son arrêt**

![Candidat arrêté](documentation/captures/openfeign-candidat-arrete.png)

**Test 5 : candidature avec le service candidat arrêté (503 Service Unavailable)**

![503](documentation/captures/openfeign-503.png)

**Test 6 : appels Feign dans la console de candidature**

![Logs Feign](documentation/captures/openfeign-logs.png)

**Liste des candidatures (`GET /applications`, sans appel distant)**

![Liste](documentation/captures/openfeign-liste.png)

**Candidature enrichie (`GET /applications/1`, 2 appels Feign)**

![Candidature enrichie](documentation/captures/openfeign-get-enrichi.png)

## 🐇 Communication asynchrone avec RabbitMQ

Lorsqu'une nouvelle offre est créée et sauvegardée dans MySQL, le microservice **job** publie un message texte dans RabbitMQ. Le microservice **candidat** consomme ce message et affiche une notification dans sa console. Les deux microservices ne s'appellent pas directement : ils communiquent uniquement à travers la queue **`jobQueue`**.

```
POST /api/jobs ──► job (JobService.create)
                     │ 1. sauvegarde MySQL
                     │ 2. JobProducer.envoyerNotification()
                     ▼
              RabbitMQ : jobQueue
                     │
                     ▼
           candidat (JobConsumer) ──► notification dans la console
```

### 🛠️ Installation de RabbitMQ
- Erlang **29.1.3** puis RabbitMQ Server **4.4.1** (Windows).
- Activation de l'interface web et démarrage du service (dans *RabbitMQ Command Prompt (sbin dir)*, en administrateur) :
  ```
  rabbitmq-plugins enable rabbitmq_management
  rabbitmq-service start
  rabbitmqctl status
  ```
- Interface d'administration : http://localhost:15672 (guest / guest).

> **Problème rencontré :** `rabbitmqctl status` renvoyait « TCP connection succeeded but Erlang distribution failed ». Le service Windows et les outils en ligne de commande n'utilisaient pas le même cookie Erlang. Solution : copier le cookie du service dans le dossier utilisateur puis redémarrer RabbitMQ :
> ```
> copy /Y C:\Windows\System32\config\systemprofile\.erlang.cookie %USERPROFILE%\.erlang.cookie
> rabbitmq-service stop
> rabbitmq-service start
> ```

![RabbitMQ Overview](documentation/captures/rabbitmq-overview.png)

### ⚙️ Configuration (job et candidat)
Dépendance ajoutée dans les deux `pom.xml` :
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-amqp</artifactId>
</dependency>
```
Propriétés ajoutées dans les deux `application.properties` :
```properties
spring.rabbitmq.host=localhost
spring.rabbitmq.port=5672
spring.rabbitmq.username=guest
spring.rabbitmq.password=guest
```

### 📥 Candidat : déclaration de la queue et consommateur
```java
@Configuration
public class RabbitMQConfig {
    public static final String JOB_QUEUE = "jobQueue";

    @Bean
    public Queue jobQueue() {
        return new Queue(JOB_QUEUE, true); // queue durable
    }
}
```
```java
@Service
public class JobConsumer {
    @RabbitListener(queues = RabbitMQConfig.JOB_QUEUE)
    public void recevoirNotification(String message) {
        System.out.println("===========================");
        System.out.println("    NOUVELLE NOTIFICATION   ");
        System.out.println("===========================");
        System.out.println(message);
        System.out.println("===========================");
    }
}
```

### 📤 Job : producteur et intégration dans `create()`
```java
@Service
public class JobProducer {
    private final RabbitTemplate rabbitTemplate;

    public JobProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void envoyerNotification(String message) {
        rabbitTemplate.convertAndSend("jobQueue", message);
        System.out.println("Notification envoyée à RabbitMQ : " + message);
    }
}
```
```java
public JobResponse create(JobRequest request) {
    Job job = new Job();
    JobMapper.updateEntity(job, request, categoryService.getCategory(request.categoryId()));
    Job savedJob = jobRepository.save(job);                                       // MySQL
    String message = "Nouvelle offre disponible : " + savedJob.getName();
    jobProducer.envoyerNotification(message);                                     // RabbitMQ
    return JobMapper.toResponse(savedJob);
}
```
Dans le test d'intégration de job, `JobProducer` est remplacé par un `@MockBean` : les tests n'ont pas besoin que RabbitMQ soit démarré.

### 🧪 Tests réalisés
Ordre de démarrage : RabbitMQ, MySQL, Eureka Server, **candidat** (il déclare `jobQueue`), puis **job**. Les offres ont été créées depuis le Swagger de job (`POST /api/jobs`).

Exemple de corps pour le POST :
```json
{
  "name": "Développeur Java",
  "description": "Développement de microservices",
  "available": true,
  "date": "2026-12-08",
  "categoryId": 1
}
```

| N° | Scénario | Résultat attendu | Résultat obtenu |
|---|---|---|---|
| 1 | Créer l'offre « Développeur Java » | Offre sauvegardée dans MySQL et message publié | ✅ `insert into job` puis `Notification envoyée à RabbitMQ : Nouvelle offre disponible : Développeur Java` |
| 2 | Console de candidat | `NOUVELLE NOTIFICATION` puis le message | ✅ notification reçue |
| 3 | Interface RabbitMQ | Queue `jobQueue` durable avec 1 consommateur | ✅ durable = true, Consumers = 1, Ready = 0 |
| 4 | Arrêter candidat puis créer des offres « Développeur Angular » | Messages en attente dans `jobQueue` | ✅ Ready = 2, Consumers = 0 (deux offres créées) |
| 5 | Redémarrer candidat | Les messages en attente sont consommés | ✅ 2 notifications affichées au démarrage, Ready = 0, Consumers = 1 |

Le test 4 montre l'intérêt de la communication asynchrone : job a pu publier ses messages même si candidat était arrêté. RabbitMQ les a gardés dans la queue jusqu'au redémarrage de candidat.

### 📸 Captures

**Console de job : offre sauvegardée dans MySQL puis message publié**

![Console job](documentation/captures/rabbitmq-console-job.png)

**Console de candidat : notification reçue**

![Console candidat](documentation/captures/rabbitmq-console-candidat.png)

**Interface RabbitMQ : la queue jobQueue (durable, 1 consommateur)**

![Queue jobQueue](documentation/captures/rabbitmq-queue.png)

![Consumers](documentation/captures/rabbitmq-queue-consumers.png)

**Candidat arrêté : 2 messages en attente dans la queue (Ready = 2, Consumers = 0)**

![Messages en attente](documentation/captures/rabbitmq-ready.png)

**Candidat redémarré : les 2 messages en attente sont consommés au démarrage**

![Redémarrage 1](documentation/captures/rabbitmq-redemarrage-1.png)

![Redémarrage 2](documentation/captures/rabbitmq-redemarrage-2.png)

**Après le redémarrage : la queue est vide (Ready = 0, Consumers = 1)**

![Après redémarrage](documentation/captures/rabbitmq-apres-redemarrage.png)

## 🚀 Lancement du Projet

### Ordre de démarrage
0. 🐇 **RabbitMQ** (service Windows démarré, http://localhost:15672).
1. 🐬 **MySQL** (XAMPP ou WAMP), nécessaire pour Job.
2. 🧭 **Eureka Server** : `DiscoveryApplication`
3. 🚪 **API Gateway** : `GatewayApplication` (port 8888)
4. ☕ **Candidat**, **Job**, **Candidature** : `CandidatApplication`, `JobApplication`, `CanditatureApplication`
5. 🟩 **Meeting** (deux instances) :
   ```powershell
   cd backend/microservices/meeting
   npm install
   npm start                          # instance 1 : port 8083
   $env:PORT=8093; npm start          # instance 2 : port 8093 (autre terminal)
   ```
6. 🐍 **Notification** (deux instances) :
   ```powershell
   cd backend/microservices/notification
   python -m venv venv
   .\venv\Scripts\Activate.ps1
   python -m pip install -r requirements.txt
   python -m uvicorn app.main:app --port 8084   # instance 1
   python -m uvicorn app.main:app --port 8094   # instance 2 (autre terminal)
   ```

### 🖥️ Dashboard
👉 http://localhost:8761

## ✅ Vérification des Endpoints

| Microservice | Endpoint | Réponse attendue |
|---|---|---|
| Meeting | `GET http://localhost:8083/api/meetings/hello` | `{"message":"hello I'm microservice meeting"}` |
| Notification | `GET http://localhost:8084/api/notifications/hello` | `{"message":"hello I'm microservice notification"}` |
| Candidature | `GET http://localhost:8085/mic3/candidature/hello` | `Hello Im microservice 3!` |
| Candidat | `GET http://localhost:8081/mic1/candidates` | Liste JSON des candidats |
| Job | `GET http://localhost:8082/api/categories` | Liste JSON des catégories |

## 📁 Structure du Dépôt

```
JobBoard/
|-- backend/
|   |-- discovery/                    # Eureka Server (Spring Boot - port 8761)
|   |-- gateway/                      # API Gateway (Spring Cloud Gateway - port 8888)
|   |-- microservices/
|   |   |-- candidat/                 # Spring Boot - H2 (port 8081)
|   |   |-- job/                      # Spring Boot - MySQL (port 8082)
|   |   |-- canditature/              # Spring Boot - H2, OpenFeign (port 8085)
|   |   |-- meeting/                  # Node.js / Express (port 8083)
|   |   |-- notification/             # Python / FastAPI (port 8084)
|-- documentation/
|   |-- captures/                     # Captures des ateliers (Eureka, Actuator, Gateway, OpenFeign)
|   |-- diagrams/                     # Architecture et diagrammes de classes
|-- Scenario_MicroService_explicatif.mp4
|-- README.md                         # Ce fichier
```
