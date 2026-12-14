package sn.isep.marche.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class ParametreDaoJdbc implements ParametreDao {

    @Override
    public String lire(Connection c, String cle) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT valeur FROM parametre WHERE cle = ?")) {
            ps.setString(1, cle);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    @Override
    public void ecrire(Connection c, String cle, String valeur) throws SQLException {
        String sql = "INSERT INTO parametre (cle, valeur) VALUES (?, ?) ON DUPLICATE KEY UPDATE valeur = VALUES(valeur)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, cle);
            ps.setString(2, valeur);
            ps.executeUpdate();
        }
    }
}
