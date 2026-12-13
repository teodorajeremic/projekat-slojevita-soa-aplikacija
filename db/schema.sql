-- =====================================================================
-- Sema baze: Vozni park
--
-- MySQL:
--   CREATE DATABASE vozni_park CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
--   USE vozni_park;
--   SOURCE db/schema.sql;
--   SOURCE db/data.sql;
-- =====================================================================

-- ENGINE=InnoDB je obavezan: samo InnoDB ima transakcije (commit/rollback) i zakljucavanje
-- redova (SELECT ... FOR UPDATE). WampServer podrazumevano pravi MyISAM tabele, koje to nemaju.

DROP TABLE IF EXISTS servis;
DROP TABLE IF EXISTS rezervacija;
DROP TABLE IF EXISTS vozilo;
DROP TABLE IF EXISTS korisnik;

-- Korisnik koji rezervise vozila (potreban zbog pravila: najvise 2 aktivne rezervacije)
CREATE TABLE korisnik (
    korisnik_id     INT           NOT NULL AUTO_INCREMENT,
    korisnicko_ime  VARCHAR(50)   NOT NULL,
    ime_prezime     VARCHAR(100)  NOT NULL,
    email           VARCHAR(100)  NOT NULL,
    PRIMARY KEY (korisnik_id),
    CONSTRAINT uq_korisnik_korisnicko_ime UNIQUE (korisnicko_ime),
    CONSTRAINT uq_korisnik_email UNIQUE (email)
) ENGINE=InnoDB;

-- Vozilo u voznom parku (kapacitet: najvise 19 vozila koja nisu OTPISANA)
CREATE TABLE vozilo (
    vozilo_id              INT          NOT NULL AUTO_INCREMENT,
    registracija           VARCHAR(20)  NOT NULL,
    marka                  VARCHAR(50)  NOT NULL,
    model                  VARCHAR(50)  NOT NULL,
    godina_proizvodnje     INT          NOT NULL,
    kategorija             VARCHAR(20)  NOT NULL,
    status                 VARCHAR(20)  NOT NULL DEFAULT 'DOSTUPNO',
    kilometraza            INT          NOT NULL DEFAULT 0,
    km_poslednjeg_servisa  INT          NOT NULL DEFAULT 0,
    version                INT          NOT NULL DEFAULT 0,   -- optimisticko zakljucavanje
    PRIMARY KEY (vozilo_id),
    CONSTRAINT uq_vozilo_registracija UNIQUE (registracija),
    CONSTRAINT ck_vozilo_kategorija CHECK (kategorija IN ('PUTNICKO', 'KOMBI', 'TERETNO')),
    CONSTRAINT ck_vozilo_status CHECK (status IN ('DOSTUPNO', 'NA_SERVISU', 'OTPISANO')),
    CONSTRAINT ck_vozilo_km CHECK (kilometraza >= 0 AND km_poslednjeg_servisa >= 0
                                   AND km_poslednjeg_servisa <= kilometraza)
) ENGINE=InnoDB;

-- Rezervacija vozila za termin [pocetak, kraj)
CREATE TABLE rezervacija (
    rezervacija_id   INT          NOT NULL AUTO_INCREMENT,
    vozilo_id        INT          NOT NULL,
    korisnik_id      INT          NOT NULL,
    pocetak          DATETIME     NOT NULL,
    kraj             DATETIME     NOT NULL,
    status           VARCHAR(20)  NOT NULL DEFAULT 'AKTIVNA',
    km_pri_vracanju  INT          NULL,        -- upisuje se pri vracanju vozila
    kreirana         DATETIME     NOT NULL,
    PRIMARY KEY (rezervacija_id),
    CONSTRAINT fk_rezervacija_vozilo   FOREIGN KEY (vozilo_id)   REFERENCES vozilo (vozilo_id),
    CONSTRAINT fk_rezervacija_korisnik FOREIGN KEY (korisnik_id) REFERENCES korisnik (korisnik_id),
    CONSTRAINT ck_rezervacija_termin CHECK (pocetak < kraj),
    CONSTRAINT ck_rezervacija_status CHECK (status IN ('AKTIVNA', 'OTKAZANA', 'ZAVRSENA'))
) ENGINE=InnoDB;
-- Ubrzava proveru preklapanja termina za isto vozilo i brojanje aktivnih po korisniku
CREATE INDEX ix_rezervacija_vozilo_termin ON rezervacija (vozilo_id, status, pocetak, kraj);
CREATE INDEX ix_rezervacija_korisnik_status ON rezervacija (korisnik_id, status);

-- Servis vozila (automatski kad se predje prag od 14.000 km od poslednjeg servisa)
CREATE TABLE servis (
    servis_id      INT           NOT NULL AUTO_INCREMENT,
    vozilo_id      INT           NOT NULL,
    kilometraza    INT           NOT NULL,     -- stanje brojila pri slanju na servis
    pocetak        DATETIME      NOT NULL,
    zavrsetak      DATETIME      NULL,         -- NULL dok je vozilo na servisu
    opis           VARCHAR(255)  NOT NULL,
    PRIMARY KEY (servis_id),
    CONSTRAINT fk_servis_vozilo FOREIGN KEY (vozilo_id) REFERENCES vozilo (vozilo_id)
) ENGINE=InnoDB;
