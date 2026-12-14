package sn.isep.marche.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import sn.isep.marche.modele.CritereRecherche;
import sn.isep.marche.modele.EtatOffre;
import sn.isep.marche.modele.Facette;
import sn.isep.marche.modele.ResultatRecherche;
import sn.isep.marche.modele.TriRecherche;
import sn.isep.marche.modele.ValeurFacette;

public class RechercheDaoJdbc implements RechercheDao {

    private static final String FROM = " FROM offre o JOIN produit p ON p.id = o.produit_id "
            + "JOIN boutique b ON b.id = o.boutique_id JOIN categorie c ON c.id = p.categorie_id ";
    private static final String FROM_COMPTAGE = " FROM offre o JOIN produit p ON p.id = o.produit_id ";

    private static final String[][] TRANCHES_PRIX = {
            {"0-5000", "Moins de 5 000 FCFA", "o.prix < 5000"},
            {"5000-20000", "5 000 à 20 000 FCFA", "o.prix >= 5000 AND o.prix < 20000"},
            {"20000-50000", "20 000 à 50 000 FCFA", "o.prix >= 20000 AND o.prix < 50000"},
            {"50000-100000", "50 000 à 100 000 FCFA", "o.prix >= 50000 AND o.prix < 100000"},
            {"100000-", "100 000 FCFA et plus", "o.prix >= 100000"}
    };

    private static class Requete {
        private final StringBuilder sql = new StringBuilder(" WHERE o.active = TRUE");
        private final List<Object> parametres = new ArrayList<>();

        void et(String condition, Object... valeurs) {
            sql.append(" AND ").append(condition);
            parametres.addAll(List.of(valeurs));
        }
    }

