package sn.isep.marche.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import sn.isep.marche.modele.SousCommande;
import sn.isep.marche.modele.StatutSousCommande;

public interface SousCommandeDao {

    long ajouter(Connection c, SousCommande sc) throws SQLException;

    SousCommande trouverParId(Connection c, long id) throws SQLException;

    List<SousCommande> listerParCommande(Connection c, long commandeId) throws SQLException;

    List<SousCommande> listerParBoutique(Connection c, long boutiqueId) throws SQLException;

    void changerStatut(Connection c, long id, StatutSousCommande statut) throws SQLException;
}
