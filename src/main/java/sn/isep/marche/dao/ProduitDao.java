package sn.isep.marche.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import sn.isep.marche.modele.Produit;

public interface ProduitDao {

    long ajouter(Connection c, Produit p) throws SQLException;

    Produit trouverParId(Connection c, long id) throws SQLException;

    List<Produit> lister(Connection c, String texte, int page, int taille) throws SQLException;

    int compter(Connection c, String texte) throws SQLException;
}
