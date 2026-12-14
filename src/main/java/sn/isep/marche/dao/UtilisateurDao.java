package sn.isep.marche.dao;

import java.sql.Connection;
import java.sql.SQLException;
import sn.isep.marche.modele.Role;
import sn.isep.marche.modele.Utilisateur;

public interface UtilisateurDao {

    long ajouter(Connection c, Utilisateur u) throws SQLException;

    Utilisateur trouverParId(Connection c, long id) throws SQLException;

    Utilisateur trouverParEmail(Connection c, String email) throws SQLException;

    void changerRole(Connection c, long id, Role role) throws SQLException;
}
