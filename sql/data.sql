SET NAMES utf8mb4;
USE place_de_marche;

INSERT INTO utilisateur (id, nom, email, mot_de_passe, sel, telephone, role) VALUES
(1, 'Administrateur', 'admin@marche.sn', 'yuBaSsRLt2IZVa/d0PlgQnlQ9r6U8NNBrQMHsDaQpl8=', 'aLjNskQCJCCb1WpbgiU3uw==', '771000000', 'ADMIN'),
(2, 'Awa Ndiaye', 'awa@marche.sn', '9mCVjaLbWaR1KElWy9lm1FqGQtSG0qGvffoulsdDChA=', 'ufFmZjMHFEyeXUpKZ9H+EQ==', '772000001', 'VENDEUR'),
(3, 'Moussa Fall', 'moussa@marche.sn', '1VpsJVVpzhG9HXWsGCm65+CMN4ii3juCgq24HPj9xwM=', 'ioRnPjNHRromjmDhB+tgZg==', '772000002', 'VENDEUR'),
(4, 'Fatou Sarr', 'fatou@marche.sn', 'IioLiEnK6OpOuvTm2Wd8DYAhaM5Q03D8Jrd1TI29HJM=', '6LAsgT2GMWeImntSHJdfLg==', '772000003', 'CLIENT'),
(5, 'Client Test', 'client@marche.sn', '4KMYjhSttZ8jO/zOXN5Yju/nrNJGT7CsRyDdvy3vwPo=', '3VpWu7KVpq34MPMJ3RpLhQ==', '773000001', 'CLIENT'),
(6, 'Ibrahima Diop', 'ibrahima@marche.sn', 'Rg1N6OgPMBF79lcGpX/zZIrkxbOVDSuSqrFUXXhN/uI=', 'Oyq1ov6BQWOqvzkgm3qWxg==', '773000002', 'CLIENT');

INSERT INTO adresse (utilisateur_id, libelle, rue, ville, pays, telephone, par_defaut) VALUES
(5, 'Maison', 'Cité Keur Gorgui, Villa 12', 'Dakar', 'Sénégal', '773000001', TRUE),
(5, 'Bureau', 'Sphère ministérielle, Diamniadio', 'Diamniadio', 'Sénégal', '773000001', FALSE),
(6, 'Maison', 'HLM Grand Yoff', 'Dakar', 'Sénégal', '773000002', TRUE);

INSERT INTO boutique (id, vendeur_id, nom, description, coordonnees_reversement, statut, taux_commission) VALUES
(1, 2, 'Kaay Mode', 'Vêtements et accessoires en wax', 'Wave 772000001', 'VALIDEE', NULL),
(2, 3, 'Teranga Tech', 'Téléphones et accessoires', 'Orange Money 772000002', 'VALIDEE', 0.0800),
(3, 4, 'Dakar Déco', 'Décoration artisanale', 'Wave 772000003', 'EN_ATTENTE', NULL);

INSERT INTO categorie (id, nom, parent_id, taux_commission) VALUES
(1, 'Mode', NULL, NULL),
(2, 'Vêtements', 1, NULL),
(3, 'Chaussures', 1, 0.0900),
(4, 'Électronique', NULL, 0.1200),
(5, 'Téléphones', 4, NULL),
(6, 'Accessoires', 4, 0.1500),
(7, 'Maison', NULL, 0.0800);

INSERT INTO produit (id, nom, description, marque, categorie_id) VALUES
(1, 'Chemise wax manches courtes', 'Chemise en coton imprimé wax, coupe ajustée', 'Kaay', 2),
(2, 'Robe wax longue', 'Robe longue en tissu wax fait main', 'Kaay', 2),
(3, 'Boubou brodé homme', 'Grand boubou en bazin brodé', 'Getzner', 2),
(4, 'Sandales en cuir', 'Sandales artisanales en cuir de Ngaye', 'Ngaye', 3),
(5, 'Baskets toile', 'Baskets légères en toile', 'Kaay', 3),
(6, 'Smartphone Tecno Spark 20', 'Écran 6,6 pouces, 128 Go', 'Tecno', 5),
(7, 'Smartphone Samsung Galaxy A15', 'Écran 6,5 pouces, 128 Go', 'Samsung', 5),
(8, 'Écouteurs Bluetooth', 'Écouteurs sans fil, autonomie 20 h', 'Oraimo', 6),
(9, 'Chargeur rapide 33W', 'Chargeur USB-C charge rapide', 'Oraimo', 6),
(10, 'Coque de protection', 'Coque silicone antichoc', 'Generique', 6),
(11, 'Panier tressé', 'Panier en osier tressé à la main', 'Artisanat', 7),
(12, 'Coussin wax', 'Housse de coussin en wax 45x45', 'Kaay', 7);

INSERT INTO attribut_produit (produit_id, nom, valeur) VALUES
(1, 'couleur', 'bleu'),
(1, 'taille', 'm'),
(1, 'matiere', 'coton'),
(2, 'couleur', 'rouge'),
(2, 'taille', 'l'),
(2, 'matiere', 'coton'),
(3, 'couleur', 'blanc'),
(3, 'taille', 'xl'),
(3, 'matiere', 'bazin'),
(4, 'couleur', 'marron'),
(4, 'taille', '42'),
(4, 'matiere', 'cuir'),
(5, 'couleur', 'blanc'),
(5, 'taille', '41'),
(5, 'matiere', 'toile'),
(6, 'couleur', 'noir'),
(6, 'stockage', '128 go'),
(7, 'couleur', 'bleu'),
(7, 'stockage', '128 go'),
(8, 'couleur', 'noir'),
(9, 'couleur', 'blanc'),
(10, 'couleur', 'rouge'),
(11, 'couleur', 'beige'),
(11, 'matiere', 'osier'),
(12, 'couleur', 'jaune'),
(12, 'matiere', 'coton');

INSERT INTO offre (id, produit_id, boutique_id, prix, stock_physique, stock_reserve, seuil_alerte, etat) VALUES
(1, 1, 1, 7500.00, 25, 0, 5, 'NEUF'),
(2, 2, 1, 15000.00, 12, 0, 3, 'NEUF'),
(3, 3, 1, 35000.00, 6, 0, 2, 'NEUF'),
(4, 4, 1, 12000.00, 20, 0, 5, 'NEUF'),
(5, 5, 1, 9000.00, 4, 0, 5, 'NEUF'),
(6, 12, 1, 5000.00, 30, 0, 5, 'NEUF'),
(7, 11, 1, 8000.00, 10, 0, 3, 'NEUF'),
(8, 6, 2, 89000.00, 15, 0, 3, 'NEUF'),
(9, 7, 2, 115000.00, 8, 0, 3, 'NEUF'),
(10, 8, 2, 15000.00, 40, 0, 10, 'NEUF'),
(11, 9, 2, 7000.00, 50, 0, 10, 'NEUF'),
(12, 10, 2, 2500.00, 60, 0, 10, 'NEUF'),
(13, 6, 2, 55000.00, 3, 0, 1, 'OCCASION'),
(14, 1, 2, 7000.00, 10, 0, 2, 'NEUF'),
(15, 12, 2, 4500.00, 15, 0, 3, 'NEUF');

INSERT INTO mouvement_stock (offre_id, type, quantite, commentaire)
SELECT id, 'ENTREE', stock_physique, 'Stock initial' FROM offre;