    @Override
    public List<ResultatRecherche> rechercher(Connection c, CritereRecherche critere, List<Long> categories) throws SQLException {
        Requete r = conditions(critere, categories, null);
        boolean texte = aTexte(critere);
        StringBuilder sql = new StringBuilder("SELECT o.id, o.produit_id, p.nom, p.marque, c.nom AS categorie, b.nom AS boutique, o.etat, o.prix, "
                + "o.stock_physique - o.stock_reserve AS disponible, o.note_moyenne");
        List<Object> parametres = new ArrayList<>();
        if (texte) {
            sql.append(", MATCH(p.nom, p.description) AGAINST (? IN BOOLEAN MODE) AS score");
            parametres.add(texteBooleen(critere.getTexte()));
        }
        sql.append(FROM).append(r.sql);
        parametres.addAll(r.parametres);
        boolean curseur = critere.getTri() == TriRecherche.NOUVEAUTE && critere.getApresId() != null;
        if (curseur) {
            sql.append(" AND o.id < ?");
            parametres.add(critere.getApresId());
        }
        sql.append(switch (critere.getTri()) {
            case PRIX_CROISSANT -> " ORDER BY o.prix, o.id";
            case PRIX_DECROISSANT -> " ORDER BY o.prix DESC, o.id";
            case NOUVEAUTE -> " ORDER BY o.id DESC";
            case PERTINENCE -> texte ? " ORDER BY score DESC, o.id" : " ORDER BY o.note_moyenne DESC, o.id";
        });
        int taille = Math.min(50, Math.max(1, critere.getTaille()));
        sql.append(" LIMIT ?");
        parametres.add(taille);
        if (!curseur) {
            sql.append(" OFFSET ?");
            parametres.add(Math.max(0, critere.getPage()) * taille);
        }
        List<ResultatRecherche> liste = new ArrayList<>();
        try (PreparedStatement ps = preparer(c, sql.toString(), parametres);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                ResultatRecherche res = new ResultatRecherche();
                res.setOffreId(rs.getLong(1));
                res.setProduitId(rs.getLong(2));
                res.setProduitNom(rs.getString(3));
                res.setMarque(rs.getString(4));
                res.setCategorieNom(rs.getString(5));
                res.setBoutiqueNom(rs.getString(6));
                res.setEtat(EtatOffre.valueOf(rs.getString(7)));
                res.setPrix(rs.getBigDecimal(8));
                res.setDisponible(rs.getInt(9));
                res.setNote(rs.getDouble(10));
                liste.add(res);
            }
        }
        return liste;
    }

    @Override
    public int compter(Connection c, CritereRecherche critere, List<Long> categories) throws SQLException {
        Requete r = conditions(critere, categories, null);
        try (PreparedStatement ps = preparer(c, "SELECT COUNT(*)" + FROM_COMPTAGE + r.sql, r.parametres);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    @Override
    public List<Facette> facettes(Connection c, CritereRecherche critere, List<Long> categories) throws SQLException {
        List<Facette> liste = new ArrayList<>();
        liste.add(groupe(c, critere, categories, "categorie", "Catégorie", "c.id", "c.nom", "JOIN categorie c ON c.id = p.categorie_id"));
        liste.add(groupe(c, critere, categories, "boutique", "Vendeur", "b.id", "b.nom", "JOIN boutique b ON b.id = o.boutique_id"));
        liste.add(groupe(c, critere, categories, "marque", "Marque", "p.marque", "p.marque", ""));
        liste.addAll(attributs(c, critere, categories));
        liste.add(tranches(c, critere, categories));
        liste.add(disponibilite(c, critere, categories));
        liste.add(notes(c, critere, categories));
        return liste;
    }

    private Facette groupe(Connection c, CritereRecherche critere, List<Long> categories, String code, String nom,
                           String cle, String libelle, String jointure) throws SQLException {
        Requete r = conditions(critere, categories, code);
        String sql = "SELECT " + cle + ", " + libelle + ", COUNT(*)" + FROM_COMPTAGE + jointure + r.sql + " AND " + cle + " IS NOT NULL"
                + " GROUP BY " + cle + ", " + libelle + " ORDER BY COUNT(*) DESC, " + libelle + " LIMIT 30";
        Facette f = new Facette(code, nom);
        try (PreparedStatement ps = preparer(c, sql, r.parametres);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                f.getValeurs().add(new ValeurFacette(rs.getString(1), rs.getString(2), rs.getInt(3)));
            }
        }
        return f;
    }

    private List<Facette> attributs(Connection c, CritereRecherche critere, List<Long> categories) throws SQLException {
        List<Facette> liste = new ArrayList<>();
        Set<String> choisis = critere.getAttributs().keySet();
        for (String nom : choisis) {
            Requete r = conditions(critere, categories, "attr:" + nom);
            r.et("a.nom = ?", nom);
            liste.addAll(lireAttributs(c, r));
        }
        Requete r = conditions(critere, categories, null);
        for (String nom : choisis) {
            r.et("a.nom <> ?", nom);
        }
        liste.addAll(lireAttributs(c, r));
        liste.sort((a, b) -> a.getNom().compareTo(b.getNom()));
        return liste;
    }

    private List<Facette> lireAttributs(Connection c, Requete r) throws SQLException {
        String sql = "SELECT a.nom, a.valeur, COUNT(*)" + FROM_COMPTAGE + "JOIN attribut_produit a ON a.produit_id = p.id"
                + r.sql + " GROUP BY a.nom, a.valeur ORDER BY a.nom, COUNT(*) DESC";
        List<Facette> liste = new ArrayList<>();
        Facette courante = null;
        try (PreparedStatement ps = preparer(c, sql, r.parametres);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String nom = rs.getString(1);
                if (courante == null || !courante.getCode().equals("attr:" + nom)) {
                    courante = new Facette("attr:" + nom, Character.toUpperCase(nom.charAt(0)) + nom.substring(1));
                    liste.add(courante);
                }
                if (courante.getValeurs().size() < 30) {
                    courante.getValeurs().add(new ValeurFacette(rs.getString(2), rs.getString(2), rs.getInt(3)));
                }
            }
        }
        return liste;
    }

    private Facette tranches(Connection c, CritereRecherche critere, List<Long> categories) throws SQLException {
        Requete r = conditions(critere, categories, "prix");
        StringBuilder sql = new StringBuilder("SELECT ");
        for (int i = 0; i < TRANCHES_PRIX.length; i++) {
            sql.append(i == 0 ? "" : ", ").append("COALESCE(SUM(CASE WHEN ").append(TRANCHES_PRIX[i][2]).append(" THEN 1 ELSE 0 END), 0)");
        }
        sql.append(FROM_COMPTAGE).append(r.sql);
        Facette f = new Facette("prix", "Prix");
        try (PreparedStatement ps = preparer(c, sql.toString(), r.parametres);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            for (int i = 0; i < TRANCHES_PRIX.length; i++) {
                f.getValeurs().add(new ValeurFacette(TRANCHES_PRIX[i][0], TRANCHES_PRIX[i][1], rs.getInt(i + 1)));
            }
        }
        return f;
    }

    private Facette disponibilite(Connection c, CritereRecherche critere, List<Long> categories) throws SQLException {
        Requete r = conditions(critere, categories, "disponible");
        String sql = "SELECT COALESCE(SUM(CASE WHEN o.stock_physique - o.stock_reserve > 0 THEN 1 ELSE 0 END), 0)" + FROM_COMPTAGE + r.sql;
        Facette f = new Facette("disponible", "Disponibilité");
        try (PreparedStatement ps = preparer(c, sql, r.parametres);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            f.getValeurs().add(new ValeurFacette("oui", "En stock", rs.getInt(1)));
        }
        return f;
    }

    private Facette notes(Connection c, CritereRecherche critere, List<Long> categories) throws SQLException {
        Requete r = conditions(critere, categories, "note");
        StringBuilder sql = new StringBuilder("SELECT ");
        for (int n = 4; n >= 1; n--) {
            sql.append(n == 4 ? "" : ", ").append("COALESCE(SUM(CASE WHEN o.note_moyenne >= ").append(n).append(" THEN 1 ELSE 0 END), 0)");
        }
        sql.append(FROM_COMPTAGE).append(r.sql);
        Facette f = new Facette("note", "Note moyenne");
        try (PreparedStatement ps = preparer(c, sql.toString(), r.parametres);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            for (int n = 4; n >= 1; n--) {
                f.getValeurs().add(new ValeurFacette(String.valueOf(n), n + " étoile(s) et plus", rs.getInt(5 - n)));
            }
        }
        return f;
    }

    private Requete conditions(CritereRecherche critere, List<Long> categories, String exclure) {
        Requete r = new Requete();
        if (aTexte(critere)) {
            r.et("MATCH(p.nom, p.description) AGAINST (? IN BOOLEAN MODE)", texteBooleen(critere.getTexte()));
        }
        if (categories != null && !categories.isEmpty() && !"categorie".equals(exclure)) {
            r.et("p.categorie_id IN (" + jokers(categories.size()) + ")", categories.toArray());
        }
        if (!"prix".equals(exclure)) {
            if (critere.getPrixMin() != null) {
                r.et("o.prix >= ?", critere.getPrixMin());
            }
            if (critere.getPrixMax() != null) {
                r.et("o.prix <= ?", critere.getPrixMax());
            }
        }
        if (!critere.getBoutiques().isEmpty() && !"boutique".equals(exclure)) {
            r.et("o.boutique_id IN (" + jokers(critere.getBoutiques().size()) + ")", critere.getBoutiques().toArray());
        }
        if (!critere.getMarques().isEmpty() && !"marque".equals(exclure)) {
            r.et("p.marque IN (" + jokers(critere.getMarques().size()) + ")", critere.getMarques().toArray());
        }
        for (Map.Entry<String, Set<String>> e : critere.getAttributs().entrySet()) {
            if (e.getValue().isEmpty() || ("attr:" + e.getKey()).equals(exclure)) {
                continue;
            }
            List<Object> valeurs = new ArrayList<>();
            valeurs.add(e.getKey());
            valeurs.addAll(e.getValue());
            r.et("EXISTS (SELECT 1 FROM attribut_produit ap WHERE ap.produit_id = p.id AND ap.nom = ? AND ap.valeur IN ("
                    + jokers(e.getValue().size()) + "))", valeurs.toArray());
        }
        if (critere.isDisponibleSeulement() && !"disponible".equals(exclure)) {
            r.et("o.stock_physique - o.stock_reserve > 0");
        }
        if (critere.getNoteMin() != null && !"note".equals(exclure)) {
            r.et("o.note_moyenne >= ?", critere.getNoteMin());
        }
        return r;
    }

    private boolean aTexte(CritereRecherche critere) {
        return critere.getTexte() != null && !texteBooleen(critere.getTexte()).isEmpty();
    }

    static String texteBooleen(String texte) {
        StringBuilder sb = new StringBuilder();
        for (String mot : texte.trim().toLowerCase().split("[^\\p{L}\\p{N}]+")) {
            if (mot.length() >= 2) {
                sb.append(sb.length() == 0 ? "" : " ").append('+').append(mot).append('*');
            }
        }
        return sb.toString();
    }

    private String jokers(int n) {
        return String.join(", ", java.util.Collections.nCopies(n, "?"));
    }

    private PreparedStatement preparer(Connection c, String sql, List<Object> parametres) throws SQLException {
        PreparedStatement ps = c.prepareStatement(sql);
        for (int i = 0; i < parametres.size(); i++) {
            Object v = parametres.get(i);
            if (v instanceof BigDecimal bd) {
                ps.setBigDecimal(i + 1, bd);
            } else if (v instanceof Long l) {
                ps.setLong(i + 1, l);
            } else if (v instanceof Integer n) {
                ps.setInt(i + 1, n);
            } else {
                ps.setString(i + 1, String.valueOf(v));
            }
        }
        return ps;
    }
}
