package sn.isep.marche.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import sn.isep.marche.modele.LigneReleve;

public interface ReleveDao {

    List<LigneReleve> lignesVendues(Connection c, long boutiqueId, LocalDateTime debut, LocalDateTime fin) throws SQLException;

    BigDecimal chiffreAffaires(Connection c, long boutiqueId, LocalDateTime debut, LocalDateTime fin) throws SQLException;

    BigDecimal commissionsPercues(Connection c, LocalDateTime debut, LocalDateTime fin) throws SQLException;

    int compterSousCommandesATraiter(Connection c, long boutiqueId) throws SQLException;
}
