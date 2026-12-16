-- Script creación de tablas en base de datos CicloRuta (Normalizado 3FN).

DROP DATABASE IF EXISTS cicloruta;
CREATE DATABASE cicloruta
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE cicloruta;

-- 1. Tabla catálogo de tipos de ciclo (3FN)
CREATE TABLE tipo_ciclo (
                            id_tipo INT PRIMARY KEY,
                            nombre VARCHAR(20) NOT NULL UNIQUE
);

-- 2. Tabla de entidad relacionada Ciclista (Dueño)
CREATE TABLE ciclista (
                          rut VARCHAR(12) PRIMARY KEY,
                          nombre_completo VARCHAR(100) NOT NULL,
                          telefono VARCHAR(9) NOT NULL
);

-- 3. Tabla principal con los atributos comunes de Ciclo
CREATE TABLE ciclo (
                       codigo_ficha VARCHAR(6) PRIMARY KEY,
                       id_tipo INT NOT NULL,
                       rut_ciclista VARCHAR(12) NOT NULL,
                       marca VARCHAR(50) NOT NULL,
                       modelo VARCHAR(50) NOT NULL,
                       anio_fabricacion INT NOT NULL CHECK (anio_fabricacion >= 2000),
                       kilometros_recorridos INT NOT NULL CHECK (kilometros_recorridos >= 0),
                       estado VARCHAR(20) NOT NULL,
                       costo_estimado INT NOT NULL,
                       CONSTRAINT fk_ciclo_tipo
                           FOREIGN KEY (id_tipo) REFERENCES tipo_ciclo(id_tipo),
                       CONSTRAINT fk_ciclo_ciclista
                           FOREIGN KEY (rut_ciclista) REFERENCES ciclista(rut)
                               ON UPDATE CASCADE ON DELETE RESTRICT
);

-- 4. Tabla específica para Bicicleta tradicional
CREATE TABLE bicicleta (
                           codigo_ficha VARCHAR(6) PRIMARY KEY,
                           cantidad_velocidades INT NOT NULL CHECK (cantidad_velocidades BETWEEN 1 AND 24),
                           modalidad VARCHAR(20) NOT NULL,
                           requiere_mantencion_cadena BOOLEAN NOT NULL DEFAULT FALSE,
                           CONSTRAINT fk_bicicleta_ciclo
                               FOREIGN KEY (codigo_ficha) REFERENCES ciclo(codigo_ficha)
                                   ON DELETE CASCADE
);

-- 5. Tabla específica para Scooter Eléctrico
CREATE TABLE scooter_electrico (
                                   codigo_ficha VARCHAR(6) PRIMARY KEY,
                                   potencia_motor INT NOT NULL CHECK (potencia_motor BETWEEN 250 AND 3000),
                                   tipo_neumatico VARCHAR(20) NOT NULL,
                                   CONSTRAINT fk_scooter_ciclo
                                       FOREIGN KEY (codigo_ficha) REFERENCES ciclo(codigo_ficha)
                                           ON DELETE CASCADE
);

-- 6. Tabla específica para Bicicleta de Carga
CREATE TABLE bicicleta_carga (
                                 codigo_ficha VARCHAR(6) PRIMARY KEY,
                                 capacidad_carga DOUBLE NOT NULL CHECK (capacidad_carga >= 0 AND capacidad_carga <= 150),
                                 cantidad_ruedas INT NOT NULL CHECK (cantidad_ruedas BETWEEN 2 AND 4),
                                 requiere_mantencion_cadena BOOLEAN NOT NULL DEFAULT FALSE,
                                 CONSTRAINT fk_carga_ciclo
                                     FOREIGN KEY (codigo_ficha) REFERENCES ciclo(codigo_ficha)
                                         ON DELETE CASCADE
);

USE cicloruta;

INSERT INTO tipo_ciclo (id_tipo, nombre) VALUES
                                             (1, 'BICICLETA'),
                                             (2, 'SCOOTER'),
                                             (3, 'CARGA')
    ON DUPLICATE KEY UPDATE nombre = VALUES(nombre);
