INSERT INTO departament (denumire) VALUES
    ('Dezvoltare Software'), ('Testare'), ('Suport tehnic'), ('Management al Proiectelor'), ('Adminstrare');

INSERT INTO rol (denumire) VALUES
    ('administrator'), ('project manager'), ('angajat'), ('client');

INSERT INTO angajat (nume, prenume, email, telefon, functie, data_angajarii, id_departament) VALUES
    ('Pop', 'Gabi', 'pop.gabi@firma.ro', '0740123456', 'Project Manager', '2014-11-03', 4),
    ('Pop', 'Andrei', 'pop.andrei@firma.ro', '0740654321', 'Programator', '2024-06-12', 1),
    ('Tămaș', 'Raul', 'tamas.raul@firma.ro', '0740123321', 'Programator', '2026-03-20', 1),
    ('Băbuț', 'Daniel', 'babut.daniel@firma.ro', '0740321123', 'Tester', '2025-06-07', 2),
    ('Băbuț', 'Alex', 'babut.alex@firma.ro', '0750123456', 'Tehnician suport', '2023-07-17', 3),
    ('Cîrmaci', 'Andrei', 'cirmaci.andrei@firma.ro', '0750654321', 'Administrator', '2022-12-02', 5),
    ('Făt', 'George', 'fat.george@firma.ro', '0745123123', 'Project manager', '2015-09-25', 4),
    ('Pop', 'Ion', 'pop.ion@firma.ro', '0745123456', 'Programator', '2021-10-30', 1),
    ('Gherman', 'David', 'gherman.david@firma.ro', '0745555555', 'Tester', '2020-05-13', 2);

INSERT INTO client (denumire, email, telefon, adresa) VALUES
    ('Alpha Retail SRL', 'contact@alpharetail.ro', '0264100100', 'Cluj-Napoca, Str. Memorandumului 10'),
    ('Beta Logistics SA', 'office@betalogistics.ro', '0262200200', 'Baia Mare, Bd. Unirii 25'),
    ('Gamma Clinic SRL', 'it@gammaclinic.ro', '0265300300', 'Târgu Mureș, Str. Gheorghe Doja 3'),
    ('Delta Media SRL', 'hello@deltamedia.ro', '0268400400', 'Brașov, Str. Lungă 12');

INSERT INTO utilizator (username, parola_hash, id_rol, id_angajat, id_client) VALUES
    ('admin', 'parola1', 1, 6, NULL),
    ('gabi.pop', 'parola2', 2, 1, NULL),
    ('andrei.pop', 'parola3', 3, 2, NULL),
    ('daniel.babut', 'parola4', 3, 4, NULL),
    ('alex.babut', 'parola5', 3, 5, NULL),
    ('alpha_retail', 'parola6', 4, NULL, 1),
    ('beta_log', 'parola7', 4, NULL, 2);

INSERT INTO proiect (denumire, descriere, data_inceput, data_final, buget, stare, id_client, id_manager) VALUES
    ('Magazin online Alpha', 'Magazin online cu coș și plăți', '2026-01-10', '2026-06-30', 45000, 'finalizat', 1, 1),
    ('Aplicație mobilă Beta', 'Aplicație mobilă pentru curieri', '2026-03-01', '2026-12-15', 80000, 'in_lucru', 2, 7),
    ('Portal pacienți Gamma', 'Portal de programări pentru pacienți', '2026-05-15', '2027-02-28', 60000, 'in_lucru', 3, 1),
    ('Site prezentare Delta', 'Site de prezentare', '2026-02-01', '2026-04-30', 12000, 'anulat', 4, 7),
    ('Mentenanță Alpha', 'Mentenanță și suport pentru magazin', '2026-07-01', '2026-12-31', 20000, 'in_lucru', 1, 1);

INSERT INTO alocare (id_angajat, id_proiect, rol_in_proiect, data_alocare) VALUES
    (1, 1, 'Project manager', '2026-01-10'),
    (2, 1, 'Dezvoltator backend', '2026-01-10'),
    (8, 1, 'Dezvoltator frontend', '2026-01-12'),
    (4, 1, 'Tester', '2026-02-01'),
    (7, 2, 'Project manager', '2026-03-01'),
    (8, 2, 'Dezvoltator frontend', '2026-03-05'),
    (3, 2, 'Dezvoltator backend', '2026-03-20'),
    (9, 2, 'Tester', '2026-04-01'),
    (1, 3, 'Project manager', '2026-05-15'),
    (8, 3, 'Analist', '2026-05-20'),
    (2, 3, 'Dezvoltator backend', '2026-06-01'),
    (9, 3, 'Tester', '2026-10-01'),
    (7, 4, 'Project manager', '2026-02-01'),
    (8, 4, 'Dezvoltator frontend', '2026-02-01'),
    (1, 5, 'Project manager', '2026-07-01'),
    (5, 5, 'Suport tehnic', '2026-07-01');

