SELECT p.denumire, p.stare
FROM proiect p
LEFT JOIN livrabil l ON l.id_proiect = p.id_proiect AND l.stare = 'predat'
WHERE l.id_livrabil IS NULL;