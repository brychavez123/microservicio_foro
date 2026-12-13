-- =====================================================================
-- ms-foro · Migración Experiencia 3 (NO borra datos)
-- Úsalo solo si ya tenías la BD creada con el 02_foro.sql antiguo
-- (ejecuta antes 01b_migracion_exp3.sql de ms-usuarios).
-- Agrega icono/color de categorías, contador de vistas y "me gusta".
-- =====================================================================

ALTER TABLE CATEGORIA ADD (
    ICONO VARCHAR2(50) DEFAULT 'bi-chat-dots',
    COLOR VARCHAR2(20) DEFAULT '#5B4BDB'
);

ALTER TABLE TEMA ADD (VISTAS NUMBER DEFAULT 0 NOT NULL);

CREATE TABLE TEMA_LIKE (
    TEMA_ID    NUMBER NOT NULL,
    USUARIO_ID NUMBER NOT NULL,
    CONSTRAINT PK_TEMA_LIKE PRIMARY KEY (TEMA_ID, USUARIO_ID),
    CONSTRAINT FK_LIKE_TEMA FOREIGN KEY (TEMA_ID) REFERENCES TEMA (ID) ON DELETE CASCADE,
    CONSTRAINT FK_LIKE_USUARIO FOREIGN KEY (USUARIO_ID) REFERENCES USUARIO (ID) ON DELETE CASCADE
);

UPDATE CATEGORIA SET ICONO = 'bi-cpu',               COLOR = '#5B4BDB' WHERE NOMBRE = 'Tecnología';
UPDATE CATEGORIA SET ICONO = 'bi-controller',        COLOR = '#FF7A59' WHERE NOMBRE = 'Videojuegos';
UPDATE CATEGORIA SET ICONO = 'bi-trophy',            COLOR = '#22C3A6' WHERE NOMBRE = 'Deportes';
UPDATE CATEGORIA SET ICONO = 'bi-music-note-beamed', COLOR = '#E84A8A' WHERE NOMBRE = 'Música';
UPDATE CATEGORIA SET ICONO = 'bi-film',              COLOR = '#F5A524' WHERE NOMBRE = 'Cine y Series';
UPDATE CATEGORIA SET ICONO = 'bi-mortarboard',       COLOR = '#3A8DFF' WHERE NOMBRE = 'Educación';

COMMIT;
