package sn.isep.marche.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import sn.isep.marche.modele.Boutique;
import sn.isep.marche.modele.StatutBoutique;

public interface BoutiqueDao {

    long ajouter(Connection c, Boutique b) throws SQLException;

    Boutique trouverParId(Connection c, long id) throws SQLException;

    Boutique trouverParVendeur(Connection c, long vendeurId) throws SQLException;

    List<Boutique> lister(Connection c, StatutBoutique statut) throws SQLException;

    void changerStatut(Connection c, long id, StatutBoutique statut) throws SQLException;

    void modifierTaux(Connection c, long id, BigDecimal taux) throws SQLException;
}
