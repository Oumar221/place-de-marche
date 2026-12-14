package sn.isep.marche.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import sn.isep.marche.modele.EtatOffre;
import sn.isep.marche.modele.Offre;

public interface OffreDao {

    long ajouter(Connection c, Offre o) throws SQLException;

    Offre trouverParId(Connection c, long id) throws SQLException;

    Offre trouverPourModification(Connection c, long id) throws SQLException;

    boolean existe(Connection c, long boutiqueId, long produitId, EtatOffre etat) throws SQLException;

    List<Offre> listerParBoutique(Connection c, long boutiqueId) throws SQLException;

    List<Offre> listerActivesParProduit(Connection c, long produitId) throws SQLException;

    List<Offre> listerSousSeuil(Connection c, long boutiqueId) throws SQLException;

    void modifierStock(Connection c, Offre o) throws SQLException;

    void modifierPrix(Connection c, long id, BigDecimal prix) throws SQLException;

    void changerActivation(Connection c, long id, boolean active) throws SQLException;

    void desactiverParBoutique(Connection c, long boutiqueId) throws SQLException;
}
