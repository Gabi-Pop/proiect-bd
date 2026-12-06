DELETE FROM alocare
WHERE id_proiect IN (SELECT id_proiect FROM proiect WHERE stare = 'anulat');