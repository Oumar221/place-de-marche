package sn.isep.marche.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import sn.isep.marche.modele.MouvementStock;
import sn.isep.marche.modele.TypeMouvement;

public class MouvementStockDaoJdbc implements MouvementStockDao {

    @Override
    public void ajouter(Connection c, MouvementStock m) throws SQLException {
        String sql = "INSERT INTO mouvement_stock (offre_id, type, quantite, commentaire, date_mouvement) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, m.getOffreId());
            ps.setString(2, m.getType().name());
            ps.setInt(3, m.getQuantite());
            ps.setString(4, m.getCommentaire());
            ps.setTimestamp(5, Timestamp.valueOf(m.getDate()));
            ps.executeUpdate();
        }
    }

    @Override
    public List<MouvementStock> listerParOffre(Connection c, long offreId) throws SQLException {
        List<MouvementStock> liste = new ArrayList<>();
        String sql = "SELECT * FROM mouvement_stock WHERE offre_id = ? ORDER BY date_mouvement DESC, id DESC LIMIT 50";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, offreId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    MouvementStock m = new MouvementStock();
                    m.setId(rs.getLong("id"));
                    m.setOffreId(offreId);
                    m.setType(TypeMouvement.valueOf(rs.getString("type")));
                    m.setQuantite(rs.getInt("quantite"));
                    m.setCommentaire(rs.getString("commentaire"));
                    m.setDate(rs.getTimestamp("date_mouvement").toLocalDateTime());
                    liste.add(m);
                }
            }
        }
        return liste;
    }
}
