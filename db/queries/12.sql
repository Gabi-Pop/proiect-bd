SELECT denumire, email
FROM client
WHERE id_client IN (SELECT id_client FROM proiect WHERE stare = 'in_lucru');