# TP API REST sécurisée avec Spring Boot

API REST JSON de gestion de **produits** et d'**utilisateurs** : persistance PostgreSQL, authentification par email et mot de passe, jeton **JWT** (HS256), rôles `USER` / `ADMIN`, validation, erreurs JSON centralisées et documentation **Swagger UI**.

- Groupe / package : `com.groupeisi.HelloSpring`
- Profil d'exécution du TP : `tp` (profil `bootstrap` en complément, une seule fois, pour créer le premier ADMIN)

## 1. Versions utilisées

| Composant | Version |
|---|---|
| Java | 17 (JDK 17 ou supérieur ; `<java.version>17</java.version>` dans `pom.xml`) |
| Spring Boot | 3.5.7 (parent `spring-boot-starter-parent`) |
| Maven | 3.9 ou supérieur |
| Spring Web | `spring-boot-starter-web` (version gérée par Spring Boot 3.5.7) |
| Sécurité | `spring-boot-starter-security` (Spring Security, version gérée par Spring Boot) |
| JPA | `spring-boot-starter-data-jpa` (Hibernate, version gérée par Spring Boot) |
| PostgreSQL | serveur 14 ou supérieur ; pilote JDBC `org.postgresql:postgresql` (version gérée par Spring Boot) |
| JWT | `io.jsonwebtoken` (jjwt) 0.12.6 |
| Documentation (Swagger) | `springdoc-openapi-starter-webmvc-ui` 2.8.9 |
| Validation | `spring-boot-starter-validation` (Bean Validation) |

Les versions de ce tableau doivent rester identiques à celles du `pom.xml`.

## 2. Structure du projet

```
src/main/java/com/groupeisi/HelloSpring
├── HelloSpringApplication.java
├── config/          OpenAPI (Swagger), encodeur BCrypt
├── controllers/     AuthController, ProductController, UserController
├── dto/             requêtes et réponses (+ validation/ : règles du mot de passe et du prix)
├── entities/        User, Product, Role
├── exceptions/      exceptions métier et GlobalExceptionHandler
├── init/            BootstrapAdminInitializer (profil bootstrap)
├── repositories/    UserRepository, ProductRepository
├── security/        JwtService, filtre JWT, SecurityConfig, handlers 401 / 403
└── services/        règles métier : UserService, ProductService, AuthService
src/main/resources   application.yaml, application-tp.yaml, application-bootstrap.yaml, application-test.yaml
src/test/java        unit/ (sans base)  et  integration/ (PostgreSQL, classes *IT)
scripts/             SQL (base, rôle, compléments), chargement du fichier .env
```

Les contrôleurs reçoivent les requêtes et appellent les services ; les règles métier sont dans les services ; les repositories accèdent aux données. Les entités JPA ne sont jamais exposées : seuls des DTO circulent.

## 3. Vérifier l'environnement (étape I)

```bash
mvn -version      # doit indiquer Maven 3.9+ et "Java version: 17" (ou supérieur)
mvn clean compile
```

Si Maven utilise un autre JDK, définissez `JAVA_HOME` vers le JDK 17 puis relancez `mvn -version`.

Lancer ensuite l'application **sans configuration de base** :

```bash
mvn spring-boot:run
```

Résultat attendu : l'application tombe en erreur (variable `DB_URL` introuvable). C'est volontaire : l'application refuse de démarrer si un secret indispensable manque.

## 4. Configurer PostgreSQL (étape II)

Avec un compte d'administration PostgreSQL (par exemple `postgres`), après avoir remplacé le marqueur du mot de passe dans `scripts/01_create_database_and_role.sql` :

```bash
psql -U postgres -f scripts/01_create_database_and_role.sql
```

Le script exécute, pour la base du TP :

```sql
CREATE ROLE tp_api WITH LOGIN PASSWORD '<mot_de_passe_local_a_definir>'
    NOSUPERUSER NOCREATEDB NOCREATEROLE NOINHERIT;
CREATE DATABASE tp_rest OWNER tp_api;
\connect tp_rest
GRANT USAGE, CREATE ON SCHEMA public TO tp_api;
```

Il crée aussi la base `tp_rest_test` (même propriétaire) réservée aux tests d'intégration, séparée de la démonstration.

