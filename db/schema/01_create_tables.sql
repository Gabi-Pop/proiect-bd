DROP TABLE IF EXISTS problema_tehnica CASCADE;
DROP TABLE IF EXISTS pontaj CASCADE;
DROP TABLE IF EXISTS sarcina CASCADE;
DROP TABLE IF EXISTS livrabil CASCADE;
DROP TABLE IF EXISTS alocare CASCADE;
DROP TABLE IF EXISTS proiect CASCADE;
DROP TABLE IF EXISTS utilizator CASCADE;
DROP TABLE IF EXISTS client CASCADE;
DROP TABLE IF EXISTS angajat CASCADE;
DROP TABLE IF EXISTS rol CASCADE;
DROP TABLE IF EXISTS departament CASCADE;

CREATE TABLE departament (
    id_departament INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    denumire VARCHAR(100) NOT NULL
);

CREATE TABLE rol (
    id_rol INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    denumire VARCHAR(50) NOT NULL
);

CREATE TABLE angajat (
    id_angajat INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nume VARCHAR(50) NOT NULL,
    prenume VARCHAR(50) NOT NULL,
    email VARCHAR(100) NOT NULL,
    telefon VARCHAR(20),
    functie VARCHAR(50) NOT NULL,
    data_angajarii DATE NOT NULL,
    id_departament INTEGER NOT NULL
);

CREATE TABLE client (
    id_client INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    denumire VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL,
    telefon VARCHAR(20),
    adresa VARCHAR(200)
);

CREATE TABLE utilizator (
    id_utilizator INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    username VARCHAR(50) UNIQUE NOT NULL,
    parola_hash VARCHAR(255) NOT NULL,
    id_rol INTEGER NOT NULL,
    id_angajat INTEGER UNIQUE,
    id_client INTEGER UNIQUE
);


CREATE TABLE proiect (
    id_proiect INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    denumire VARCHAR(100) NOT NULL,
    descriere TEXT,
    data_inceput DATE,
    data_final DATE,
    buget DECIMAL(12,2),
    stare VARCHAR(30) NOT NULL DEFAULT 'planificat',
    data_solicitare TIMESTAMP,
    motiv_respingere TEXT,
    id_client INTEGER NOT NULL,
    id_manager INTEGER
);


CREATE TABLE alocare (
    id_angajat INTEGER NOT NULL, 
    id_proiect INTEGER NOT NULL,
    rol_in_proiect VARCHAR(50),
    data_alocare DATE,
    CONSTRAINT pk_alocare PRIMARY KEY (id_angajat, id_proiect)
);

CREATE TABLE livrabil (
    id_livrabil INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    denumire VARCHAR(100) NOT NULL,
    termen_predare DATE,
    data_predare DATE,
    stare VARCHAR(30) DEFAULT 'in_pregatire',
    id_proiect INTEGER NOT NULL
);

CREATE TABLE sarcina (
    id_sarcina INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    titlu VARCHAR(100) NOT NULL,
    descriere TEXT,
    prioritate VARCHAR(20) DEFAULT 'medie',
    stare VARCHAR(30) DEFAULT 'deschisa',
    data_creare DATE DEFAULT CURRENT_DATE,
    termen DATE,
    data_finalizare DATE,
    id_proiect INTEGER NOT NULL,
    id_angajat INTEGER NOT NULL
);

CREATE TABLE pontaj (
    id_pontaj INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    data_lucru DATE NOT NULL,
    ore_lucrate DECIMAL(4,2) NOT NULL,
    descriere VARCHAR(200),
    id_sarcina INTEGER NOT NULL,
    id_angajat INTEGER NOT NULL
);

CREATE TABLE problema_tehnica (
    id_problema INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    titlu VARCHAR(100) NOT NULL,
    descriere TEXT,
    stare VARCHAR(30) DEFAULT 'deschisa',
    data_raportare DATE DEFAULT CURRENT_DATE,
    data_rezolvare DATE,
    id_client INTEGER NOT NULL,
    id_proiect INTEGER NOT NULL,
    id_angajat INTEGER
);