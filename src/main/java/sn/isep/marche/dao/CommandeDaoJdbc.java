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
import sn.isep.marche.modele.Commande;
import sn.isep.marche.modele.StatutCommande;

public class CommandeDaoJdbc implements CommandeDao {

    private static final String SELECT = "SELECT c.*, u.nom AS client_nom FROM commande c JOIN utilisateur u ON u.id = c.client_id ";

    @Override
    public long ajouter(Connection c, Commande cmd) throws SQLException {
        String sql = "INSERT INTO commande (client_id, adresse_id, statut, montant_total, date_creation) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, cmd.getClientId());
            ps.setLong(2, cmd.getAdresseId());
            ps.setString(3, cmd.getStatut().name());
            ps.setBigDecimal(4, cmd.getMontantTotal());
            ps.setTimestamp(5, Timestamp.valueOf(cmd.getDateCreation()));
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                cmd.setId(rs.getLong(1));
                return cmd.getId();
            }
        }
    }

    @Override
    public Commande trouverParId(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SELECT + "WHERE c.id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? lire(rs) : null;
            }
        }
    }

    @Override
    public Commande verrouiller(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SELECT + "WHERE c.id = ? FOR UPDATE")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? lire(rs) : null;
            }
        }
    }

    @Override
    public List<Commande> listerParClient(Connection c, long clientId) throws SQLException {
        List<Commande> liste = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(SELECT + "WHERE c.client_id = ? ORDER BY c.date_creation DESC LIMIT 50")) {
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
    public List<Long> listerEnAttenteAvant(Connection c, LocalDateTime limite) throws SQLException {
        List<Long> ids = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement("SELECT id FROM commande WHERE statut = 'EN_ATTENTE' AND date_creation < ?")) {
            ps.setTimestamp(1, Timestamp.valueOf(limite));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getLong(1));
                }
            }
        }
        return ids;
    }

    @Override
    public void changerStatut(Connection c, long id, StatutCommande statut) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE commande SET statut = ? WHERE id = ?")) {
            ps.setString(1, statut.name());
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    private Commande lire(ResultSet rs) throws SQLException {
        Commande cmd = new Commande();
        cmd.setId(rs.getLong("id"));
        cmd.setClientId(rs.getLong("client_id"));
        cmd.setClientNom(rs.getString("client_nom"));
        cmd.setAdresseId(rs.getLong("adresse_id"));
        cmd.setStatut(StatutCommande.valueOf(rs.getString("statut")));
        cmd.setMontantTotal(rs.getBigDecimal("montant_total"));
        cmd.setDateCreation(rs.getTimestamp("date_creation").toLocalDateTime());
        return cmd;
    }
}
