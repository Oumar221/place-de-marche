USE place_de_marche;

EXPLAIN SELECT a.nom, a.valeur, COUNT(*) FROM offre o JOIN produit p ON p.id = o.produit_id JOIN attribut_produit a ON a.produit_id = p.id WHERE o.active = TRUE AND p.marque IN ('Kaay') GROUP BY a.nom, a.valeur;

EXPLAIN SELECT COUNT(*) FROM offre o JOIN produit p ON p.id = o.produit_id WHERE o.active = TRUE AND EXISTS (SELECT 1 FROM attribut_produit ap WHERE ap.produit_id = p.id AND ap.nom = 'couleur' AND ap.valeur IN ('rouge'));

EXPLAIN SELECT p.marque, COUNT(*) FROM offre o JOIN produit p ON p.id = o.produit_id WHERE o.active = TRUE AND p.marque IS NOT NULL GROUP BY p.marque;

EXPLAIN SELECT o.id FROM offre o JOIN produit p ON p.id = o.produit_id WHERE o.active = TRUE AND o.prix <= 20000 ORDER BY o.prix LIMIT 20;

EXPLAIN SELECT o.id FROM offre o JOIN produit p ON p.id = o.produit_id WHERE o.active = TRUE AND MATCH(p.nom, p.description) AGAINST ('+chemise*' IN BOOLEAN MODE) LIMIT 20;

EXPLAIN SELECT o.* FROM offre o WHERE o.produit_id = 150 AND o.active = TRUE ORDER BY o.prix;
