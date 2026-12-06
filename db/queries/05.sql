SELECT d.denumire AS departament, a.nume, a.prenume, a.functie
FROM angajat a
JOIN departament d ON d.id_departament = a.id_departament
ORDER BY d.denumire, a.nume;