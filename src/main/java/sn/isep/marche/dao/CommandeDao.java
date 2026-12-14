package sn.isep.marche.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import sn.isep.marche.modele.Commande;
import sn.isep.marche.modele.StatutCommande;

public interface CommandeDao {

    long ajouter(Connection c, Commande cmd) throws SQLException;

    Commande trouverParId(Connection c, long id) throws SQLException;

    Commande verrouiller(Connection c, long id) throws SQLException;

    List<Commande> listerParClient(Connection c, long clientId) throws SQLException;

    List<Long> listerEnAttenteAvant(Connection c, LocalDateTime limite) throws SQLException;

    void changerStatut(Connection c, long id, StatutCommande statut) throws SQLException;
}
