package sn.isep.marche.dao;

import java.sql.Connection;
import java.sql.SQLException;

public interface ParametreDao {

    String lire(Connection c, String cle) throws SQLException;

    void ecrire(Connection c, String cle, String valeur) throws SQLException;
}
