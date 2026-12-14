package sn.isep.marche.service;

import java.util.concurrent.ThreadLocalRandom;
import sn.isep.marche.modele.EvenementSuivi;
import sn.isep.marche.modele.StatutSuivi;

public class TransporteurSimule implements Transporteur {

    private final String nom;
    private volatile boolean echecProchainEnvoi;

    public TransporteurSimule(String nom) {
        this.nom = nom;
    }

    @Override
    public String nom() {
        return nom;
    }

    @Override
    public String creerNumeroSuivi(long sousCommandeId) {
        return "SN" + sousCommandeId + "-" + (100000 + ThreadLocalRandom.current().nextInt(900000));
    }

    @Override
    public EvenementSuivi evenementSuivant(String numeroSuivi, StatutSuivi actuel) {
        if (actuel == null) {
            return new EvenementSuivi(StatutSuivi.PREPAREE, "Colis préparé par le vendeur");
        }
        return switch (actuel) {
            case PREPAREE -> new EvenementSuivi(StatutSuivi.EXPEDIEE, "Colis remis à " + nom);
            case EXPEDIEE -> new EvenementSuivi(StatutSuivi.EN_TRANSIT, "Colis en transit vers le centre de tri");
            case EN_TRANSIT -> {
                if (echecProchainEnvoi) {
                    echecProchainEnvoi = false;
                    yield new EvenementSuivi(StatutSuivi.ECHEC, "Destinataire absent, nouvelle tentative prévue");
                }
                yield new EvenementSuivi(StatutSuivi.LIVREE, "Colis remis au destinataire");
            }
            case ECHEC -> new EvenementSuivi(StatutSuivi.EN_TRANSIT, "Nouvelle tentative de livraison");
            case LIVREE -> null;
        };
    }

    public void echouerProchaineLivraison() {
        echecProchainEnvoi = true;
    }
}
