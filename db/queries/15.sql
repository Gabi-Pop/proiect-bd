SELECT pr.denumire AS proiect, ROUND(AVG(pt.data_rezolvare - pt.data_raportare), 1) AS zile_medii_rezolvare
FROM problema_tehnica pt
JOIN proiect pr ON pr.id_proiect = pt.id_proiect
WHERE pt.data_rezolvare IS NOT NULL
GROUP BY pr.id_proiect, pr.denumire;