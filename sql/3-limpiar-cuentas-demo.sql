-- SOLO ANTES DE PUBLICAR. Borra TODOS los datos de demostración (cuentas, personal, salas, causas y audiencias).
-- Después arranca con iniciar-produccion (SEED_DEMO_USERS=false) y define ADMIN_CEDULA / ADMIN_PASSWORD para
-- que se cree el primer administrador (la clave se guarda cifrada con BCrypt). Luego crea el resto de cuentas
-- desde "Participantes" > "Crear cuenta".
USE OPADATABASE;
SET FOREIGN_KEY_CHECKS = 0;
DELETE FROM Bitacora;
DELETE FROM AudienciaParticipantes;
DELETE FROM Audiencias;
DELETE FROM Notificaciones;
DELETE FROM Salas;
DELETE FROM Causas;
DELETE FROM Usuarios;
DELETE FROM Personal;
SET FOREIGN_KEY_CHECKS = 1;
