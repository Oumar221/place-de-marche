package sn.isep.marche.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import sn.isep.marche.modele.EtatOffre;
import sn.isep.marche.modele.LignePanier;
import sn.isep.marche.modele.Offre;

public class PanierDaoJdbc implements PanierDao {

    private static final String SELECT = "SELECT pl.id AS ligne_id, pl.client_id, pl.quantite, o.*, p.nom AS produit_nom, b.nom AS boutique_nom "
            + "FROM panier_ligne pl JOIN offre o ON o.id = pl.offre_id "
            + "JOIN produit p ON p.id = o.produit_id JOIN boutique b ON b.id = o.boutique_id ";

    @Override
    public List<LignePanier> lister(Connection c, long clientId) throws SQLException {
        List<LignePanier> liste = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(SELECT + "WHERE pl.client_id = ? ORDER BY o.id")) {
            ps.setLong(1, clientId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(lire(rs));
                }
            }
        }
        return liste;
    }

    @Override
    public LignePanier trouver(Connection c, long clientId, long offreId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SELECT + "WHERE pl.client_id = ? AND pl.offre_id = ?")) {
            ps.setLong(1, clientId);
            ps.setLong(2, offreId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? lire(rs) : null;
            }
        }
    }

    @Override
    public void ajouter(Connection c, long clientId, long offreId, int quantite) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO panier_ligne (client_id, offre_id, quantite) VALUES (?, ?, ?)")) {
            ps.setLong(1, clientId);
            ps.setLong(2, offreId);
            ps.setInt(3, quantite);
            ps.executeUpdate();
        }
    }

    @Override
    public void modifierQuantite(Connection c, long clientId, long offreId, int quantite) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE panier_ligne SET quantite = ? WHERE client_id = ? AND offre_id = ?")) {
            ps.setInt(1, quantite);
            ps.setLong(2, clientId);
            ps.setLong(3, offreId);
            ps.executeUpdate();
        }
    }

    @Override
    public void supprimer(Connection c, long clientId, long offreId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM panier_ligne WHERE client_id = ? AND offre_id = ?")) {
            ps.setLong(1, clientId);
            ps.setLong(2, offreId);
            ps.executeUpdate();
        }
    }

    @Override
    public void vider(Connection c, long clientId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM panier_ligne WHERE client_id = ?")) {
            ps.setLong(1, clientId);
            ps.executeUpdate();
        }
    }

    private LignePanier lire(ResultSet rs) throws SQLException {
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
        LignePanier l = new LignePanier();
        l.setId(rs.getLong("ligne_id"));
        l.setClientId(rs.getLong("client_id"));
        l.setQuantite(rs.getInt("quantite"));
        l.setOffre(o);
        return l;
    }
}
