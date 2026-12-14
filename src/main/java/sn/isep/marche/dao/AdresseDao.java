package sn.isep.marche.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import sn.isep.marche.modele.Adresse;

public interface AdresseDao {

    long ajouter(Connection c, Adresse a) throws SQLException;

    Adresse trouverParId(Connection c, long id) throws SQLException;

    List<Adresse> listerParUtilisateur(Connection c, long utilisateurId) throws SQLException;

    void retirerDefaut(Connection c, long utilisateurId) throws SQLException;

    void definirDefaut(Connection c, long id) throws SQLException;
}
