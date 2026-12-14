package sn.isep.marche.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import sn.isep.marche.modele.LigneReleve;

public class ReleveDaoJdbc implements ReleveDao {

    private static final String VENDUES = "sc.statut IN ('PAYEE','EN_PREPARATION','EXPEDIEE','LIVREE')";

    @Override
    public List<LigneReleve> lignesVendues(Connection c, long boutiqueId, LocalDateTime debut, LocalDateTime fin) throws SQLException {
        List<LigneReleve> liste = new ArrayList<>();
        String sql = "SELECT cmd.id AS commande_id, sc.id AS sc_id, cmd.date_creation, p.nom, lc.quantite, lc.prix_unitaire, lc.commission, lc.montant_net "
                + "FROM ligne_commande lc JOIN sous_commande sc ON sc.id = lc.sous_commande_id "
                + "JOIN commande cmd ON cmd.id = sc.commande_id JOIN offre o ON o.id = lc.offre_id JOIN produit p ON p.id = o.produit_id "
                + "WHERE sc.boutique_id = ? AND " + VENDUES + " AND cmd.date_creation >= ? AND cmd.date_creation < ? "
                + "ORDER BY cmd.date_creation, lc.id";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, boutiqueId);
            ps.setTimestamp(2, Timestamp.valueOf(debut));
            ps.setTimestamp(3, Timestamp.valueOf(fin));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    LigneReleve l = new LigneReleve();
                    l.setCommandeId(rs.getLong("commande_id"));
                    l.setSousCommandeId(rs.getLong("sc_id"));
                    l.setDate(rs.getTimestamp("date_creation").toLocalDateTime());
                    l.setProduitNom(rs.getString("nom"));
                    l.setQuantite(rs.getInt("quantite"));
                    l.setPrixUnitaire(rs.getBigDecimal("prix_unitaire"));
                    l.setMontantBrut(l.getPrixUnitaire().multiply(BigDecimal.valueOf(l.getQuantite())));
                    l.setCommission(rs.getBigDecimal("commission"));
                    l.setMontantNet(rs.getBigDecimal("montant_net"));
                    liste.add(l);
                }
            }
        }
        return liste;
    }

    @Override
    public BigDecimal chiffreAffaires(Connection c, long boutiqueId, LocalDateTime debut, LocalDateTime fin) throws SQLException {
        String sql = "SELECT COALESCE(SUM(sc.montant), 0) FROM sous_commande sc JOIN commande cmd ON cmd.id = sc.commande_id "
                + "WHERE sc.boutique_id = ? AND " + VENDUES + " AND cmd.date_creation >= ? AND cmd.date_creation < ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, boutiqueId);
            ps.setTimestamp(2, Timestamp.valueOf(debut));
            ps.setTimestamp(3, Timestamp.valueOf(fin));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getBigDecimal(1);
            }
        }
    }

    @Override
    public BigDecimal commissionsPercues(Connection c, LocalDateTime debut, LocalDateTime fin) throws SQLException {
        String sql = "SELECT COALESCE(SUM(lc.commission), 0) FROM ligne_commande lc JOIN sous_commande sc ON sc.id = lc.sous_commande_id "
                + "JOIN commande cmd ON cmd.id = sc.commande_id WHERE " + VENDUES + " AND cmd.date_creation >= ? AND cmd.date_creation < ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(debut));
            ps.setTimestamp(2, Timestamp.valueOf(fin));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getBigDecimal(1);
            }
        }
    }

    @Override
    public int compterSousCommandesATraiter(Connection c, long boutiqueId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM sous_commande WHERE boutique_id = ? AND statut IN ('PAYEE','EN_PREPARATION')";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, boutiqueId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }
}