`tp_api` est propriétaire de la base, n'est ni superutilisateur, ni autorisé à créer des bases ou des rôles. Spring Boot se connecte **uniquement** avec `tp_api`.

## 5. Variables d'environnement

| Variable | Exemple documentaire (sans secret réel) | Usage |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/tp_rest` | URL JDBC → `spring.datasource.url` |
| `DB_USERNAME` | `tp_api` | Identifiant PostgreSQL → `spring.datasource.username` |
| `DB_PASSWORD` | `<mot_de_passe_local_a_definir>` | Secret PostgreSQL → `spring.datasource.password` |
| `JWT_SECRET_BASE64` | `<cle_base64_generee_localement>` | Clé de signature JWT (≥ 32 octets décodés) |
| `JWT_TTL_SECONDS` | `900` | Validité du jeton : 15 minutes |
| `SPRING_PROFILES_ACTIVE` | `tp` | Profil d'exécution du TP |

Aucun mot de passe ni aucune clé n'est écrit dans le code ou dans les fichiers `application*.yaml`. L'application refuse de démarrer si `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` ou `JWT_SECRET_BASE64` est absent, ou si la clé JWT est invalide.

### 5.1 Générer la clé JWT localement

La clé doit provenir d'au moins 32 octets **aléatoires** (une phrase ou 32 caractères choisis à la main ne conviennent pas).

PowerShell :

```powershell
$bytes = New-Object byte[] 32
[System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
$env:JWT_SECRET_BASE64 = [Convert]::ToBase64String($bytes)
[Convert]::FromBase64String($env:JWT_SECRET_BASE64).Length    # doit afficher 32
```

Linux / macOS / Git Bash :

```bash
export JWT_SECRET_BASE64="$(openssl rand -base64 32)"
echo -n "$JWT_SECRET_BASE64" | base64 -d | wc -c               # doit afficher 32
```

### 5.2 Définir les variables

PowerShell :

```powershell
$env:DB_URL = "jdbc:postgresql://localhost:5432/tp_rest"
$env:DB_USERNAME = "tp_api"
$env:DB_PASSWORD = "<mot_de_passe_local_a_definir>"
$env:JWT_TTL_SECONDS = "900"
$env:SPRING_PROFILES_ACTIVE = "tp"
```

Bash :

```bash
export DB_URL="jdbc:postgresql://localhost:5432/tp_rest"
export DB_USERNAME="tp_api"
export DB_PASSWORD="<mot_de_passe_local_a_definir>"
export JWT_TTL_SECONDS="900"
export SPRING_PROFILES_ACTIVE="tp"
```

### 5.3 Utiliser un fichier `.env` (facultatif)

Copiez `.env.example` en `.env` (ignoré par Git) et remplacez les marqueurs. **Spring Boot ne lit pas ce fichier automatiquement.** Chargez-le dans la session avant de démarrer :

```powershell
. .\scripts\load-env.ps1          # PowerShell, à la racine du projet
```

```bash
source scripts/load-env.sh        # Bash
```

## 6. Démarrer

```bash
mvn spring-boot:run
```

L'application écoute sur `http://localhost:8080`. Elle démarre sans erreur et crée les tables dans `tp_rest`.

### 6.1 Pourquoi `ddl-auto=update` (profil tp uniquement)

Dans `application-tp.yaml`, `spring.jpa.hibernate.ddl-auto=update` compare les entités au schéma existant et **ajoute** ce qui manque sans supprimer les tables ni les lignes : les données sont conservées d'un démarrage à l'autre. Avec `create`, Hibernate supprime puis recrée le schéma à chaque démarrage ; avec `create-drop`, il le supprime en plus à l'arrêt : dans les deux cas les données sont perdues.

Limites de `update` : ce n'est pas un outil de migration et il ne corrige pas nécessairement les contraintes déjà présentes. Inspectez le schéma (`\d users`, `\d products` dans `psql`). Si une contrainte manque, exécutez le complément **reproductible et rejouable** :

```bash
psql -U tp_api -d tp_rest -f scripts/02_schema_complements.sql
```

Il garantit l'unicité de l'email (`uk_users_email`), les valeurs de rôle autorisées et un prix strictement positif. `update` n'est actif **que** dans le profil `tp` ; les autres profils utilisent `none` (ou `create-drop` pour les tests, sur une base séparée). Les migrations de production ne sont pas demandées.

### 6.2 Vérification de l'étape II (entité temporaire)

1. Ajoutez une entité temporaire, par exemple `entities/TestEntity.java` (`@Entity`, un `@Id @GeneratedValue Long id`, un champ `String label`).
2. Démarrez avec le profil `tp` puis vérifiez : `psql -U tp_api -d tp_rest -c "\dt"` doit lister `test_entity`.
3. Arrêtez l'application, supprimez la classe, puis supprimez la table : `psql -U tp_api -d tp_rest -c "DROP TABLE test_entity;"`.

## 7. Créer le premier ADMIN (profil bootstrap)

Aucun endpoint public d'initialisation et aucun mot de passe par défaut n'existent. Le profil `bootstrap` est **désactivé par défaut** ; on l'active localement, en complément de `tp`, pour **une seule instance**.

1. Définissez les variables temporaires (emails fictifs ; le mot de passe est choisi localement, jamais écrit dans un fichier versionné) :

```powershell
$env:BOOTSTRAP_ADMIN_NAME = "Admin Demo"
$env:BOOTSTRAP_ADMIN_EMAIL = "admin@example.test"
$env:BOOTSTRAP_ADMIN_PASSWORD = "<mot_de_passe_admin_local_a_definir>"
$env:SPRING_PROFILES_ACTIVE = "tp,bootstrap"
```

2. Démarrez : `mvn spring-boot:run`. Le journal indique « Premier ADMIN cree » (jamais le mot de passe).
3. **Arrêtez l'application**, retirez le profil et les variables, redémarrez avec `tp` seul :

```powershell
Remove-Item Env:BOOTSTRAP_ADMIN_NAME, Env:BOOTSTRAP_ADMIN_EMAIL, Env:BOOTSTRAP_ADMIN_PASSWORD
$env:SPRING_PROFILES_ACTIVE = "tp"
mvn spring-boot:run
```

Comportement garanti (mêmes validations et même hachage BCrypt que les autres créations) :

- aucun ADMIN n'existe : le compte est créé ;
- un ADMIN existe déjà : **aucun compte n'est modifié** ;
- aucun ADMIN mais l'email est déjà pris : arrêt avec un message explicite, **sans promotion ni changement de mot de passe** du compte existant.

## 8. Créer un USER de test

Par l'URI publique d'inscription (le serveur attribue `USER` ; un champ `role` fourni donne 400) :

```bash
curl -X POST http://localhost:8080/api/auth/register -H "Content-Type: application/json" \
  -d '{"name":"Awa Diop","email":"awa.diop@example.test","password":"<mot_de_passe_test_local>"}'
```

Le mot de passe de test est défini localement (jamais commité). Un ADMIN peut aussi créer un utilisateur avec un rôle via `POST /api/users`.

## 9. Swagger UI

URL : **http://localhost:8080/swagger-ui/index.html** (ou `/swagger-ui.html`, qui redirige). Document OpenAPI : `/v3/api-docs`. À adapter au port et au contexte choisis. Swagger est actif avec le profil `tp`.

Schéma de sécurité `bearerAuth` : HTTP, `bearer`, format `JWT`. Il est associé aux routes protégées ; l'inscription et la connexion restent explicitement publiques. Un cadenas dans Swagger ne protège rien à lui seul : les droits réels sont appliqués par Spring Security.

### Parcours de démonstration

1. Ouvrir Swagger sans token et appeler `POST /api/auth/register` : le rôle retourné est `USER`.
2. `POST /api/auth/login` avec ce compte ; copier `accessToken`.
3. **Authorize** : coller le JWT **seul** (sans guillemets ni préfixe `Bearer`, Swagger l'ajoute) puis valider.
4. `GET /api/products` : 200. `POST /api/products` et `GET /api/users` : **403**.
5. Retirer l'autorisation (Logout), se connecter avec l'ADMIN, remplacer le token. Créer, consulter, modifier, supprimer un produit ; refaire de même sur un compte utilisateur.
6. Retirer l'autorisation : `GET /api/products` renvoie **401**. Avec un compte autorisé, montrer une erreur de validation (400) et un conflit d'email (409).

Dans les outils réseau du navigateur, vérifier un seul en-tête `Authorization: Bearer <token>` avec un seul préfixe. Masquer tokens et mots de passe dans toute capture remise.

## 10. Routes

| Méthode | Chemin | Fonction | Accès | Succès |
|---|---|---|---|---|
| POST | `/api/auth/register` | Inscrire un compte USER | Public | 201 |
| POST | `/api/auth/login` | Authentifier et émettre un JWT | Public | 200 |
| GET | `/api/products` | Lister les produits | USER ou ADMIN | 200 |
| GET | `/api/products/{id}` | Consulter un produit | USER ou ADMIN | 200 |
| POST | `/api/products` | Créer un produit | ADMIN | 201 |
| PUT | `/api/products/{id}` | Modifier un produit | ADMIN | 200 |
| DELETE | `/api/products/{id}` | Supprimer un produit | ADMIN | 204 |
| GET | `/api/users` | Lister les utilisateurs | ADMIN | 200 |
| GET | `/api/users/{id}` | Consulter un utilisateur | ADMIN | 200 |
| POST | `/api/users` | Créer un utilisateur et son rôle | ADMIN | 201 |
| PUT | `/api/users/{id}` | Modifier un utilisateur | ADMIN | 200 |
| DELETE | `/api/users/{id}` | Supprimer un utilisateur | ADMIN | 204 |

Une création renvoie le DTO et un en-tête `Location`. Une suppression renvoie 204 sans corps. Une liste vide renvoie 200 et `[]`. Un PUT ne crée jamais une ressource absente (404). Les routes `/api/users` restent réservées à ADMIN, même pour consulter son propre compte.

Formats : réponse utilisateur `{id, name, email, role}` ; réponse produit `{id, name, description, price}` ; connexion → `{accessToken, tokenType: "Bearer", expiresIn}`. Aucune réponse ne contient `password` ni hachage.

## 11. Règles de validation

- **Noms** (utilisateur, produit) : obligatoires, 2 à 100 caractères après suppression des espaces aux extrémités ; la valeur nettoyée est stockée.
- **Email** : obligatoire, format valide, 254 caractères maximum, espaces retirés et passage en minuscules (`Locale.ROOT`) avant validation et stockage ; unique (contrôle du service + contrainte PostgreSQL `uk_users_email`).
- **Mot de passe** : à la création, 8 à 72 caractères Unicode, contenu conservé tel quel (espaces compris). Sur PUT, omis = hachage conservé ; fourni = non null et valide.
- **Rôle** : `USER` ou `ADMIN`, stocké par son libellé (`EnumType.STRING`).
- **Description produit** : facultative, 1 000 caractères maximum, jamais tronquée.
- **Prix** : `BigDecimal`, strictement positif, au plus deux décimales ; `1.230` est refusé sans arrondi.

## 12. Format des erreurs

```json
{"status":400,"message":"Donnees invalides","errors":{"price":"Le prix doit etre strictement positif"}}
```

| Statut | Situation |
|---|---|
| 400 | donnée invalide, rôle inconnu, identifiant mal formé, JSON illisible |
| 401 | connexion incorrecte ; token absent, invalide ou expiré |
| 403 | token valide mais rôle insuffisant |
| 404 | produit ou utilisateur inexistant (appelant autorisé) |
| 409 | email normalisé déjà utilisé (inscription, création, modification) |

Les erreurs d'URI publiques, protégées et de Spring Security suivent le même format. Aucun mot de passe, token, hachage, détail SQL ou trace n'est exposé.

## 13. Choix de sécurité

- **Sans session, sans formulaire, sans HTTP Basic** : `SessionCreationPolicy.STATELESS`.
- **CSRF désactivé** : l'authentification passe uniquement par l'en-tête `Authorization: Bearer`, qu'un navigateur n'ajoute jamais automatiquement ; aucun cookie d'authentification n'est utilisé. L'attaque CSRF exploite l'envoi automatique de cookies, ce qui n'existe pas ici.
- **BCrypt** pour tous les mots de passe, à la création et à la modification ; un hachage n'est jamais re-haché. Les mots de passe ne figurent ni dans les réponses, ni dans les erreurs, ni dans les journaux.
- **JWT HS256** : sujet = identifiant de l'utilisateur, date d'émission, date d'expiration (900 s dans le profil `tp`). Avant authentification : signature, algorithme attendu (HS256) et expiration sont vérifiés ; les tokens non signés, modifiés ou mal formés sont refusés.
- **Rôle toujours à jour** : à chaque requête, le compte est rechargé en base à partir du sujet du token. Un compte supprimé reçoit 401 ; un compte rétrogradé perd ses droits ADMIN dès la requête suivante. Cette lecture ne crée pas de session. Les rôles sont mappés en autorités `ROLE_USER` / `ROLE_ADMIN` (préfixe requis par `hasRole`).
- **Connexion** : email inconnu et mauvais mot de passe renvoient le même message générique en 401 (un travail BCrypt équivalent est effectué dans les deux cas).
- **Limites retenues pour le TP** : renouvellement et révocation du token après changement de mot de passe hors périmètre ; un token déjà émis reste valide jusqu'à son expiration, si le compte existe encore et sous réserve du rôle actuel. Limite BCrypt : 72 **octets** ; un mot de passe dépassant 72 octets en UTF-8 est refusé (400) plutôt que tronqué.

## 14. Tests

Tests unitaires (sans base) :

```bash
mvn test
```

Ils couvrent les cas valides, invalides et aux limites du tableau de validation, les règles du mot de passe et le service JWT (jeton valide, expiré, modifié, non signé, mal formé, clé faible).

Tests d'intégration (`*IT`, configuration de sécurité réelle, **PostgreSQL**) : ils utilisent la base séparée `tp_rest_test` créée à l'étape 4 (profil `test`, schéma recréé à chaque exécution). Variables nécessaires :

```powershell
$env:TEST_DB_PASSWORD = "<mot_de_passe_local_a_definir>"
# facultatifs : TEST_DB_URL (défaut jdbc:postgresql://localhost:5432/tp_rest_test), TEST_DB_USERNAME (défaut tp_api)
mvn verify          # unitaires + intégration
```

Les tests d'intégration génèrent eux-mêmes une clé JWT aléatoire. Ils couvrent : les deux CRUD, l'inscription USER, les connexions réussies et refusées, les tokens absents / invalides / altérés / non signés / expirés, les accès de chaque rôle, l'accès public à la documentation, l'absence de session, le changement de mot de passe, la conservation du hachage si `password` est omis, la suppression d'un compte et le changement de rôle avec un token déjà émis, les 409 (création, modification, après normalisation, conservation de son propre email), les 404 / 400, le format des erreurs, l'absence de `password` et de hachage dans les réponses, l'initialisation du premier ADMIN, et, directement sur PostgreSQL, le refus d'un doublon d'email en contournant le contrôle du service.

## 15. Vérification finale (environnement propre)

1. Base vierge : exécuter `scripts/01_create_database_and_role.sql`.
2. Définir les variables (section 5), `mvn clean verify`.
3. Créer le premier ADMIN (section 7), redémarrer avec `tp` seul.
4. Créer un USER de test (section 8), suivre le parcours Swagger (section 9).
5. Arrêter puis redémarrer l'application : les données doivent être toujours présentes.
6. Corriger tout écart entre ces instructions et le fonctionnement constaté.

## 16. Dépannage

| Symptôme | Cause probable |
|---|---|
| `Could not resolve placeholder 'DB_URL'` | variables d'environnement non définies dans cette session (un `.env` n'est pas lu automatiquement) |
| `JWT_SECRET_BASE64 doit représenter au moins 32 octets` | clé trop courte ou non générée aléatoirement |
| Erreur d'authentification PostgreSQL | mot de passe de `tp_api` incorrect, ou rôle / base non créés |
| 401 sur une route protégée dans Swagger | token expiré (15 min) ou collé avec le préfixe `Bearer` / des guillemets |
| 403 au lieu de 200 | le compte connecté a le rôle USER pour une route ADMIN |
