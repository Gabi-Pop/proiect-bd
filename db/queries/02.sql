SELECT denumire, buget, data_final
FROM proiect
WHERE stare ='in_lucru' AND buget > 50000
ORDER BY buget DESC;