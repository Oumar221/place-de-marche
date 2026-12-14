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
import sn.isep.marche.modele.Avis;

public class AvisDaoJdbc implements AvisDao {

    @Override
    public long ajouter(Connection c, Avis a) throws SQLException {
        String sql = "INSERT INTO avis (ligne_commande_id, client_id, offre_id, note, commentaire, date_avis) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, a.getLigneCommandeId());
            ps.setLong(2, a.getClientId());
            ps.setLong(3, a.getOffreId());
            ps.setInt(4, a.getNote());
            ps.setString(5, a.getCommentaire());
            ps.setTimestamp(6, Timestamp.valueOf(LocalDateTime.now()));
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                a.setId(rs.getLong(1));
                return a.getId();
            }
        }
    }

    @Override
    public boolean existePourLigne(Connection c, long ligneCommandeId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT 1 FROM avis WHERE ligne_commande_id = ?")) {
            ps.setLong(1, ligneCommandeId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    @Override
    public List<Avis> listerParOffre(Connection c, long offreId) throws SQLException {
        List<Avis> liste = new ArrayList<>();
        String sql = "SELECT a.*, u.nom AS client_nom FROM avis a JOIN utilisateur u ON u.id = a.client_id WHERE a.offre_id = ? ORDER BY a.date_avis DESC LIMIT 50";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, offreId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Avis a = new Avis();
                    a.setId(rs.getLong("id"));
                    a.setLigneCommandeId(rs.getLong("ligne_commande_id"));
                    a.setClientId(rs.getLong("client_id"));
                    a.setClientNom(rs.getString("client_nom"));
                    a.setOffreId(offreId);
                    a.setNote(rs.getInt("note"));
                    a.setCommentaire(rs.getString("commentaire"));
                    a.setDate(rs.getTimestamp("date_avis").toLocalDateTime());
                    liste.add(a);
                }
            }
        }
        return liste;
    }

    @Override
    public void recalculerNote(Connection c, long offreId) throws SQLException {
        String sql = "UPDATE offre o SET o.note_moyenne = (SELECT COALESCE(AVG(a.note), 0) FROM avis a WHERE a.offre_id = o.id), "
                + "o.nb_avis = (SELECT COUNT(*) FROM avis a WHERE a.offre_id = o.id) WHERE o.id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, offreId);
            ps.executeUpdate();
        }
    }
}
