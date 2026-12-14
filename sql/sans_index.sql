USE place_de_marche;

CREATE INDEX fk_offre_produit ON offre (produit_id);
CREATE INDEX fk_attribut_produit ON attribut_produit (produit_id);
ALTER TABLE offre DROP INDEX idx_offre_produit, DROP INDEX idx_offre_actif_prix, DROP INDEX idx_offre_note;
ALTER TABLE attribut_produit DROP INDEX idx_attribut;
ALTER TABLE produit DROP INDEX idx_produit_marque;
ANALYZE TABLE offre, attribut_produit, produit;
