-- =====================================================================
-- Test podaci: Vozni park 
-- Korisnicka imena, registracije i opisi sadrze broj indeksa 309
-- Pokrenuti posle schema.sql.
-- =====================================================================

-- Korisnici 1-3: obicni korisnici za rucno testiranje
-- Korisnici 4-63: 'load' korisnici za klijent za opterecenje (60 razlicitih korisnika,
--   pa pravilo 'najvise 2 aktivne rezervacije' ne utice na test konkurentnosti)
INSERT INTO korisnik (korisnicko_ime, ime_prezime, email) VALUES
    ('teodora309', 'Teodora Jeremic 309', 'teodora309@vozni-park.rs'),
    ('marko309', 'Marko Markovic 309', 'marko309@vozni-park.rs'),
    ('ana309', 'Ana Anic 309', 'ana309@vozni-park.rs'),
    ('load309_01', 'Load korisnik 01 (309)', 'load309_01@vozni-park.rs'),
    ('load309_02', 'Load korisnik 02 (309)', 'load309_02@vozni-park.rs'),
    ('load309_03', 'Load korisnik 03 (309)', 'load309_03@vozni-park.rs'),
    ('load309_04', 'Load korisnik 04 (309)', 'load309_04@vozni-park.rs'),
    ('load309_05', 'Load korisnik 05 (309)', 'load309_05@vozni-park.rs'),
    ('load309_06', 'Load korisnik 06 (309)', 'load309_06@vozni-park.rs'),
    ('load309_07', 'Load korisnik 07 (309)', 'load309_07@vozni-park.rs'),
    ('load309_08', 'Load korisnik 08 (309)', 'load309_08@vozni-park.rs'),
    ('load309_09', 'Load korisnik 09 (309)', 'load309_09@vozni-park.rs'),
    ('load309_10', 'Load korisnik 10 (309)', 'load309_10@vozni-park.rs'),
    ('load309_11', 'Load korisnik 11 (309)', 'load309_11@vozni-park.rs'),
    ('load309_12', 'Load korisnik 12 (309)', 'load309_12@vozni-park.rs'),
    ('load309_13', 'Load korisnik 13 (309)', 'load309_13@vozni-park.rs'),
    ('load309_14', 'Load korisnik 14 (309)', 'load309_14@vozni-park.rs'),
    ('load309_15', 'Load korisnik 15 (309)', 'load309_15@vozni-park.rs'),
    ('load309_16', 'Load korisnik 16 (309)', 'load309_16@vozni-park.rs'),
    ('load309_17', 'Load korisnik 17 (309)', 'load309_17@vozni-park.rs'),
    ('load309_18', 'Load korisnik 18 (309)', 'load309_18@vozni-park.rs'),
    ('load309_19', 'Load korisnik 19 (309)', 'load309_19@vozni-park.rs'),
    ('load309_20', 'Load korisnik 20 (309)', 'load309_20@vozni-park.rs'),
    ('load309_21', 'Load korisnik 21 (309)', 'load309_21@vozni-park.rs'),
    ('load309_22', 'Load korisnik 22 (309)', 'load309_22@vozni-park.rs'),
    ('load309_23', 'Load korisnik 23 (309)', 'load309_23@vozni-park.rs'),
    ('load309_24', 'Load korisnik 24 (309)', 'load309_24@vozni-park.rs'),
    ('load309_25', 'Load korisnik 25 (309)', 'load309_25@vozni-park.rs'),
    ('load309_26', 'Load korisnik 26 (309)', 'load309_26@vozni-park.rs'),
    ('load309_27', 'Load korisnik 27 (309)', 'load309_27@vozni-park.rs'),
    ('load309_28', 'Load korisnik 28 (309)', 'load309_28@vozni-park.rs'),
    ('load309_29', 'Load korisnik 29 (309)', 'load309_29@vozni-park.rs'),
    ('load309_30', 'Load korisnik 30 (309)', 'load309_30@vozni-park.rs'),
    ('load309_31', 'Load korisnik 31 (309)', 'load309_31@vozni-park.rs'),
    ('load309_32', 'Load korisnik 32 (309)', 'load309_32@vozni-park.rs'),
    ('load309_33', 'Load korisnik 33 (309)', 'load309_33@vozni-park.rs'),
    ('load309_34', 'Load korisnik 34 (309)', 'load309_34@vozni-park.rs'),
    ('load309_35', 'Load korisnik 35 (309)', 'load309_35@vozni-park.rs'),
    ('load309_36', 'Load korisnik 36 (309)', 'load309_36@vozni-park.rs'),
    ('load309_37', 'Load korisnik 37 (309)', 'load309_37@vozni-park.rs'),
    ('load309_38', 'Load korisnik 38 (309)', 'load309_38@vozni-park.rs'),
    ('load309_39', 'Load korisnik 39 (309)', 'load309_39@vozni-park.rs'),
    ('load309_40', 'Load korisnik 40 (309)', 'load309_40@vozni-park.rs'),
    ('load309_41', 'Load korisnik 41 (309)', 'load309_41@vozni-park.rs'),
    ('load309_42', 'Load korisnik 42 (309)', 'load309_42@vozni-park.rs'),
    ('load309_43', 'Load korisnik 43 (309)', 'load309_43@vozni-park.rs'),
    ('load309_44', 'Load korisnik 44 (309)', 'load309_44@vozni-park.rs'),
    ('load309_45', 'Load korisnik 45 (309)', 'load309_45@vozni-park.rs'),
    ('load309_46', 'Load korisnik 46 (309)', 'load309_46@vozni-park.rs'),
    ('load309_47', 'Load korisnik 47 (309)', 'load309_47@vozni-park.rs'),
    ('load309_48', 'Load korisnik 48 (309)', 'load309_48@vozni-park.rs'),
    ('load309_49', 'Load korisnik 49 (309)', 'load309_49@vozni-park.rs'),
    ('load309_50', 'Load korisnik 50 (309)', 'load309_50@vozni-park.rs'),
    ('load309_51', 'Load korisnik 51 (309)', 'load309_51@vozni-park.rs'),
    ('load309_52', 'Load korisnik 52 (309)', 'load309_52@vozni-park.rs'),
    ('load309_53', 'Load korisnik 53 (309)', 'load309_53@vozni-park.rs'),
    ('load309_54', 'Load korisnik 54 (309)', 'load309_54@vozni-park.rs'),
    ('load309_55', 'Load korisnik 55 (309)', 'load309_55@vozni-park.rs'),
    ('load309_56', 'Load korisnik 56 (309)', 'load309_56@vozni-park.rs'),
    ('load309_57', 'Load korisnik 57 (309)', 'load309_57@vozni-park.rs'),
    ('load309_58', 'Load korisnik 58 (309)', 'load309_58@vozni-park.rs'),
    ('load309_59', 'Load korisnik 59 (309)', 'load309_59@vozni-park.rs'),
    ('load309_60', 'Load korisnik 60 (309)', 'load309_60@vozni-park.rs');

