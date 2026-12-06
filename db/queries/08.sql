SELECT a.nume, a.prenume, COUNT(s.id_sarcina) AS nr_sarcini
FROM angajat a
LEFT JOIN sarcina s ON s.id_angajat = a.id_angajat
GROUP BY a.id_angajat, a.nume, a.prenume
ORDER BY nr_sarcini DESC, a.nume;