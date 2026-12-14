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
import sn.isep.marche.modele.Paiement;
import sn.isep.marche.modele.StatutPaiement;

public class PaiementDaoJdbc implements PaiementDao {

    @Override
    public long ajouter(Connection c, Paiement p) throws SQLException {
        String sql = "INSERT INTO paiement (commande_id, transaction_id, montant, statut, passerelle, date_paiement) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, p.getCommandeId());
            ps.setString(2, p.getTransactionId());
            ps.setBigDecimal(3, p.getMontant());
            ps.setString(4, p.getStatut().name());
            ps.setString(5, p.getPasserelle());
            ps.setTimestamp(6, Timestamp.valueOf(LocalDateTime.now()));
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                p.setId(rs.getLong(1));
                return p.getId();
            }
        }
    }

    @Override
    public Paiement trouverParTransaction(Connection c, String transactionId, boolean verrouiller) throws SQLException {
        String sql = "SELECT * FROM paiement WHERE transaction_id = ?" + (verrouiller ? " FOR UPDATE" : "");
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, transactionId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? lire(rs) : null;
            }
        }
    }

    @Override
    public List<Paiement> listerParCommande(Connection c, long commandeId) throws SQLException {
        List<Paiement> liste = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement("SELECT * FROM paiement WHERE commande_id = ? ORDER BY id")) {
            ps.setLong(1, commandeId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(lire(rs));
                }
            }
        }
        return liste;
    }

    @Override
    public void changerStatut(Connection c, long id, StatutPaiement statut) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE paiement SET statut = ? WHERE id = ?")) {
            ps.setString(1, statut.name());
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    private Paiement lire(ResultSet rs) throws SQLException {
        Paiement p = new Paiement();
        p.setId(rs.getLong("id"));
        p.setCommandeId(rs.getLong("commande_id"));
        p.setTransactionId(rs.getString("transaction_id"));
        p.setMontant(rs.getBigDecimal("montant"));
        p.setStatut(StatutPaiement.valueOf(rs.getString("statut")));
        p.setPasserelle(rs.getString("passerelle"));
        p.setDate(rs.getTimestamp("date_paiement").toLocalDateTime());
        return p;
    }
}
