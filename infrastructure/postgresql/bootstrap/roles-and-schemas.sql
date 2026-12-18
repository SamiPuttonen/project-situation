-- Project SITUATION
-- Database role and schema bootstrap.
-- Execute as situation_admin in the situation database.
-- Application objects are managed separately by Flyway.

\set ON_ERROR_STOP on

BEGIN;

-- Verify the intended database and administrative identity.

DO $bootstrap$
BEGIN
    IF current_database() <> 'situation'
       OR current_user <> 'situation_admin' THEN
        RAISE EXCEPTION
            'Unexpected database or administrative identity';
    END IF;
END
$bootstrap$;

-- Create dedicated login roles only when absent.
-- Existing passwords are deliberately preserved.

SELECT format(
    'CREATE ROLE %I WITH LOGIN NOSUPERUSER '
    'NOCREATEDB NOCREATEROLE NOINHERIT '
    'NOREPLICATION NOBYPASSRLS PASSWORD %L',
    'situation_migrator',
    :'migrator_password'
)
WHERE NOT EXISTS (
    SELECT 1
    FROM pg_roles
    WHERE rolname = 'situation_migrator'
)
\gexec

SELECT format(
    'CREATE ROLE %I WITH LOGIN NOSUPERUSER '
    'NOCREATEDB NOCREATEROLE NOINHERIT '
    'NOREPLICATION NOBYPASSRLS PASSWORD %L',
    'situation_telemetry',
    :'telemetry_password'
)
WHERE NOT EXISTS (
    SELECT 1
    FROM pg_roles
    WHERE rolname = 'situation_telemetry'
)
\gexec

-- Reject unexpected role attributes or memberships.

DO $bootstrap$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM pg_roles
        WHERE rolname IN (
            'situation_migrator',
            'situation_telemetry'
        )
        AND (
            rolsuper
            OR rolcreatedb
            OR rolcreaterole
            OR rolinherit
            OR rolreplication
            OR rolbypassrls
            OR NOT rolcanlogin
        )
    ) THEN
        RAISE EXCEPTION
            'Unexpected application role attributes';
    END IF;

    IF EXISTS (
        SELECT 1
        FROM pg_auth_members m
        JOIN pg_roles r ON r.oid = m.member
        WHERE r.rolname IN (
            'situation_migrator',
            'situation_telemetry'
        )
    ) THEN
        RAISE EXCEPTION
            'Unexpected application role memberships';
    END IF;
END
$bootstrap$;

-- Restrict database-level privileges.

REVOKE ALL ON DATABASE situation FROM PUBLIC;

REVOKE ALL ON DATABASE situation
    FROM situation_migrator, situation_telemetry;

GRANT CONNECT ON DATABASE situation
    TO situation_migrator, situation_telemetry;

-- Create application and migration schemas.

CREATE SCHEMA IF NOT EXISTS telemetry
    AUTHORIZATION situation_migrator;

CREATE SCHEMA IF NOT EXISTS migration
    AUTHORIZATION situation_migrator;

-- Reject unexpected existing schema ownership.

DO $bootstrap$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM pg_namespace
        WHERE nspname IN ('telemetry', 'migration')
          AND nspowner <> (
              SELECT oid
              FROM pg_roles
              WHERE rolname = 'situation_migrator'
          )
    ) THEN
        RAISE EXCEPTION
            'Unexpected application schema ownership';
    END IF;
END
$bootstrap$;

-- Restrict application schema access.

REVOKE ALL ON SCHEMA telemetry, migration
    FROM PUBLIC;

REVOKE ALL ON SCHEMA telemetry, migration
    FROM situation_telemetry;

GRANT USAGE ON SCHEMA telemetry
    TO situation_telemetry;

-- Preserve access to required PostGIS functionality.
-- Neither application role may create objects in public.

REVOKE ALL ON SCHEMA public, topology
    FROM PUBLIC;

REVOKE ALL ON SCHEMA public, topology
    FROM situation_migrator, situation_telemetry;

GRANT USAGE ON SCHEMA public
    TO situation_migrator, situation_telemetry;

-- Prevent implicit PUBLIC access to future application
-- objects created by the migration role.

ALTER DEFAULT PRIVILEGES FOR ROLE situation_migrator
    REVOKE ALL ON TABLES FROM PUBLIC;

ALTER DEFAULT PRIVILEGES FOR ROLE situation_migrator
    REVOKE ALL ON SEQUENCES FROM PUBLIC;

ALTER DEFAULT PRIVILEGES FOR ROLE situation_migrator
    REVOKE EXECUTE ON FUNCTIONS FROM PUBLIC;

ALTER DEFAULT PRIVILEGES FOR ROLE situation_migrator
    REVOKE USAGE ON TYPES FROM PUBLIC;

-- Use explicit, database-specific search paths.

ALTER ROLE situation_migrator IN DATABASE situation
    SET search_path TO pg_catalog, migration, telemetry, public;

ALTER ROLE situation_telemetry IN DATABASE situation
    SET search_path TO pg_catalog, telemetry, public;

COMMIT;
