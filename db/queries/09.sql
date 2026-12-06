SELECT pr.denumire AS proiect, SUM(po.ore_lucrate) AS ore_lucrate
FROM pontaj po
JOIN sarcina s ON s.id_sarcina = po.id_sarcina
JOIN proiect pr ON pr.id_proiect = s.id_proiect
GROUP BY pr.id_proiect, pr.denumire
ORDER BY ore_lucrate DESC;