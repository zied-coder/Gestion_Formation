# Gestion des formations — Spring Boot 3.3 · Keycloak · JWT

Application web de gestion des formations (thèmes, sessions, apprenants, formateurs, inscriptions)
avec une **API REST sécurisée par JWT** et une **authentification unique (SSO) Keycloak**.

| Couche | Technologies |
|---|---|
| Web | Spring MVC, Thymeleaf, Bootstrap 5 (jour / nuit, FR · EN · AR (RTL) · ES) |
| Données | Spring Data JPA, Bean Validation, H2 (par défaut) ou MySQL |
| Sécurité | Spring Security 6 : OAuth2 Client (OpenID Connect), OAuth2 Resource Server (JWT), Nimbus JOSE |
| Identité | **Keycloak 26** (realm `formations` importé automatiquement) |
| API | REST JSON, erreurs RFC 7807, documentation OpenAPI / **Swagger UI** |
| Qualité | 32 tests automatisés (JUnit 5, MockMvc, spring-security-test), Docker, collection Postman |

---

## 1. Démarrage rapide

Prérequis : Java 17+, Maven, Docker Desktop.

```bash
docker compose up -d keycloak     # 1. Keycloak sur http://localhost:8180 (realm importé au démarrage, ~20 s)
mvn spring-boot:run               # 2. Application sur http://localhost:8081
```

| Adresse | Rôle |
|---|---|
| http://localhost:8081 | Application (connexion locale **ou** bouton « Se connecter avec Keycloak ») |
| http://localhost:8081/profil | Mon profil : rôles + **jeton JWT décodé** (header / payload / signature) |
| http://localhost:8081/swagger-ui.html | Documentation interactive de l'API |
| http://localhost:8180/admin | Console Keycloak (`admin` / `admin`) → realm **formations** |

Sans Docker, l'application démarre quand même (Keycloak n'est contacté qu'à l'usage) :
seuls la connexion SSO et les jetons Keycloak sont alors indisponibles. `KEYCLOAK_ENABLED=false` masque le bouton.

## 2. Comptes de démonstration

| Compte | Mot de passe | Rôles | Où |
|---|---|---|---|
| `admin` | `admin123` | ADMIN, USER | base locale **et** Keycloak |
| `user` | `user123` | USER | base locale **et** Keycloak |
| `formateur` | `formateur123` | USER (rôle par défaut du realm) | Keycloak seulement |

Un compte créé via « Créer un compte » (local) ou via l'inscription Keycloak reçoit automatiquement le rôle USER.

---

## 3. Architecture de sécurité

```mermaid
flowchart LR
    B[Navigateur] -- "1. formulaire (session + CSRF)" --> W
    B -- "2. SSO OpenID Connect<br/>Authorization Code + PKCE" --> KC[(Keycloak<br/>realm formations)]
    KC -- "code → ID token + access token JWT" --> W
    C[Postman / Swagger / front-end] -- "Authorization: Bearer JWT" --> A
    C -. "obtenir un jeton" .-> KC
    C -. "POST /api/auth/login" .-> A

    subgraph App[Application Spring Boot :8081]
      W[Chaîne WEB<br/>Thymeleaf, session]
      A[Chaîne API /api/**<br/>stateless, JWT]
    end
    A -- "vérifie la signature<br/>(clés publiques JWKS)" --> KC
```

Deux chaînes de filtres Spring Security indépendantes (`config/SecurityConfig.java`) :

| | Interface web | API REST `/api/**` |
|---|---|---|
| Authentification | formulaire local **ou** Keycloak (OIDC) | jeton `Authorization: Bearer <JWT>` |
| État | session HTTP + cookie | **stateless** (aucune session) |
| CSRF | activé | désactivé (pas de cookie, donc pas de CSRF possible) |
| Non authentifié | redirection vers `/login` | `401` JSON + en-tête `WWW-Authenticate: Bearer` |
| Rôle insuffisant | page 403 | `403` JSON |

### 3.1 Keycloak : SSO OpenID Connect (interface web)

```mermaid
sequenceDiagram
    participant N as Navigateur
    participant A as Application :8081
    participant K as Keycloak :8180
    N->>A: clic « Se connecter avec Keycloak »
    A-->>N: 302 vers /auth (client_id, state, nonce, code_challenge S256)
    N->>K: page de connexion Keycloak (identifiants)
    K-->>N: 302 vers /login/oauth2/code/keycloak?code=...&state=...
    N->>A: code d'autorisation
    A->>K: POST /token (code + code_verifier + secret du client)
    K-->>A: ID token + access token (JWT) + refresh token
    A->>A: vérifie la signature et le nonce, lit les rôles → ROLE_ADMIN / ROLE_USER
    A-->>N: session ouverte
    Note over N,K: Déconnexion : l'application redirige vers /logout de Keycloak<br/>(id_token_hint) → la session SSO Keycloak est aussi fermée
```

