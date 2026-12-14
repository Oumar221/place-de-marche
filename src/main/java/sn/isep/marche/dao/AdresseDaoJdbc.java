package sn.isep.marche.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import sn.isep.marche.modele.Adresse;

public class AdresseDaoJdbc implements AdresseDao {

    @Override
    public long ajouter(Connection c, Adresse a) throws SQLException {
        String sql = "INSERT INTO adresse (utilisateur_id, libelle, rue, ville, pays, telephone, par_defaut) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, a.getUtilisateurId());
            ps.setString(2, a.getLibelle());
            ps.setString(3, a.getRue());
            ps.setString(4, a.getVille());
            ps.setString(5, a.getPays());
            ps.setString(6, a.getTelephone());
            ps.setBoolean(7, a.isParDefaut());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                a.setId(rs.getLong(1));
                return a.getId();
            }
        }
    }

    @Override
    public Adresse trouverParId(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT * FROM adresse WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? lire(rs) : null;
            }
        }
    }

    @Override
    public List<Adresse> listerParUtilisateur(Connection c, long utilisateurId) throws SQLException {
        List<Adresse> liste = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement("SELECT * FROM adresse WHERE utilisateur_id = ? ORDER BY par_defaut DESC, id")) {
            ps.setLong(1, utilisateurId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(lire(rs));
                }
            }
        }
        return liste;
    }

    @Override
    public void retirerDefaut(Connection c, long utilisateurId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE adresse SET par_defaut = FALSE WHERE utilisateur_id = ?")) {
            ps.setLong(1, utilisateurId);
            ps.executeUpdate();
        }
    }

    @Override
    public void definirDefaut(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE adresse SET par_defaut = TRUE WHERE id = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        }
    }

    private Adresse lire(ResultSet rs) throws SQLException {
        Adresse a = new Adresse();
        a.setId(rs.getLong("id"));
        a.setUtilisateurId(rs.getLong("utilisateur_id"));
        a.setLibelle(rs.getString("libelle"));
        a.setRue(rs.getString("rue"));
        a.setVille(rs.getString("ville"));
        a.setPays(rs.getString("pays"));
        a.setTelephone(rs.getString("telephone"));
        a.setParDefaut(rs.getBoolean("par_defaut"));
        return a;
    }
}