INSERT INTO livrabil (denumire, termen_predare, data_predare, stare, id_proiect) VALUES
    ('Aplicație web', '2026-06-15', '2026-06-14', 'predat', 1),
    ('Documentație', '2026-06-30', '2026-06-29', 'predat', 1),
    ('Prototip', '2026-06-30', '2026-06-28', 'predat', 2),
    ('Versiune beta', '2026-10-31', NULL, 'in_pregatire', 2),
    ('Analiză cerințe', '2026-06-30', '2026-06-27', 'predat', 3),
    ('Modul programări', '2026-12-15', NULL, 'in_pregatire', 3);

INSERT INTO sarcina (titlu, descriere, prioritate, stare, data_creare, termen, data_finalizare, id_proiect, id_angajat) VALUES
    ('Proiectare bază de date', 'Schema bazei de date', 'mare', 'rezolvata', '2026-01-12', '2026-02-01', '2026-01-30', 1, 2),
    ('Implementare coș cumpărături', 'Coș și checkout', 'medie', 'rezolvata', '2026-02-02', '2026-04-15', '2026-04-10', 1, 8),
    ('Testare plăți', 'Teste pentru plata cu cardul', 'mare', 'rezolvata', '2026-04-16', '2026-05-20', '2026-05-18', 1, 4),
    ('Design interfață', 'Machete aplicație', 'medie', 'rezolvata', '2026-03-05', '2026-05-01', '2026-04-28', 2, 8),
    ('Autentificare', 'Login și înregistrare', 'urgenta', 'in_lucru', '2026-09-01', '2026-10-15', NULL, 2, 3),
    ('Notificări push', 'Notificări pentru curieri', 'medie', 'deschisa', '2026-10-01', '2026-11-10', NULL, 2, 3),
    ('Testare pe Android', 'Teste pe dispozitive Android', 'mare', 'in_lucru', '2026-10-20', '2026-12-01', NULL, 2, 9),
    ('Analiză cerințe', 'Interviuri cu medicii', 'mare', 'rezolvata', '2026-05-20', '2026-06-30', '2026-06-25', 3, 8),
    ('Modul programări', 'Programări online', 'mare', 'in_lucru', '2026-07-01', '2026-12-10', NULL, 3, 2),
    ('Testare module', 'Plan de testare', 'medie', 'deschisa', '2026-11-01', '2026-11-30', NULL, 3, 9),
    ('Configurare server', 'Server de producție', 'scazuta', 'in_lucru', '2026-07-05', '2026-11-15', NULL, 5, 5),
    ('Raport lunar', 'Raport de mentenanță', 'medie', 'rezolvata', '2026-10-01', '2026-10-31', '2026-10-30', 5, 5);

INSERT INTO pontaj (data_lucru, ore_lucrate, descriere, id_sarcina, id_angajat) VALUES
    ('2026-01-15', 6.00, 'Modelare tabele', 1, 2),
    ('2026-01-20', 7.50, 'Scripturi SQL', 1, 2),
    ('2026-02-10', 8.00, 'Pagina coș', 2, 8),
    ('2026-03-05', 8.00, 'Plata în coș', 2, 8),
    ('2026-04-20', 4.00, 'Teste plăți', 3, 4),
    ('2026-05-05', 6.00, 'Teste plăți', 3, 4),
    ('2026-03-10', 5.00, 'Machete', 4, 8),
    ('2026-04-02', 6.50, 'Machete', 4, 8),
    ('2026-09-10', 8.00, 'Ecran login', 5, 3),
    ('2026-09-15', 7.00, 'Ecran login', 5, 3),
    ('2026-10-05', 3.00, 'Studiu notificări', 6, 3),
    ('2026-10-25', 4.00, 'Teste Android', 7, 9),
    ('2026-05-25', 6.00, 'Interviuri', 8, 8),
    ('2026-06-10', 7.00, 'Specificații', 8, 8),
    ('2026-07-15', 8.00, 'Programări', 9, 2),
    ('2026-08-20', 8.00, 'Programări', 9, 2),
    ('2026-11-10', 5.00, 'Programări', 9, 8),
    ('2026-11-05', 2.50, 'Plan de testare', 10, 9),
    ('2026-07-10', 4.00, 'Instalare server', 11, 5),
    ('2026-10-12', 3.00, 'Redactare raport', 12, 5),
    ('2026-10-28', 2.00, 'Redactare raport', 12, 5);

INSERT INTO problema_tehnica (titlu, descriere, stare, data_raportare, data_rezolvare, id_client, id_proiect, id_angajat) VALUES
    ('Eroare la plata cu cardul', 'Plata este respinsă la unele carduri', 'rezolvata', '2026-06-05', '2026-06-08', 1, 1, 2),
    ('Aplicația se blochează', 'Blocare la pornire pe Android 12', 'in_lucru', '2026-10-10', NULL, 2, 2, 3),
    ('Notificările nu ajung', 'Notificările întârzie sau lipsesc', 'deschisa', '2026-11-02', NULL, 2, 2, NULL),
    ('Încărcare lentă a paginii', 'Pagina de produse se încarcă greu', 'rezolvata', '2026-09-01', '2026-09-05', 1, 5, 5),
    ('Date pacienți afișate greșit', 'Nume inversate în listă', 'deschisa', '2026-11-12', NULL, 3, 3, NULL);