Configuration du realm (`keycloak/realm-formations.json`, importé par `docker compose`) :

| Élément | Valeur |
|---|---|
| Rôles du realm | `ADMIN`, `USER` ; rôle par défaut `default-roles-formations` ⊃ `USER` |
| Client `formations-web` | **confidentiel** (secret), Authorization Code + **PKCE S256** obligatoire, redirection `http://localhost:8081/login/oauth2/code/keycloak` |
| Client `formations-api` | **public**, pour Swagger UI (Authorization Code + PKCE) et Postman / curl (*password grant*, tests uniquement) |
| Mapper « roles du realm » | ajoute le claim `roles` dans l'ID token, l'access token et userinfo |
| Mapper « audience » | ajoute `formations-api` au claim `aud` de l'access token |
| Protections | anti force brute (5 échecs), inscription et mot de passe oublié activés, access token de 5 min |

Côté Spring (`security/KeycloakClientConfig.java`) : les points d'accès sont déclarés explicitement
(aucun appel à Keycloak au démarrage), PKCE est ajouté même pour le client confidentiel, les rôles Keycloak
sont convertis en autorités Spring (`RoleClaims`), et l'access token est renouvelé automatiquement
avec le refresh token (page `/profil`).

### 3.2 JWT : deux émetteurs de confiance pour l'API

Un JWT est un jeton **signé** en trois parties `header.payload.signature` (Base64URL). Le serveur ne stocke rien :
il vérifie la signature et les claims à chaque requête.

```text
header  : {"alg":"RS256","typ":"JWT","kid":"yrxWJ..."}
payload : {"iss":"http://localhost:8081","aud":["formations-api"],"sub":"admin","preferred_username":"admin",
           "roles":["ADMIN"],"email":"admin@formations.tn","iat":...,"nbf":...,"exp":...,"jti":"..."}
```

