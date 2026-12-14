package sn.isep.marche.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import sn.isep.marche.modele.LigneCommande;

public interface LigneCommandeDao {

    long ajouter(Connection c, LigneCommande l) throws SQLException;

    LigneCommande trouverParId(Connection c, long id) throws SQLException;

    List<LigneCommande> listerParSousCommandes(Connection c, List<Long> sousCommandeIds) throws SQLException;

    List<LigneCommande> listerParSousCommande(Connection c, long sousCommandeId) throws SQLException;
}
