SELECT a.nume, a.prenume, a.functie
FROM angajat a
WHERE NOT EXISTS (SELECT 1 FROM sarcina s WHERE s.id_angajat = a.id_angajat);