package sn.isep.marche.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import sn.isep.marche.modele.Paiement;
import sn.isep.marche.modele.StatutPaiement;

public interface PaiementDao {

    long ajouter(Connection c, Paiement p) throws SQLException;

    Paiement trouverParTransaction(Connection c, String transactionId, boolean verrouiller) throws SQLException;

    List<Paiement> listerParCommande(Connection c, long commandeId) throws SQLException;

    void changerStatut(Connection c, long id, StatutPaiement statut) throws SQLException;
}
