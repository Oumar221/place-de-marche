package sn.isep.marche.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import sn.isep.marche.modele.MouvementStock;

public interface MouvementStockDao {

    void ajouter(Connection c, MouvementStock m) throws SQLException;

    List<MouvementStock> listerParOffre(Connection c, long offreId) throws SQLException;
}
