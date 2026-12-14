package sn.isep.marche.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import sn.isep.marche.modele.EvenementSuivi;
import sn.isep.marche.modele.Expedition;

public interface ExpeditionDao {

    long ajouter(Connection c, Expedition e) throws SQLException;

    Expedition trouverParId(Connection c, long id) throws SQLException;

    Expedition trouverParSousCommande(Connection c, long sousCommandeId) throws SQLException;

    List<Expedition> listerParCommande(Connection c, long commandeId) throws SQLException;

    void ajouterEvenement(Connection c, EvenementSuivi ev) throws SQLException;
}
