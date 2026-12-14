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
import sn.isep.marche.modele.Boutique;
import sn.isep.marche.modele.StatutBoutique;

public class BoutiqueDaoJdbc implements BoutiqueDao {

    private static final String SELECT = "SELECT b.*, u.nom AS vendeur_nom FROM boutique b JOIN utilisateur u ON u.id = b.vendeur_id ";

    @Override
    public long ajouter(Connection c, Boutique b) throws SQLException {
        String sql = "INSERT INTO boutique (vendeur_id, nom, description, coordonnees_reversement, statut, taux_commission, date_creation) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, b.getVendeurId());
            ps.setString(2, b.getNom());
            ps.setString(3, b.getDescription());
            ps.setString(4, b.getCoordonneesReversement());
            ps.setString(5, b.getStatut().name());
            ps.setBigDecimal(6, b.getTauxCommission());
            ps.setTimestamp(7, Timestamp.valueOf(LocalDateTime.now()));
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                b.setId(rs.getLong(1));
                return b.getId();
            }
        }
    }

    @Override
    public Boutique trouverParId(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SELECT + "WHERE b.id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? lire(rs) : null;
            }
        }
    }

    @Override
    public Boutique trouverParVendeur(Connection c, long vendeurId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SELECT + "WHERE b.vendeur_id = ?")) {
            ps.setLong(1, vendeurId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? lire(rs) : null;
            }
        }
    }

    @Override
    public List<Boutique> lister(Connection c, StatutBoutique statut) throws SQLException {
        List<Boutique> liste = new ArrayList<>();
        String sql = SELECT + (statut == null ? "" : "WHERE b.statut = ? ") + "ORDER BY b.date_creation DESC";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            if (statut != null) {
                ps.setString(1, statut.name());
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(lire(rs));
                }
            }
        }
        return liste;
    }

    @Override
    public void changerStatut(Connection c, long id, StatutBoutique statut) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE boutique SET statut = ? WHERE id = ?")) {
            ps.setString(1, statut.name());
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    @Override
    public void modifierTaux(Connection c, long id, BigDecimal taux) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE boutique SET taux_commission = ? WHERE id = ?")) {
            ps.setBigDecimal(1, taux);
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    private Boutique lire(ResultSet rs) throws SQLException {
        Boutique b = new Boutique();
        b.setId(rs.getLong("id"));
        b.setVendeurId(rs.getLong("vendeur_id"));
        b.setVendeurNom(rs.getString("vendeur_nom"));
        b.setNom(rs.getString("nom"));
        b.setDescription(rs.getString("description"));
        b.setCoordonneesReversement(rs.getString("coordonnees_reversement"));
        b.setStatut(StatutBoutique.valueOf(rs.getString("statut")));
        b.setTauxCommission(rs.getBigDecimal("taux_commission"));
        b.setDateCreation(rs.getTimestamp("date_creation").toLocalDateTime());
        return b;
    }
}
