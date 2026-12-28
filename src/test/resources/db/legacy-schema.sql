CREATE SEQUENCE lecturas_seq INCREMENT BY 50;
CREATE SEQUENCE suscripciones_seq;
CREATE SEQUENCE diagnostico_seq;
CREATE SEQUENCE users_seq;
CREATE TABLE dispositivos (
    id uuid PRIMARY KEY, rio varchar(255) NOT NULL, ubicacion varchar(255) NOT NULL UNIQUE,
    intervalo_actualizacion integer NOT NULL, ultima_conexion timestamp,
    device_token varchar(1024)
);
CREATE TABLE lecturas (
    id bigint PRIMARY KEY, dispositivo_id uuid NOT NULL, lote_id uuid,
    ph double precision, od double precision, con double precision, tsd double precision,
    tur double precision, tem double precision, fecha timestamp,
    CONSTRAINT fk_lecturas_dispositivo FOREIGN KEY(dispositivo_id) REFERENCES dispositivos(id)
);
CREATE INDEX idx_fecha ON lecturas(fecha);
CREATE INDEX idx_dispositivo ON lecturas(dispositivo_id);
CREATE INDEX idx_dispositivo_lote ON lecturas(dispositivo_id,lote_id);
CREATE TABLE suscripciones (
    id bigint PRIMARY KEY, nombre varchar(255) NOT NULL UNIQUE,
    correo varchar(255) NOT NULL UNIQUE, organizacion varchar(255)
);
CREATE TABLE diagnosticos (
    id bigint PRIMARY KEY, dispositivo_id uuid NOT NULL, fecha timestamp NOT NULL,
    temp_status varchar(255), temp_value varchar(255), temp_message varchar(255),
    disk_status varchar(255), disk_value varchar(255), disk_message varchar(255),
    power_status varchar(255), power_value varchar(255), power_message varchar(255),
    arduino_status varchar(255), arduino_value varchar(255), arduino_message varchar(255),
    CONSTRAINT fk_diagnosticos_dispositivo FOREIGN KEY(dispositivo_id) REFERENCES dispositivos(id)
);
CREATE TABLE users (
    id bigint PRIMARY KEY, full_name varchar(255) NOT NULL, username varchar(255) NOT NULL UNIQUE,
    password varchar(255) NOT NULL, role varchar(255) NOT NULL
);
INSERT INTO dispositivos VALUES ('00000000-0000-0000-0000-000000000001','Existing River','existing location',2,'2026-12-28T10:00:00','preserved-test-token');
INSERT INTO lecturas VALUES (7,'00000000-0000-0000-0000-000000000001','00000000-0000-0000-0000-000000000002',7.1,8.2,350,175,0,NULL,'2026-12-28T10:00:00');
INSERT INTO suscripciones VALUES (9,'Existing Subscriber','subscriber@example.invalid','Existing Organization');
INSERT INTO diagnosticos (id,dispositivo_id,fecha,temp_status,temp_value,temp_message)
    VALUES (11,'00000000-0000-0000-0000-000000000001','2026-12-28T10:00:00','OK','24 C','unchanged');
SELECT setval('lecturas_seq',101,true);
SELECT setval('suscripciones_seq',9,true);
SELECT setval('diagnostico_seq',11,true);
