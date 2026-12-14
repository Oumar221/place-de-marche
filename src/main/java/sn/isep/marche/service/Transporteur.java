package sn.isep.marche.service;

import sn.isep.marche.modele.EvenementSuivi;
import sn.isep.marche.modele.StatutSuivi;

public interface Transporteur {

    String nom();

    String creerNumeroSuivi(long sousCommandeId);

    EvenementSuivi evenementSuivant(String numeroSuivi, StatutSuivi actuel);
}
