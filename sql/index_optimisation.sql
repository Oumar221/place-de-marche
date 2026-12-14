USE place_de_marche;

CREATE INDEX idx_offre_produit ON offre (produit_id, active, prix);
CREATE INDEX idx_offre_actif_prix ON offre (active, prix);
CREATE INDEX idx_offre_note ON offre (active, note_moyenne);
CREATE INDEX idx_attribut ON attribut_produit (nom, valeur, produit_id);
CREATE INDEX idx_produit_marque ON produit (marque);
ALTER TABLE offre DROP INDEX fk_offre_produit;
ALTER TABLE attribut_produit DROP INDEX fk_attribut_produit;
ANALYZE TABLE offre, attribut_produit, produit;
