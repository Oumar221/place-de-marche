package sn.isep.marche.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import sn.isep.marche.modele.Categorie;

public interface CategorieDao {

    long ajouter(Connection c, Categorie cat) throws SQLException;

    Categorie trouverParId(Connection c, long id) throws SQLException;

    List<Categorie> listerToutes(Connection c) throws SQLException;

    void modifierTaux(Connection c, long id, BigDecimal taux) throws SQLException;
}
