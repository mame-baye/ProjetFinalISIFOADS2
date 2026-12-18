# Compte rendu : TP API REST sécurisée avec Spring Boot

> Tous les secrets (mots de passe, clés JWT, tokens) sont masqués dans ce document et dans les captures.

## 1. Objectif

Concevoir une API REST de gestion de produits et d'utilisateurs avec Spring Boot et PostgreSQL, protégée par une authentification email / mot de passe qui délivre un jeton JWT, avec des droits selon le rôle (`USER` ou `ADMIN`). L'accent est mis sur la validation, la gestion des erreurs, la sécurité des accès et la qualité des tests. La présentation se fait avec Swagger UI.

## 2. Architecture

Packages : `entities`, `dto`, `repositories`, `services`, `controllers`, `security`, `exceptions`, `config`, `init`.
Les contrôleurs appellent les services ; les règles métier sont dans les services ; les repositories accèdent aux données ; les entités JPA ne sont jamais exposées (DTO en entrée et en sortie). Les identifiants sont générés par la base (`IDENTITY`).

## 3. Choix techniques

| Sujet | Choix | Justification |
|---|---|---|
| Persistance | PostgreSQL, JPA, `ddl-auto=update` dans le profil `tp` seulement | conserve les données entre deux démarrages ; complément SQL rejouable pour les contraintes |
| Secrets | variables d'environnement, aucune valeur de secours | l'application refuse de démarrer si un secret manque |
| Hachage | BCrypt | standard Spring Security ; refus au-delà de 72 octets plutôt que troncature |
| JWT | jjwt 0.12.6, HS256, clé ≥ 32 octets aléatoires en Base64 | sujet = id utilisateur, émission, expiration (900 s) |
| Sécurité | stateless, CSRF désactivé, rôle relu en base à chaque requête | pas de cookie d'authentification ; suppression et rétrogradation immédiates |
| Validation | Bean Validation + normalisation dans les DTO avant contrôle | nettoyage des espaces et de la casse avant de vérifier les longueurs |
| Erreurs | `GlobalExceptionHandler` + handlers 401 / 403 de Spring Security | même format JSON partout |
| Unicité email | contrôle du service + contrainte `uk_users_email` | message lisible et protection contre les écritures concurrentes ; conflit identifié par le nom de la contrainte |
| Documentation | springdoc, schéma `bearerAuth` | routes publiques explicites, protégées associées au schéma |

## 4. Sécurité

- Routes publiques : inscription, connexion, ressources Swagger. Tout le reste exige un JWT.
- Produits : lecture USER ou ADMIN ; écriture ADMIN. Utilisateurs : ADMIN uniquement.
- 401 : token absent, invalide, non signé, modifié, expiré ou compte supprimé. 403 : rôle insuffisant.
- Limites retenues : pas de renouvellement ni de révocation après changement de mot de passe ; un token reste valide jusqu'à expiration si le compte existe, avec le rôle actuel.

## 5. Premier administrateur

Profil `bootstrap` désactivé par défaut, activé localement avec `tp`, une seule instance. Crée l'ADMIN seulement s'il n'en existe aucun ; ne modifie aucun compte si un ADMIN existe ; s'arrête avec un message explicite si l'email est déjà pris, sans promouvoir le compte existant.

## 6. Tests

- Unitaires : règles de validation (cas valides, invalides, limites), règles du mot de passe, service JWT.
- Intégration (configuration de sécurité réelle, PostgreSQL, base `tp_rest_test` séparée) : CRUD produits et utilisateurs, inscription, connexions, tokens (absent, invalide, altéré, non signé, expiré), rôles, documentation publique, absence de session, changement de mot de passe, conservation du hachage, suppression de compte, changement de rôle, 409 / 404 / 400, format des erreurs, absence de données sensibles, initialisation de l'ADMIN, doublon d'email refusé par PostgreSQL.

### Résultats d'exécution (à compléter après exécution locale)

| Commande | Résultat | Date |
|---|---|---|
| `mvn clean verify` | _à compléter_ | |
| Démarrage avec le profil `tp` | _à compléter_ | |
| Persistance après redémarrage | _à compléter_ | |

## 7. Démonstration Swagger

voici un document qui permet d'illustrer un peu le swagger c'est plus complet que les captures
Consultez le document  "document complement rendu"

1. Inscription sans token : rôle `USER`.
2. Connexion et bouton Authorize.
3. USER : lecture des produits (200), création et liste des utilisateurs (403).
4. ADMIN : CRUD produit et CRUD utilisateur.
5. Sans autorisation : 401. Erreur de validation (400) et conflit d'email (409).
6. Un seul en-tête `Authorization: Bearer <token>` (valeur masquée).
