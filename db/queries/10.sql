SELECT c.denumire AS client, COUNT(p.id_proiect) AS nr_proiecte, SUM(p.buget) AS buget_total
FROM client c
JOIN proiect p ON p.id_client = c.id_client
GROUP BY c.id_client, c.denumire
HAVING SUM(p.buget) > 60000
ORDER BY buget_total DESC;