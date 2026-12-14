SET NAMES utf8mb4;
DROP DATABASE IF EXISTS place_de_marche;
CREATE DATABASE place_de_marche CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE place_de_marche;

CREATE TABLE utilisateur (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nom VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    mot_de_passe VARCHAR(255) NOT NULL,
    sel VARCHAR(64) NOT NULL,
    telephone VARCHAR(30),
    role ENUM('CLIENT','VENDEUR','ADMIN') NOT NULL DEFAULT 'CLIENT',
    date_creation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE adresse (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    utilisateur_id BIGINT NOT NULL,
    libelle VARCHAR(50) NOT NULL,
    rue VARCHAR(200) NOT NULL,
    ville VARCHAR(100) NOT NULL,
    pays VARCHAR(100) NOT NULL DEFAULT 'Sénégal',
    telephone VARCHAR(30),
    par_defaut BOOLEAN NOT NULL DEFAULT FALSE,
    FOREIGN KEY (utilisateur_id) REFERENCES utilisateur(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE boutique (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    vendeur_id BIGINT NOT NULL UNIQUE,
    nom VARCHAR(100) NOT NULL UNIQUE,
    description TEXT,
    coordonnees_reversement VARCHAR(200) NOT NULL,
    statut ENUM('EN_ATTENTE','VALIDEE','SUSPENDUE') NOT NULL DEFAULT 'EN_ATTENTE',
    taux_commission DECIMAL(5,4) NULL,
    date_creation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (vendeur_id) REFERENCES utilisateur(id),
    INDEX idx_boutique_statut (statut)
) ENGINE=InnoDB;

CREATE TABLE categorie (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nom VARCHAR(100) NOT NULL,
    parent_id BIGINT NULL,
    taux_commission DECIMAL(5,4) NULL,
    FOREIGN KEY (parent_id) REFERENCES categorie(id)
) ENGINE=InnoDB;

CREATE TABLE produit (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nom VARCHAR(200) NOT NULL,
    description TEXT,
    marque VARCHAR(100),
    categorie_id BIGINT NOT NULL,
    date_creation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (categorie_id) REFERENCES categorie(id),
    INDEX idx_produit_categorie (categorie_id),
    INDEX idx_produit_marque (marque),
    FULLTEXT INDEX ft_produit (nom, description)
) ENGINE=InnoDB;

CREATE TABLE attribut_produit (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    produit_id BIGINT NOT NULL,
    nom VARCHAR(50) NOT NULL,
    valeur VARCHAR(100) NOT NULL,
    FOREIGN KEY (produit_id) REFERENCES produit(id) ON DELETE CASCADE,
    INDEX idx_attribut (nom, valeur, produit_id)
) ENGINE=InnoDB;

CREATE TABLE offre (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    produit_id BIGINT NOT NULL,
    boutique_id BIGINT NOT NULL,
    prix DECIMAL(12,2) NOT NULL,
    stock_physique INT NOT NULL DEFAULT 0,
    stock_reserve INT NOT NULL DEFAULT 0,
    seuil_alerte INT NOT NULL DEFAULT 5,
    etat ENUM('NEUF','OCCASION') NOT NULL DEFAULT 'NEUF',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    version INT NOT NULL DEFAULT 0,
    note_moyenne DECIMAL(3,2) NOT NULL DEFAULT 0,
    nb_avis INT NOT NULL DEFAULT 0,
    date_creation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (produit_id) REFERENCES produit(id),
    FOREIGN KEY (boutique_id) REFERENCES boutique(id),
    UNIQUE KEY uk_offre (boutique_id, produit_id, etat),
    INDEX idx_offre_produit (produit_id, active, prix),
    INDEX idx_offre_actif_prix (active, prix),
    INDEX idx_offre_note (active, note_moyenne),
    CHECK (stock_physique >= 0),
    CHECK (stock_reserve >= 0),
    CHECK (stock_reserve <= stock_physique)
) ENGINE=InnoDB;

CREATE TABLE mouvement_stock (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    offre_id BIGINT NOT NULL,
    type ENUM('ENTREE','SORTIE','RESERVATION','LIBERATION','AJUSTEMENT') NOT NULL,
    quantite INT NOT NULL,
    commentaire VARCHAR(200),
    date_mouvement DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (offre_id) REFERENCES offre(id),
    INDEX idx_mouvement_offre (offre_id, date_mouvement)
) ENGINE=InnoDB;

CREATE TABLE panier_ligne (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    client_id BIGINT NOT NULL,
    offre_id BIGINT NOT NULL,
    quantite INT NOT NULL,
    FOREIGN KEY (client_id) REFERENCES utilisateur(id) ON DELETE CASCADE,
    FOREIGN KEY (offre_id) REFERENCES offre(id),
    UNIQUE KEY uk_panier (client_id, offre_id),
    CHECK (quantite > 0)
) ENGINE=InnoDB;

CREATE TABLE commande (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    client_id BIGINT NOT NULL,
    adresse_id BIGINT NOT NULL,
    statut ENUM('EN_ATTENTE','PAYEE','EXPIREE','ANNULEE','REMBOURSEE','LIVREE') NOT NULL DEFAULT 'EN_ATTENTE',
    montant_total DECIMAL(12,2) NOT NULL,
    date_creation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (client_id) REFERENCES utilisateur(id),
    FOREIGN KEY (adresse_id) REFERENCES adresse(id),
    INDEX idx_commande_client (client_id, date_creation),
    INDEX idx_commande_statut (statut, date_creation)
) ENGINE=InnoDB;

CREATE TABLE sous_commande (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    commande_id BIGINT NOT NULL,
    boutique_id BIGINT NOT NULL,
    statut ENUM('EN_ATTENTE','PAYEE','EN_PREPARATION','EXPEDIEE','LIVREE','ANNULEE') NOT NULL DEFAULT 'EN_ATTENTE',
    montant DECIMAL(12,2) NOT NULL,
    FOREIGN KEY (commande_id) REFERENCES commande(id) ON DELETE CASCADE,
    FOREIGN KEY (boutique_id) REFERENCES boutique(id),
    INDEX idx_sc_boutique (boutique_id, statut)
) ENGINE=InnoDB;

CREATE TABLE ligne_commande (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sous_commande_id BIGINT NOT NULL,
    offre_id BIGINT NOT NULL,
    quantite INT NOT NULL,
    prix_unitaire DECIMAL(12,2) NOT NULL,
    taux_commission DECIMAL(5,4) NOT NULL,
    commission DECIMAL(12,2) NOT NULL,
    montant_net DECIMAL(12,2) NOT NULL,
    FOREIGN KEY (sous_commande_id) REFERENCES sous_commande(id) ON DELETE CASCADE,
    FOREIGN KEY (offre_id) REFERENCES offre(id)
) ENGINE=InnoDB;

CREATE TABLE paiement (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    commande_id BIGINT NOT NULL,
    transaction_id VARCHAR(100) NOT NULL UNIQUE,
    montant DECIMAL(12,2) NOT NULL,
    statut ENUM('INITIE','REUSSI','ECHOUE','REMBOURSE') NOT NULL DEFAULT 'INITIE',
    passerelle VARCHAR(30) NOT NULL DEFAULT 'SIMULEE',
    date_paiement DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (commande_id) REFERENCES commande(id),
    INDEX idx_paiement_commande (commande_id)
) ENGINE=InnoDB;

CREATE TABLE expedition (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sous_commande_id BIGINT NOT NULL UNIQUE,
    transporteur VARCHAR(100) NOT NULL,
    numero_suivi VARCHAR(100) NOT NULL UNIQUE,
    date_creation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (sous_commande_id) REFERENCES sous_commande(id)
) ENGINE=InnoDB;

CREATE TABLE evenement_suivi (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    expedition_id BIGINT NOT NULL,
    statut ENUM('PREPAREE','EXPEDIEE','EN_TRANSIT','LIVREE','ECHEC') NOT NULL,
    commentaire VARCHAR(200),
    date_evenement DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (expedition_id) REFERENCES expedition(id) ON DELETE CASCADE,
    INDEX idx_suivi (expedition_id, date_evenement)
) ENGINE=InnoDB;

CREATE TABLE avis (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    ligne_commande_id BIGINT NOT NULL UNIQUE,
    client_id BIGINT NOT NULL,
    offre_id BIGINT NOT NULL,
    note TINYINT NOT NULL,
    commentaire TEXT,
    date_avis DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (ligne_commande_id) REFERENCES ligne_commande(id),
    FOREIGN KEY (client_id) REFERENCES utilisateur(id),
    FOREIGN KEY (offre_id) REFERENCES offre(id),
    INDEX idx_avis_offre (offre_id),
    CHECK (note BETWEEN 1 AND 5)
) ENGINE=InnoDB;

CREATE TABLE parametre (
    cle VARCHAR(50) PRIMARY KEY,
    valeur VARCHAR(100) NOT NULL
) ENGINE=InnoDB;

INSERT INTO parametre (cle, valeur) VALUES ('commission.defaut', '0.10');
