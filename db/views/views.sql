-- Incarcarea fiecarui angajat: sarcini active si ore lucrate
CREATE OR REPLACE VIEW v_incarcare_angajati AS
SELECT 
    a.id_angajat,
    a.nume || ' ' || a.prenume AS angajat,
    d.denumire AS departament,
    COALESCE(s.sarcini_active, 0) AS sarcini_active,
    COALESCE(p.ore_total, 0) AS ore_total
FROM angajat a
JOIN departament d ON d.id_departament = a.id_departament
LEFT JOIN (SELECT id_angajat, COUNT(*) AS sarcini_active
    FROM sarcina 
    WHERE stare <> 'rezolvata'
    GROUP BY id_angajat) s ON s.id_angajat = a.id_angajat
LEFT JOIN (SELECT id_angajat, SUM(ore_lucrate) AS ore_total
    FROM pontaj
    GROUP BY id_angajat) p ON p.id_angajat = a.id_angajat;

-- Ore lucrate si numarul de sarcini pentru fiecare proiect
CREATE OR REPLACE VIEW v_ore_pe_proiect AS
SELECT 
    pr.id_proiect, 
    pr.denumire AS proiect,
    c.denumire AS client,
    pr.stare,
    COUNT(DISTINCT s.id_sarcina) AS nr_sarcini,
    COALESCE(SUM(po.ore_lucrate), 0) AS ore_lucrate
FROM proiect pr
JOIN client c ON c.id_client = pr.id_client
LEFT JOIN sarcina s ON s.id_proiect = pr.id_proiect
LEFT JOIN pontaj po ON po.id_sarcina = s.id_sarcina
GROUP BY pr.id_proiect, pr.denumire, c.denumire, pr.stare;

--Sarcini care si au depasit termenul, proiecte anulate sau ignorate
CREATE OR REPLACE VIEW v_sarcini_intarziate AS
SELECT
    s.id_sarcina,
    s.titlu,
    pr.denumire AS proiect,
    a.nume || ' ' || a.prenume AS responsabil,
    s.termen,
    CURRENT_DATE - s.termen AS zile_intarziere
FROM sarcina s
JOIN proiect pr ON pr.id_proiect = s.id_proiect
JOIN angajat a ON a.id_angajat = s.id_angajat
WHERE s.stare <> 'rezolvata' AND s.termen < CURRENT_DATE AND pr.stare <> 'anulat';

-- Livrabile nepredate cu termen depasit de predare
CREATE OR REPLACE VIEW v_livrabile_intarziate AS
SELECT
    l.id_livrabil,
    l.denumire AS livrabil,
    pr.denumire AS proiect,
    c.denumire AS client,
    l.termen_predare,
    l.stare,
    CURRENT_DATE - l.termen_predare AS zile_intarziere
FROM livrabil l 
JOIN proiect pr ON pr.id_proiect = l.id_proiect
JOIN client c ON c.id_client = pr.id_client
WHERE l.stare <> 'predat' AND l.termen_predare < CURRENT_DATE AND pr.stare <> 'anulat';

-- Stadiul fiecarui proiect: sarcini, livrabile si probleme tehnice
CREATE OR REPLACE VIEW v_stadiu_proiecte AS
SELECT
    pr.id_proiect,
    pr.denumire AS proiect,
    c.denumire AS client,
    pr.stare,
    pr.data_final,
    COALESCE(t.total, 0) AS total_sarcini,
    COALESCE(t.rezolvate, 0) AS sarcini_rezolvate,
    COALESCE(ROUND(100.0 * t.rezolvate / NULLIF(t.total, 0)), 0) AS procent_sarcini,
    COALESCE(l.total, 0) AS total_livrabile,
    COALESCE(l.predate, 0) AS livrabile_predate,
    COALESCE(pt.deschise, 0) AS probleme_deschise
FROM proiect pr
JOIN client c ON c.id_client = pr.id_client
LEFT JOIN (SELECT id_proiect, COUNT(*) AS total, COUNT(*) FILTER (WHERE stare = 'rezolvata') AS rezolvate
    FROM sarcina
    GROUP BY id_proiect) t ON t.id_proiect = pr.id_proiect
LEFT JOIN (SELECT id_proiect, COUNT(*) AS total, COUNT(*) FILTER (WHERE stare = 'predat') AS predate
    FROM livrabil
    GROUP BY id_proiect) l ON l.id_proiect = pr.id_proiect
LEFT JOIN (SELECT id_proiect, COUNT(*) AS deschise
    FROM problema_tehnica
    WHERE stare <> 'rezolvata'
    GROUP BY id_proiect) pt ON pt.id_proiect = pr.id_proiect;