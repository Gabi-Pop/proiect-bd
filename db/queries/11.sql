SELECT denumire, buget, (SELECT ROUND(AVG(buget), 2) FROM proiect) AS buget_mediu
FROM proiect
WHERE buget > (SELECT AVG(buget) FROM proiect)
ORDER BY buget DESC;