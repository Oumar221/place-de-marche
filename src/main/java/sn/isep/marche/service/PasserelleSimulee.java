package sn.isep.marche.service;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import sn.isep.marche.modele.StatutPaiement;
import sn.isep.marche.util.Journal;

public class PasserelleSimulee implements PasserellePaiement {

    private final Map<String, StatutPaiement> transactions = new ConcurrentHashMap<>();
    private volatile boolean refuserProchainPaiement;

    @Override
    public String nom() {
        return "SIMULEE";
    }

    @Override
    public String payer(long commandeId, BigDecimal montant) {
        String id = "SIM-" + UUID.randomUUID().toString().substring(0, 13).toUpperCase();
        StatutPaiement statut = refuserProchainPaiement ? StatutPaiement.ECHOUE : StatutPaiement.REUSSI;
        refuserProchainPaiement = false;
        transactions.put(id, statut);
        Journal.ecrire("PAIEMENT", "Simulateur : transaction " + id + " commande " + commandeId + " montant " + montant + " -> " + statut);
        return id;
    }

    @Override
    public StatutPaiement verifierStatut(String transactionId) {
        return transactions.getOrDefault(transactionId, StatutPaiement.ECHOUE);
    }

    @Override
    public boolean rembourser(String transactionId, BigDecimal montant) {
        if (transactions.get(transactionId) != StatutPaiement.REUSSI) {
            return false;
        }
        transactions.put(transactionId, StatutPaiement.REMBOURSE);
        Journal.ecrire("PAIEMENT", "Simulateur : remboursement " + transactionId + " montant " + montant);
        return true;
    }

    public void refuserProchainPaiement() {
        refuserProchainPaiement = true;
    }
}
