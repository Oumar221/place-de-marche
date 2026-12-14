package sn.isep.marche.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import sn.isep.marche.modele.SousCommande;
import sn.isep.marche.modele.StatutSousCommande;

public class SousCommandeDaoJdbc implements SousCommandeDao {

    private static final String SELECT = "SELECT sc.*, b.nom AS boutique_nom FROM sous_commande sc JOIN boutique b ON b.id = sc.boutique_id ";

    @Override
    public long ajouter(Connection c, SousCommande sc) throws SQLException {
        String sql = "INSERT INTO sous_commande (commande_id, boutique_id, statut, montant) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, sc.getCommandeId());
            ps.setLong(2, sc.getBoutiqueId());
            ps.setString(3, sc.getStatut().name());
            ps.setBigDecimal(4, sc.getMontant());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                sc.setId(rs.getLong(1));
                return sc.getId();
            }
        }
    }

    @Override
    public SousCommande trouverParId(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SELECT + "WHERE sc.id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? lire(rs) : null;
            }
        }
    }

    @Override
    public List<SousCommande> listerParCommande(Connection c, long commandeId) throws SQLException {
        return lister(c, SELECT + "WHERE sc.commande_id = ? ORDER BY sc.id", commandeId);
    }

    @Override
    public List<SousCommande> listerParBoutique(Connection c, long boutiqueId) throws SQLException {
        return lister(c, SELECT + "WHERE sc.boutique_id = ? ORDER BY sc.id DESC LIMIT 50", boutiqueId);
    }

    @Override
    public void changerStatut(Connection c, long id, StatutSousCommande statut) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE sous_commande SET statut = ? WHERE id = ?")) {
            ps.setString(1, statut.name());
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    private List<SousCommande> lister(Connection c, String sql, long parametre) throws SQLException {
        List<SousCommande> liste = new ArrayList<>();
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

    private SousCommande lire(ResultSet rs) throws SQLException {
        SousCommande sc = new SousCommande();
        sc.setId(rs.getLong("id"));
        sc.setCommandeId(rs.getLong("commande_id"));
        sc.setBoutiqueId(rs.getLong("boutique_id"));
        sc.setBoutiqueNom(rs.getString("boutique_nom"));
        sc.setStatut(StatutSousCommande.valueOf(rs.getString("statut")));
        sc.setMontant(rs.getBigDecimal("montant"));
        return sc;
    }
}
