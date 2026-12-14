package sn.isep.marche.service;

import java.math.BigDecimal;
import sn.isep.marche.modele.StatutPaiement;

public interface PasserellePaiement {

    String nom();

    String payer(long commandeId, BigDecimal montant);

    StatutPaiement verifierStatut(String transactionId);

    boolean rembourser(String transactionId, BigDecimal montant);
}
