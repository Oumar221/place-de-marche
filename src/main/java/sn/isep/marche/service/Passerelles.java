package sn.isep.marche.service;

import sn.isep.marche.util.Config;

public class Passerelles {

    private static PasserellePaiement paiement;
    private static Transporteur transporteur;

    private Passerelles() {
    }

    public static synchronized PasserellePaiement paiement() {
        if (paiement == null) {
            String choix = Config.get("paiement.passerelle");
            paiement = "stripe".equalsIgnoreCase(choix) ? new PasserelleStripe(Config.get("stripe.cle")) : new PasserelleSimulee();
        }
        return paiement;
    }

    public static synchronized Transporteur transporteur() {
        if (transporteur == null) {
            transporteur = new TransporteurSimule("Dakar Express");
        }
        return transporteur;
    }

    public static synchronized void utiliser(PasserellePaiement p, Transporteur t) {
        paiement = p;
        transporteur = t;
    }
}
