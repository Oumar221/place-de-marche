package sn.isep.marche.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import sn.isep.marche.modele.LigneCommande;

public class LigneCommandeDaoJdbc implements LigneCommandeDao {

    private static final String SELECT = "SELECT lc.*, p.nom AS produit_nom FROM ligne_commande lc "
            + "JOIN offre o ON o.id = lc.offre_id JOIN produit p ON p.id = o.produit_id ";

    @Override
    public long ajouter(Connection c, LigneCommande l) throws SQLException {
        String sql = "INSERT INTO ligne_commande (sous_commande_id, offre_id, quantite, prix_unitaire, taux_commission, commission, montant_net) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, l.getSousCommandeId());
            ps.setLong(2, l.getOffreId());
            ps.setInt(3, l.getQuantite());
            ps.setBigDecimal(4, l.getPrixUnitaire());
            ps.setBigDecimal(5, l.getTauxCommission());
            ps.setBigDecimal(6, l.getCommission());
            ps.setBigDecimal(7, l.getMontantNet());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                l.setId(rs.getLong(1));
                return l.getId();
            }
        }
    }

    @Override
    public LigneCommande trouverParId(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SELECT + "WHERE lc.id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? lire(rs) : null;
            }
        }
    }

    @Override
    public List<LigneCommande> listerParSousCommande(Connection c, long sousCommandeId) throws SQLException {
        List<LigneCommande> liste = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(SELECT + "WHERE lc.sous_commande_id = ? ORDER BY lc.id")) {
            ps.setLong(1, sousCommandeId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(lire(rs));
                }
            }
        }
        return liste;
    }

    @Override
    public List<LigneCommande> listerParSousCommandes(Connection c, List<Long> sousCommandeIds) throws SQLException {
        List<LigneCommande> liste = new ArrayList<>();
        if (sousCommandeIds.isEmpty()) {
            return liste;
        }
        String jokers = String.join(", ", java.util.Collections.nCopies(sousCommandeIds.size(), "?"));
        try (PreparedStatement ps = c.prepareStatement(SELECT + "WHERE lc.sous_commande_id IN (" + jokers + ") ORDER BY lc.sous_commande_id, lc.id")) {
            for (int i = 0; i < sousCommandeIds.size(); i++) {
                ps.setLong(i + 1, sousCommandeIds.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(lire(rs));
                }
            }
        }
        return liste;
    }

    private LigneCommande lire(ResultSet rs) throws SQLException {
        LigneCommande l = new LigneCommande();
        l.setId(rs.getLong("id"));
        l.setSousCommandeId(rs.getLong("sous_commande_id"));
        l.setOffreId(rs.getLong("offre_id"));
        l.setProduitNom(rs.getString("produit_nom"));
        l.setQuantite(rs.getInt("quantite"));
        l.setPrixUnitaire(rs.getBigDecimal("prix_unitaire"));
        l.setTauxCommission(rs.getBigDecimal("taux_commission"));
        l.setCommission(rs.getBigDecimal("commission"));
        l.setMontantNet(rs.getBigDecimal("montant_net"));
        return l;
    }
}
