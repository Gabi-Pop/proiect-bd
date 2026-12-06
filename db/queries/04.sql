SELECT titlu, prioritate, stare, termen
FROM sarcina
WHERE stare <> 'rezolvata'
ORDER BY termen;