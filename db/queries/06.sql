SELECT p.denumire AS proiect, c.denumire AS client, m.nume || ' ' || m.prenume AS manager, p.stare
FROM proiect p
JOIN client c ON c.id_client = p.id_client
JOIN angajat m ON m.id_angajat = p.id_manager
ORDER BY p.denumire;