-- 12 vozila (kapacitet je 19, pa ima mesta za dodavanje; vozilo 12 je OTPISANO i ne racuna se)
-- Vozilo 1 je rezervisano za test konkurentnosti.
-- Vozilo 2 je 13.900 km od poslednjeg servisa: vracanje sa +100 km ga salje na servis (prag 14.000).
INSERT INTO vozilo (registracija, marka, model, godina_proizvodnje, kategorija, status, kilometraza, km_poslednjeg_servisa) VALUES
    ('BG-309-LT', 'Skoda', 'Octavia (load test 309)', 2022, 'PUTNICKO', 'DOSTUPNO', 25000, 20000),
    ('BG-309-AA', 'Volkswagen', 'Golf', 2021, 'PUTNICKO', 'DOSTUPNO', 53900, 40000),
    ('BG-309-AB', 'Toyota', 'Corolla', 2023, 'PUTNICKO', 'DOSTUPNO', 12000, 0),
    ('BG-309-AC', 'Renault', 'Clio', 2020, 'PUTNICKO', 'DOSTUPNO', 88000, 80000),
    ('BG-309-AD', 'Fiat', 'Tipo', 2019, 'PUTNICKO', 'NA_SERVISU', 102500, 88000),
    ('NS-309-KA', 'Ford', 'Transit Custom', 2021, 'KOMBI', 'DOSTUPNO', 64000, 56000),
    ('NS-309-KB', 'Volkswagen', 'Transporter', 2022, 'KOMBI', 'DOSTUPNO', 31000, 28000),
    ('NS-309-KC', 'Renault', 'Trafic', 2018, 'KOMBI', 'DOSTUPNO', 145000, 140000),
    ('NI-309-TA', 'Iveco', 'Daily', 2020, 'TERETNO', 'DOSTUPNO', 120000, 112000),
    ('NI-309-TB', 'Mercedes-Benz', 'Sprinter', 2023, 'TERETNO', 'DOSTUPNO', 15000, 14000),
    ('NI-309-TC', 'Fiat', 'Ducato', 2017, 'TERETNO', 'DOSTUPNO', 210000, 200000),
    ('KG-309-XX', 'Zastava', 'Yugo (otpisano 309)', 2005, 'PUTNICKO', 'OTPISANO', 310000, 300000);

-- Rezervacije: korisnik 1 (teodora309) vec ima 2 aktivne -> treca mora da vrati 409
INSERT INTO rezervacija (vozilo_id, korisnik_id, pocetak, kraj, status, km_pri_vracanju, kreirana) VALUES
    (3, 1, '2027-02-01 09:00:00', '2027-02-03 09:00:00', 'AKTIVNA', NULL, '2026-12-01 10:00:00'),
    (6, 1, '2027-02-10 08:00:00', '2027-02-12 18:00:00', 'AKTIVNA', NULL, '2026-12-01 10:05:00'),
    (2, 2, '2027-01-15 08:00:00', '2027-01-18 08:00:00', 'AKTIVNA', NULL, '2026-12-01 11:00:00'),
    (4, 2, '2026-11-10 08:00:00', '2026-11-12 08:00:00', 'ZAVRSENA', 87650, '2026-11-01 12:00:00'),
    (7, 3, '2027-01-20 10:00:00', '2027-01-22 10:00:00', 'OTKAZANA', NULL, '2026-11-20 09:30:00'),
    (9, 3, '2026-11-20 07:00:00', '2026-11-21 19:00:00', 'ZAVRSENA', 119400, '2026-11-15 14:00:00');

-- Istorija servisa; vozilo 5 je trenutno na servisu (zavrsetak = NULL)
INSERT INTO servis (vozilo_id, kilometraza, pocetak, zavrsetak, opis) VALUES
    (2, 40000, '2025-06-10 08:00:00', '2025-06-12 16:00:00', 'Redovan servis 309 - prag 14.000 km'),
    (4, 80000, '2026-03-02 08:00:00', '2026-03-03 15:00:00', 'Redovan servis 309 - prag 14.000 km'),
    (5, 102500, '2026-11-28 09:00:00', NULL, 'Automatski servis 309 - predjen prag 14.000 km');
