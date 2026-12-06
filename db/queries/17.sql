SELECT stare, COUNT(*) AS nr_sarcini
FROM sarcina
GROUP BY stare
ORDER BY nr_sarcini DESC;