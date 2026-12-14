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
import sn.isep.marche.modele.EvenementSuivi;
import sn.isep.marche.modele.Expedition;
import sn.isep.marche.modele.StatutSuivi;

public class ExpeditionDaoJdbc implements ExpeditionDao {

    private static final String SELECT = "SELECT e.*, b.nom AS boutique_nom FROM expedition e "
            + "JOIN sous_commande sc ON sc.id = e.sous_commande_id JOIN boutique b ON b.id = sc.boutique_id ";

    @Override
    public long ajouter(Connection c, Expedition e) throws SQLException {
        String sql = "INSERT INTO expedition (sous_commande_id, transporteur, numero_suivi, date_creation) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, e.getSousCommandeId());
            ps.setString(2, e.getTransporteur());
            ps.setString(3, e.getNumeroSuivi());
            ps.setTimestamp(4, Timestamp.valueOf(LocalDateTime.now()));
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                e.setId(rs.getLong(1));
                return e.getId();
            }
        }
    }

    @Override
    public Expedition trouverParId(Connection c, long id) throws SQLException {
        return une(c, SELECT + "WHERE e.id = ?", id);
    }

    @Override
    public Expedition trouverParSousCommande(Connection c, long sousCommandeId) throws SQLException {
        return une(c, SELECT + "WHERE e.sous_commande_id = ?", sousCommandeId);
    }

    @Override
    public List<Expedition> listerParCommande(Connection c, long commandeId) throws SQLException {
        List<Expedition> liste = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(SELECT + "WHERE sc.commande_id = ? ORDER BY e.id")) {
            ps.setLong(1, commandeId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(lire(rs));
                }
            }
        }
        for (Expedition e : liste) {
            chargerEvenements(c, e);
        }
        return liste;
    }

    @Override
    public void ajouterEvenement(Connection c, EvenementSuivi ev) throws SQLException {
        String sql = "INSERT INTO evenement_suivi (expedition_id, statut, commentaire, date_evenement) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, ev.getExpeditionId());
            ps.setString(2, ev.getStatut().name());
            ps.setString(3, ev.getCommentaire());
            ps.setTimestamp(4, Timestamp.valueOf(ev.getDate()));
            ps.executeUpdate();
        }
    }

    private Expedition une(Connection c, String sql, long parametre) throws SQLException {
        Expedition e = null;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, parametre);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    e = lire(rs);
                }
            }
        }
        if (e != null) {
            chargerEvenements(c, e);
        }
        return e;
    }

    private void chargerEvenements(Connection c, Expedition e) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT * FROM evenement_suivi WHERE expedition_id = ? ORDER BY date_evenement, id")) {
            ps.setLong(1, e.getId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    EvenementSuivi ev = new EvenementSuivi();
                    ev.setId(rs.getLong("id"));
                    ev.setExpeditionId(e.getId());
                    ev.setStatut(StatutSuivi.valueOf(rs.getString("statut")));
                    ev.setCommentaire(rs.getString("commentaire"));
                    ev.setDate(rs.getTimestamp("date_evenement").toLocalDateTime());
                    e.getEvenements().add(ev);
                }
            }
        }
    }

    private Expedition lire(ResultSet rs) throws SQLException {
        Expedition e = new Expedition();
        e.setId(rs.getLong("id"));
        e.setSousCommandeId(rs.getLong("sous_commande_id"));
        e.setTransporteur(rs.getString("transporteur"));
        e.setNumeroSuivi(rs.getString("numero_suivi"));
        e.setDateCreation(rs.getTimestamp("date_creation").toLocalDateTime());
        e.setBoutiqueNom(rs.getString("boutique_nom"));
        return e;
    }
}