| Émetteur (`iss`) | Comment obtenir le jeton | Clé de vérification |
|---|---|---|
| `http://localhost:8081` (l'application) | `POST /api/auth/login` | clé publique RSA 2048 de l'application (privée dans `data/jwt/`, publique sur `GET /api/auth/jwks`) |
| `http://localhost:8180/realms/formations` (Keycloak) | endpoint `/token` de Keycloak | clés publiques de Keycloak (JWKS, téléchargées puis mises en cache) |

`security/JwtValidationConfig.java` choisit le validateur selon le claim `iss`
(`JwtIssuerAuthenticationManagerResolver`) puis vérifie, pour **chaque** requête :

1. la **signature RS256** (un payload modifié, par ex. `USER` → `ADMIN`, est rejeté) ;
2. l'**émetteur** : uniquement les deux ci-dessus ;
3. l'**audience** `aud` contient `formations-api` (un jeton destiné à une autre application est refusé) ;
4. les **dates** `exp` / `nbf` (jeton expiré refusé) ;
5. pour Keycloak : `typ = Bearer` (un ID token ou un refresh token ne donne pas accès à l'API).

Les rôles sont lus dans `roles` ou `realm_access.roles`, puis vérifiés par `@PreAuthorize` sur chaque méthode.

### 3.3 Matrice des droits

| Ressource | Anonyme | USER | ADMIN |
|---|:-:|:-:|:-:|
| Accueil, recherche, sessions (lecture), `/profil` | ✗ | ✓ | ✓ |
| Thèmes, sessions, apprenants, formateurs, inscriptions (gestion) | ✗ | ✗ | ✓ |
| `GET /api/themes`, `/api/sessions`, `/api/stats`, `/api/auth/me` | 401 | ✓ | ✓ |
| `POST/PUT/DELETE /api/themes`, `/api/sessions` | 401 | 403 | ✓ |
| `/api/apprenants`, `/api/formateurs`, `/api/inscriptions` | 401 | 403 | ✓ |
| `POST /api/auth/login`, `GET /api/auth/jwks`, Swagger UI | ✓ | ✓ | ✓ |

### 3.4 Autres protections

- **CSRF** sur tous les formulaires ; **Cloudflare Turnstile** (anti-robot) vérifié côté serveur
  (clés de test officielles : en production, remplacer `app.turnstile.*` ; hors ligne : `app.turnstile.enabled=false`).
- **Anti force brute** : 5 échecs ⇒ compte verrouillé 15 min, **partagé** entre le formulaire web et `POST /api/auth/login` (réponse `429`).
- **Mots de passe** BCrypt ; **jeton de réinitialisation** aléatoire (256 bits), à usage unique, 30 min, seule son empreinte SHA-256
  est stockée (sans serveur mail, le lien s'affiche dans la console : chercher « LIEN DE REINITIALISATION »).
- **Remember-me** 14 jours (clé via `REMEMBER_ME_KEY`), pas d'énumération des comptes, **CORS** limité à `/api/**`.
- Erreurs de l'API au format **Problem Details (RFC 7807)**, traduites selon l'en-tête `Accept-Language`.

---

## 4. API REST

| Méthode | URL | Rôle | Description |
|---|---|---|---|
| POST | `/api/auth/login` | public | `{"username","password"}` → `{"access_token","token_type":"Bearer","expires_in":3600,...}` |
| GET | `/api/auth/me` | authentifié | identité, rôles et émetteur lus dans le jeton |
| GET | `/api/auth/jwks` | public | clé publique de l'application (format JWKS) |
| GET | `/api/stats` | USER | compteurs |
| GET | `/api/themes`, `/api/themes/{id}` | USER | thèmes |
| POST / PUT / DELETE | `/api/themes`, `/api/themes/{id}` | ADMIN | gestion (`409` si le thème est utilisé) |
| GET | `/api/sessions?themeId=&du=&au=` | USER | liste / recherche par thème et période |
| GET | `/api/sessions/{id}` | USER | détail avec les inscrits |
| POST / PUT / DELETE | `/api/sessions`, `/api/sessions/{id}` | ADMIN | mêmes règles métier que le web (dates, durée ≤ 365 j) |
| GET | `/api/apprenants[/{id}]`, `/api/formateurs[/{id}]` | ADMIN | données personnelles |
| GET / POST / DELETE | `/api/inscriptions[/{id}]` | ADMIN | `409` si déjà inscrit |

### Tester l'API

**Swagger UI** (http://localhost:8081/swagger-ui.html) → bouton **Authorize** :
`bearer-jwt` (coller un jeton) **ou** `keycloak` (connexion Keycloak directement depuis Swagger, client `formations-api`).

**Postman** : importer `postman/gestion-formations.postman_collection.json`. Les requêtes du dossier
« 1. Obtenir un jeton » enregistrent le jeton automatiquement ; le dossier « 3 » montre les refus (401 / 403 / 400).

**curl** (Git Bash) :

```bash
# Jeton de l'application
TOKEN=$(curl -s -X POST http://localhost:8081/api/auth/login -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123"}' | sed -E 's/.*"access_token":"([^"]+)".*/\1/')

# ... ou jeton Keycloak
TOKEN=$(curl -s -X POST http://localhost:8180/realms/formations/protocol/openid-connect/token \
  -d grant_type=password -d client_id=formations-api -d username=admin -d password=admin123 \
  | sed -E 's/.*"access_token":"([^"]+)".*/\1/')

curl -H "Authorization: Bearer $TOKEN" http://localhost:8081/api/auth/me
curl -X POST -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"theme":"Developpement Web avec Spring"}' http://localhost:8081/api/themes
```

---

## 5. Tests automatisés

```bash
mvn test        # 32 tests, sans Keycloak ni Docker (base H2 en mémoire)
```

| Classe | Ce qui est vérifié |
|---|---|
| `ApiJwtSecurityTest` | 401 sans jeton ; JWT RS256 émis puis accepté ; connexion par email ; mauvais mot de passe ; verrouillage après 5 échecs (429) ; JWKS sans clé privée ; jeton **falsifié**, **expiré**, **émetteur inconnu**, **mauvaise audience**, mal formé → 401 ; USER lit mais ne modifie pas (403) ; CRUD ADMIN ; rôles d'un jeton Keycloak ; validation 400 traduite ; règles métier des sessions et recherche |
| `WebSecurityTest` | redirection vers `/login` ; bouton Keycloak ; redirection OIDC avec **PKCE S256** ; traitement du retour Keycloak ; formulaire local ; rôles USER / ADMIN locaux et Keycloak ; page profil (local et SSO) ; déconnexion locale et **déconnexion Keycloak** (`id_token_hint`) |
| `RoleClaimsTest` | conversion des rôles (`roles`, `realm_access.roles`, rôles techniques ignorés) |

---

## 6. Tout lancer avec Docker

```bash
docker compose --profile full up -d --build    # Keycloak + MySQL 8.4 + application
docker compose --profile full down             # arrêt (ajouter -v pour effacer les données)
```

Dans ce mode, le navigateur joint Keycloak sur `localhost:8180` et l'application le joint sur le réseau Docker
(`KEYCLOAK_INTERNAL_URL=http://keycloak:8080`) ; `KC_HOSTNAME` garantit le même émetteur `iss` dans les deux cas.

## 7. Configuration

| Propriété (`application.properties`) | Variable d'environnement | Défaut |
|---|---|---|
| `app.keycloak.enabled` | `KEYCLOAK_ENABLED` | `true` |
| `app.keycloak.url` | `KEYCLOAK_URL` | `http://localhost:8180` |
| `app.keycloak.internal-url` | `KEYCLOAK_INTERNAL_URL` | = `url` |
| `app.keycloak.client-secret` | `KEYCLOAK_CLIENT_SECRET` | `formations-web-secret` (développement) |
| `app.jwt.expiration` | | `1h` |
| `app.jwt.key-location` | | `./data/jwt` (vide = clé en mémoire) |
| `app.base-url` (= émetteur des JWT locaux) | `APP_BASE_URL` | `http://localhost:8081` |
| `app.security.remember-me-key` | `REMEMBER_ME_KEY` | clé de développement |
| `server.port` | `PORT` | `8081` |

**En production** : régénérer le secret du client `formations-web` dans Keycloak et le passer par
`KEYCLOAK_CLIENT_SECRET`, désactiver le *password grant* du client `formations-api`, utiliser HTTPS
(`sslRequired`), de vraies clés Turnstile et un `REMEMBER_ME_KEY` aléatoire.

MySQL sans Docker : `mvn spring-boot:run -Dspring-boot.run.profiles=mysql` (adapter `application-mysql.properties`).

## 8. Structure du projet

```text
src/main/java/com/esprit/formations
├── api/            API REST : contrôleurs, DTO, gestion des erreurs (RFC 7807)
├── config/         SecurityConfig (2 chaînes), OpenAPI, i18n, filtre anti-robot / verrouillage
├── controller/     contrôleurs web (Thymeleaf), dont ProfilController (/profil)
├── security/       JWT (clés, émission, validation multi-émetteurs), Keycloak (client OIDC), rôles
├── service/        règles métier (personnes, sessions), comptes, captcha, réinitialisation
├── model/ · repository/ · dto/
keycloak/realm-formations.json     realm importé par Keycloak
docker-compose.yml · Dockerfile    Keycloak (+ MySQL + application)
postman/                           collection de tests de l'API
```

## 9. Scénario de démonstration

1. `docker compose up -d keycloak` puis `mvn spring-boot:run`.
2. **SSO** : http://localhost:8081 → « Se connecter avec Keycloak » → `admin` / `admin123` sur la page Keycloak
   → menu « Mon profil & jeton JWT » : rôles ADMIN + USER, access token Keycloak décodé (`iss`, `aud`, `roles`, `exp`).
3. **Rôles** : se déconnecter (la session Keycloak est aussi fermée), se reconnecter en SSO avec `formateur` :
   consultation autorisée, menu Administration absent, `/themes` → 403.
4. **JWT de l'application** : se connecter avec le formulaire (`admin` / `admin123`) → `/profil` montre un JWT émis par
   l'application (`iss = http://localhost:8081`) → bouton « Copier le jeton ».
5. **API** : Swagger UI → Authorize → coller le jeton → `GET /api/auth/me`, `POST /api/themes` (201).
   Avec un jeton `user` : `POST /api/themes` → 403. Sans jeton → 401.
6. **Sécurité** : Postman, dossier « 3. Cas refusés » (jeton falsifié, sans jeton, rôle insuffisant, validation).
7. **Console Keycloak** (http://localhost:8180/admin) : realm `formations` → Users, Realm roles, Clients
   (`formations-web` : PKCE, mappers `roles` et `audience`), Sessions actives.

### Scénario fonctionnel du cahier des charges

1. admin / admin123 › Gestion des thèmes › Nouveau thème `Developpement Web avec Spring`
2. Gestion des sessions › Nouvelle session : `Developpement d'applications Web avec Spring Boot`, thème (liste), du 02/11/2026 au 13/11/2026
3. Gestion des apprenants : 3 apprenants existent déjà, en ajouter
4. Inscriptions : inscrire des apprenants à la session
5. Rechercher une formation : thème + du 01/11/2026 au 30/11/2026

### Fonctionnalités de l'interface

- Connexion / inscription / mot de passe oublié (comptes locaux) et **SSO Keycloak** ; connexion par nom d'utilisateur ou email
- Jour / nuit (choix mémorisé) ; langues FR, EN, AR (droite-gauche), ES (`messages*.properties`)
- Validation serveur traduite : CIN 8 chiffres, noms 2-50 lettres, email, dates cohérentes (naissance passée, âge ≥ 16,
  fin ≥ début, session ≤ 365 jours), unicité CIN / email / utilisateur / inscription, mot de passe robuste
