package sn.isep.marche.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import sn.isep.marche.modele.LignePanier;

public interface PanierDao {

    List<LignePanier> lister(Connection c, long clientId) throws SQLException;

    LignePanier trouver(Connection c, long clientId, long offreId) throws SQLException;

    void ajouter(Connection c, long clientId, long offreId, int quantite) throws SQLException;

    void modifierQuantite(Connection c, long clientId, long offreId, int quantite) throws SQLException;

    void supprimer(Connection c, long clientId, long offreId) throws SQLException;

    void vider(Connection c, long clientId) throws SQLException;
}
