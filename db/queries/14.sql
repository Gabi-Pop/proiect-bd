SELECT pt.titlu, c.denumire AS client, pr.denumire AS proiect, pt.stare, pt.data_raportare
FROM problema_tehnica pt
JOIN client c ON c.id_client = pt.id_client
JOIN proiect pr ON pr.id_proiect = pt.id_proiect
WHERE pt.stare <> 'rezolvata'
ORDER BY pt.data_raportare;