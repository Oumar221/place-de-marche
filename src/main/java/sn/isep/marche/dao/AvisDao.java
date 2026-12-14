package sn.isep.marche.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import sn.isep.marche.modele.Avis;

public interface AvisDao {

    long ajouter(Connection c, Avis a) throws SQLException;

    boolean existePourLigne(Connection c, long ligneCommandeId) throws SQLException;

    List<Avis> listerParOffre(Connection c, long offreId) throws SQLException;

    void recalculerNote(Connection c, long offreId) throws SQLException;
}
