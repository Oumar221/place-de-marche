package sn.isep.marche.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import sn.isep.marche.modele.Categorie;

public class CategorieDaoJdbc implements CategorieDao {

    @Override
    public long ajouter(Connection c, Categorie cat) throws SQLException {
        String sql = "INSERT INTO categorie (nom, parent_id, taux_commission) VALUES (?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, cat.getNom());
            if (cat.getParentId() == null) {
                ps.setNull(2, Types.BIGINT);
            } else {
                ps.setLong(2, cat.getParentId());
            }
            ps.setBigDecimal(3, cat.getTauxCommission());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                cat.setId(rs.getLong(1));
                return cat.getId();
            }
        }
    }

    @Override
    public Categorie trouverParId(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT * FROM categorie WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? lire(rs) : null;
            }
        }
    }

    @Override
    public List<Categorie> listerToutes(Connection c) throws SQLException {
        List<Categorie> liste = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement("SELECT * FROM categorie ORDER BY nom");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                liste.add(lire(rs));
            }
        }
        return liste;
    }

    @Override
    public void modifierTaux(Connection c, long id, BigDecimal taux) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE categorie SET taux_commission = ? WHERE id = ?")) {
            ps.setBigDecimal(1, taux);
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    private Categorie lire(ResultSet rs) throws SQLException {
        Categorie cat = new Categorie();
        cat.setId(rs.getLong("id"));
        cat.setNom(rs.getString("nom"));
        long parent = rs.getLong("parent_id");
        cat.setParentId(rs.wasNull() ? null : parent);
        cat.setTauxCommission(rs.getBigDecimal("taux_commission"));
        return cat;
    }
}
