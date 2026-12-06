SELECT s.titlu, p.denumire AS proiect, a.nume || ' ' || a.prenume AS responsabil, s.termen, CURRENT_DATE - s.termen AS zile_intarziate
FROM sarcina s
JOIN proiect p ON p.id_proiect = s.id_proiect
JOIN angajat a ON a.id_angajat = s.id_angajat
WHERE s.stare <> 'rezolvata' AND s.termen < CURRENT_DATE
ORDER BY zile_intarziate DESC;