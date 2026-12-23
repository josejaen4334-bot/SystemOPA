-- PASO 2. Borra TODAS las tablas de SystemOPA (solo la primera vez que actualiza a esta versión,
-- porque cambió la estructura: tipos de juez y auxiliar, salas, participantes de audiencia, bitácora...).
-- La aplicación las vuelve a crear al arrancar y, con SEED_DEMO_USERS=true, carga los datos de demostración.
-- ATENCIÓN: se pierden los datos guardados. Si necesita conservarlos, haga antes una copia (mysqldump).
CREATE DATABASE IF NOT EXISTS OPADATABASE;
USE OPADATABASE;
SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS Bitacora;
DROP TABLE IF EXISTS AudienciaParticipantes;
DROP TABLE IF EXISTS Audiencias;
DROP TABLE IF EXISTS Notificaciones;
DROP TABLE IF EXISTS Salas;
DROP TABLE IF EXISTS Causas;
DROP TABLE IF EXISTS Usuarios;
DROP TABLE IF EXISTS Personal;
SET FOREIGN_KEY_CHECKS = 1;
