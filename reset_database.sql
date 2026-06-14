-- ================================================================
-- Script SQL pour PURGER et RÉINITIALISER la base de données IAM
-- ================================================================
-- ATTENTION : Ce script supprime TOUTES les données !
-- ================================================================

-- 1) Supprimer toutes les associations utilisateur-rôle
TRUNCATE TABLE user_roles CASCADE;

-- 2) Supprimer toutes les associations rôle-permission
TRUNCATE TABLE role_permissions CASCADE;

-- 3) Supprimer tous les utilisateurs
TRUNCATE TABLE users CASCADE;

-- 4) Supprimer tous les rôles
TRUNCATE TABLE roles CASCADE;

-- 5) Supprimer toutes les permissions
TRUNCATE TABLE permissions CASCADE;

-- 6) Réinitialiser les séquences (pour repartir de 1)
ALTER SEQUENCE IF EXISTS users_id_seq RESTART WITH 1;
ALTER SEQUENCE IF EXISTS roles_id_seq RESTART WITH 1;
ALTER SEQUENCE IF EXISTS permissions_id_seq RESTART WITH 1;

-- ================================================================
-- Recréation des permissions de base
-- ================================================================
INSERT INTO permissions (id, name, description) VALUES
(1, 'USER_READ', 'Read users'),
(2, 'USER_WRITE', 'Create/Update users'),
(3, 'USER_DELETE', 'Delete users'),
(4, 'HR_READ', 'Read HR data'),
(5, 'HR_WRITE', 'Write HR data'),
(6, 'HR_DELETE', 'Delete HR data');

-- ================================================================
-- Recréation des rôles de base
-- ================================================================
INSERT INTO roles (id, name, description) VALUES
(1, 'ROLE_ADMIN', 'Administrator'),
(2, 'ROLE_MANAGER', 'Manager'),
(3, 'ROLE_HR', 'Ressources Humaines'),
(4, 'ROLE_EMPLOYEE', 'Employee');

-- ================================================================
-- Attribution des permissions aux rôles
-- ================================================================

-- ROLE_ADMIN : toutes les permissions
INSERT INTO role_permissions (role_id, permission_id) VALUES
(1, 1), (1, 2), (1, 3), (1, 4), (1, 5), (1, 6);

-- ROLE_MANAGER : USER_READ, HR_READ, HR_WRITE
INSERT INTO role_permissions (role_id, permission_id) VALUES
(2, 1), (2, 4), (2, 5);

-- ROLE_HR : HR_READ, HR_WRITE, HR_DELETE
INSERT INTO role_permissions (role_id, permission_id) VALUES
(3, 4), (3, 5), (3, 6);

-- ROLE_EMPLOYEE : USER_READ, HR_READ
INSERT INTO role_permissions (role_id, permission_id) VALUES
(4, 1), (4, 4);

-- ================================================================
-- Ajuster les séquences pour les prochains inserts
-- ================================================================
SELECT setval('permissions_id_seq', (SELECT MAX(id) FROM permissions));
SELECT setval('roles_id_seq', (SELECT MAX(id) FROM roles));
SELECT setval('users_id_seq', 1, false);

-- ================================================================
-- FIN DU SCRIPT
-- ================================================================
