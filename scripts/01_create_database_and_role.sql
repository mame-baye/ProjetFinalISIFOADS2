-- A executer avec un compte d'administration PostgreSQL (ex. : psql -U postgres -f scripts/01_create_database_and_role.sql)
-- Remplacez le marqueur du mot de passe par une valeur locale. Ne le versionnez jamais.

CREATE ROLE tp_api WITH LOGIN PASSWORD '<mot_de_passe_local_a_definir>'
    NOSUPERUSER NOCREATEDB NOCREATEROLE NOINHERIT;

CREATE DATABASE tp_rest OWNER tp_api;
-- Base separee pour les tests d'integration
CREATE DATABASE tp_rest_test OWNER tp_api;

\connect tp_rest
GRANT USAGE, CREATE ON SCHEMA public TO tp_api;

\connect tp_rest_test
GRANT USAGE, CREATE ON SCHEMA public TO tp_api;
