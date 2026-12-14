package sn.isep.marche.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import sn.isep.marche.modele.ConflitException;
import sn.isep.marche.modele.EtatOffre;
import sn.isep.marche.modele.Offre;

public class OffreDaoJdbc implements OffreDao {

    private static final String SELECT = "SELECT o.*, p.nom AS produit_nom, b.nom AS boutique_nom, "
            + "(SELECT COALESCE(AVG(a.note), 0) FROM avis a WHERE a.offre_id = o.id) AS note_moyenne "
            + "FROM offre o JOIN produit p ON p.id = o.produit_id JOIN boutique b ON b.id = o.boutique_id ";

    @Override
    public long ajouter(Connection c, Offre o) throws SQLException {
        String sql = "INSERT INTO offre (produit_id, boutique_id, prix, stock_physique, stock_reserve, seuil_alerte, etat, active, date_creation) VALUES (?, ?, ?, ?, 0, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, o.getProduitId());
            ps.setLong(2, o.getBoutiqueId());
            ps.setBigDecimal(3, o.getPrix());
            ps.setInt(4, o.getStockPhysique());
            ps.setInt(5, o.getSeuilAlerte());
            ps.setString(6, o.getEtat().name());
            ps.setBoolean(7, o.isActive());
            ps.setTimestamp(8, Timestamp.valueOf(LocalDateTime.now()));
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                o.setId(rs.getLong(1));
                return o.getId();
            }
        }
    }

    @Override
    public Offre trouverParId(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SELECT + "WHERE o.id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? lire(rs) : null;
            }
        }
    }

    @Override
    public Offre trouverPourModification(Connection c, long id) throws SQLException {
        String sql = "SELECT o.*, p.nom AS produit_nom, b.nom AS boutique_nom, 0 AS note_moyenne "
                + "FROM offre o JOIN produit p ON p.id = o.produit_id JOIN boutique b ON b.id = o.boutique_id "
                + "WHERE o.id = ? FOR UPDATE";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? lire(rs) : null;
            }
        }
    }

    @Override
    public boolean existe(Connection c, long boutiqueId, long produitId, EtatOffre etat) throws SQLException {
        String sql = "SELECT 1 FROM offre WHERE boutique_id = ? AND produit_id = ? AND etat = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, boutiqueId);
            ps.setLong(2, produitId);
            ps.setString(3, etat.name());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    @Override
    public List<Offre> listerParBoutique(Connection c, long boutiqueId) throws SQLException {
        return listerAvec(c, SELECT + "WHERE o.boutique_id = ? ORDER BY p.nom", boutiqueId);
    }

    @Override
    public List<Offre> listerActivesParProduit(Connection c, long produitId) throws SQLException {
        return listerAvec(c, SELECT + "WHERE o.produit_id = ? AND o.active = TRUE ORDER BY o.prix", produitId);
    }

    @Override
    public List<Offre> listerSousSeuil(Connection c, long boutiqueId) throws SQLException {
        return listerAvec(c, SELECT + "WHERE o.boutique_id = ? AND o.stock_physique - o.stock_reserve < o.seuil_alerte ORDER BY p.nom", boutiqueId);
    }

    @Override
    public void modifierStock(Connection c, Offre o) throws SQLException {
        String sql = "UPDATE offre SET stock_physique = ?, stock_reserve = ?, version = version + 1 WHERE id = ? AND version = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, o.getStockPhysique());
            ps.setInt(2, o.getStockReserve());
            ps.setLong(3, o.getId());
            ps.setInt(4, o.getVersion());
            if (ps.executeUpdate() == 0) {
                throw new ConflitException("L'offre « " + o.getProduitNom() + " » a été modifiée entre-temps, veuillez réessayer");
            }
            o.setVersion(o.getVersion() + 1);
        }
    }

    @Override
    public void modifierPrix(Connection c, long id, BigDecimal prix) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE offre SET prix = ? WHERE id = ?")) {
            ps.setBigDecimal(1, prix);
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    @Override
    public void changerActivation(Connection c, long id, boolean active) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE offre SET active = ? WHERE id = ?")) {
            ps.setBoolean(1, active);
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    @Override
    public void desactiverParBoutique(Connection c, long boutiqueId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE offre SET active = FALSE WHERE boutique_id = ?")) {
            ps.setLong(1, boutiqueId);
            ps.executeUpdate();
        }
    }

    private List<Offre> listerAvec(Connection c, String sql, long parametre) throws SQLException {
        List<Offre> liste = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, parametre);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(lire(rs));
                }
            }
        }
        return liste;
    }

    private Offre lire(ResultSet rs) throws SQLException {
        Offre o = new Offre();
        o.setId(rs.getLong("id"));
        o.setProduitId(rs.getLong("produit_id"));
        o.setProduitNom(rs.getString("produit_nom"));
        o.setBoutiqueId(rs.getLong("boutique_id"));
        o.setBoutiqueNom(rs.getString("boutique_nom"));
        o.setPrix(rs.getBigDecimal("prix"));
        o.setStockPhysique(rs.getInt("stock_physique"));
        o.setStockReserve(rs.getInt("stock_reserve"));
        o.setSeuilAlerte(rs.getInt("seuil_alerte"));
        o.setEtat(EtatOffre.valueOf(rs.getString("etat")));
        o.setActive(rs.getBoolean("active"));
        o.setVersion(rs.getInt("version"));
        o.setNoteMoyenne(rs.getDouble("note_moyenne"));
        o.setDateCreation(rs.getTimestamp("date_creation").toLocalDateTime());
        return o;
    }
}
