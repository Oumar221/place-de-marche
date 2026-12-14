package sn.isep.marche.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import sn.isep.marche.modele.AttributProduit;
import sn.isep.marche.modele.Produit;

public class ProduitDaoJdbc implements ProduitDao {

    private static final String SELECT = "SELECT p.*, c.nom AS categorie_nom FROM produit p JOIN categorie c ON c.id = p.categorie_id ";

    @Override
    public long ajouter(Connection c, Produit p) throws SQLException {
        String sql = "INSERT INTO produit (nom, description, marque, categorie_id, date_creation) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, p.getNom());
            ps.setString(2, p.getDescription());
            ps.setString(3, p.getMarque());
            ps.setLong(4, p.getCategorieId());
            ps.setTimestamp(5, Timestamp.valueOf(LocalDateTime.now()));
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                p.setId(rs.getLong(1));
            }
        }
        if (!p.getAttributs().isEmpty()) {
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO attribut_produit (produit_id, nom, valeur) VALUES (?, ?, ?)")) {
                for (AttributProduit a : p.getAttributs()) {
                    ps.setLong(1, p.getId());
                    ps.setString(2, a.getNom());
                    ps.setString(3, a.getValeur());
                    ps.addBatch();
                }
                ps.executeBatch();
            }
        }
        return p.getId();
    }

    @Override
    public Produit trouverParId(Connection c, long id) throws SQLException {
        Produit p = null;
        try (PreparedStatement ps = c.prepareStatement(SELECT + "WHERE p.id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    p = lire(rs);
                }
            }
        }
        if (p != null) {
            try (PreparedStatement ps = c.prepareStatement("SELECT * FROM attribut_produit WHERE produit_id = ? ORDER BY nom")) {
                ps.setLong(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        AttributProduit a = new AttributProduit(rs.getString("nom"), rs.getString("valeur"));
                        a.setId(rs.getLong("id"));
                        a.setProduitId(id);
                        p.getAttributs().add(a);
                    }
                }
            }
        }
        return p;
    }

    @Override
    public List<Produit> lister(Connection c, String texte, int page, int taille) throws SQLException {
        List<Produit> liste = new ArrayList<>();
        boolean filtre = texte != null && !texte.isBlank();
        String sql = SELECT + (filtre ? "WHERE p.nom LIKE ? " : "") + "ORDER BY p.nom LIMIT ? OFFSET ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            int i = 1;
            if (filtre) {
                ps.setString(i++, "%" + texte.trim() + "%");
            }
            ps.setInt(i++, taille);
            ps.setInt(i, page * taille);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(lire(rs));
                }
            }
        }
        return liste;
    }

    @Override
    public int compter(Connection c, String texte) throws SQLException {
        boolean filtre = texte != null && !texte.isBlank();
        String sql = "SELECT COUNT(*) FROM produit p" + (filtre ? " WHERE p.nom LIKE ?" : "");
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            if (filtre) {
                ps.setString(1, "%" + texte.trim() + "%");
            }
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private Produit lire(ResultSet rs) throws SQLException {
        Produit p = new Produit();
        p.setId(rs.getLong("id"));
        p.setNom(rs.getString("nom"));
        p.setDescription(rs.getString("description"));
        p.setMarque(rs.getString("marque"));
        p.setCategorieId(rs.getLong("categorie_id"));
        p.setCategorieNom(rs.getString("categorie_nom"));
        p.setDateCreation(rs.getTimestamp("date_creation").toLocalDateTime());
        return p;
    }
}
