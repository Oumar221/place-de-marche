package sn.isep.marche.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import sn.isep.marche.modele.CritereRecherche;
import sn.isep.marche.modele.Facette;
import sn.isep.marche.modele.ResultatRecherche;

public interface RechercheDao {

    List<ResultatRecherche> rechercher(Connection c, CritereRecherche critere, List<Long> categories) throws SQLException;

    int compter(Connection c, CritereRecherche critere, List<Long> categories) throws SQLException;

    List<Facette> facettes(Connection c, CritereRecherche critere, List<Long> categories) throws SQLException;
}
