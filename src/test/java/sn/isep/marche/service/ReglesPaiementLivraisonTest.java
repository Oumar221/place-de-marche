package sn.isep.marche.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import sn.isep.marche.modele.Commande;
import sn.isep.marche.modele.CritereRecherche;
import sn.isep.marche.modele.DonneeInvalideException;
import sn.isep.marche.modele.EtatOffre;
import sn.isep.marche.modele.Expedition;
import sn.isep.marche.modele.Facette;
import sn.isep.marche.modele.LigneCommande;
import sn.isep.marche.modele.Offre;
import sn.isep.marche.modele.PageRecherche;
import sn.isep.marche.modele.Paiement;
import sn.isep.marche.modele.PaiementRefuseException;
import sn.isep.marche.modele.Produit;
import sn.isep.marche.modele.Releve;
import sn.isep.marche.modele.SousCommande;
import sn.isep.marche.modele.StatutCommande;
import sn.isep.marche.modele.StatutPaiement;
import sn.isep.marche.modele.StatutSousCommande;
import sn.isep.marche.modele.StatutSuivi;
import sn.isep.marche.modele.TransitionInvalideException;
import sn.isep.marche.modele.ValeurFacette;

class ReglesPaiementLivraisonTest extends TestBase {

    @Test
    void ef14_paiementDecrementeLeStock() {
        Offre o = publier(new BigDecimal("5000"), 10);
        Commande cmd = commanderEtPayer(o, 3);
        assertEquals(StatutCommande.PAYEE, cmd.getStatut());
        Offre apres = offre(o.getId());
        assertEquals(7, apres.getStockPhysique());
        assertEquals(0, apres.getStockReserve());
        assertEquals(StatutSousCommande.PAYEE, cmd.getSousCommandes().get(0).getStatut());
    }

    @Test
    void ef20_paiementRefuseLaisseLaCommandeEnAttente() {
        Offre o = publier(new BigDecimal("5000"), 10);
        panierService.ajouter(o.getId(), 1);
        Commande cmd = commandeService.validerPanier(adresse.getId());
        passerelle.refuserProchainPaiement();
        assertThrows(PaiementRefuseException.class, () -> paiementService.payer(cmd.getId()));
        assertEquals(StatutCommande.EN_ATTENTE, commandeService.detail(cmd.getId()).getStatut());
        assertEquals(StatutCommande.PAYEE, paiementService.payer(cmd.getId()).getStatut());
    }

    @Test
    void rg08_tauxVendeurPuisCategoriePuisDefaut() {
        Offre o = publier(new BigDecimal("10000"), 10);
        Commande c1 = commanderEtPayer(o, 1);
        assertEquals(0, new BigDecimal("0.10").compareTo(ligne(c1).getTauxCommission()));

        connecter(admin);
        catalogueService.modifierTauxCategorie(categorie.getId(), new BigDecimal("0.15"));
        Commande c2 = commanderEtPayer(o, 1);
        assertEquals(0, new BigDecimal("0.15").compareTo(ligne(c2).getTauxCommission()));

        connecter(admin);
        boutiqueService.modifierTaux(boutique.getId(), new BigDecimal("0.05"));
        Commande c3 = commanderEtPayer(o, 1);
        assertEquals(0, new BigDecimal("0.05").compareTo(ligne(c3).getTauxCommission()));
    }

    @Test
    void rg08_tauxDeLaCategorieParente() {
        connecter(admin);
        catalogueService.modifierTauxCategorie(categorie.getId(), new BigDecimal("0.12"));
        var sousCategorie = catalogueService.creerCategorie("Chemises", categorie.getId(), null);
        connecter(vendeur);
        Produit chemise = catalogueService.creerProduit("Chemise", null, null, sousCategorie.getId(), Map.of());
        Offre o = catalogueService.publierOffre(chemise.getId(), new BigDecimal("8000"), 5, 1, EtatOffre.NEUF);
        Commande cmd = commanderEtPayer(o, 1);
        assertEquals(0, new BigDecimal("0.12").compareTo(ligne(cmd).getTauxCommission()));
    }

    @Test
    void rg09_calculCommissionEtNet() {
        Offre o = publier(new BigDecimal("12500"), 10);
        Commande cmd = commanderEtPayer(o, 3);
        LigneCommande l = ligne(cmd);
        assertEquals(0, new BigDecimal("37500").compareTo(l.getSousTotal()));
        assertEquals(0, new BigDecimal("3750.00").compareTo(l.getCommission()));
        assertEquals(0, new BigDecimal("33750.00").compareTo(l.getMontantNet()));
    }

    @Test
    void rg10_confirmationIdempotente() {
        Offre o = publier(new BigDecimal("5000"), 10);
        Commande cmd = commanderEtPayer(o, 2);
        Paiement p = paiementService.paiements(cmd.getId()).get(0);
        assertFalse(paiementService.confirmer(p.getTransactionId(), StatutPaiement.REUSSI));
        assertFalse(paiementService.confirmer(p.getTransactionId(), StatutPaiement.REUSSI));
        assertEquals(8, offre(o.getId()).getStockPhysique());
        assertEquals(1, paiementService.paiements(cmd.getId()).size());
    }

    @Test
    void rg11_annulationCommandePayeeRembourse() {
        Offre o = publier(new BigDecimal("5000"), 10);
        Commande cmd = commanderEtPayer(o, 4);
        Commande annulee = commandeService.annuler(cmd.getId());
        assertEquals(StatutCommande.REMBOURSEE, annulee.getStatut());
        assertEquals(StatutPaiement.REMBOURSE, paiementService.paiements(cmd.getId()).get(0).getStatut());
        assertEquals(10, offre(o.getId()).getStockPhysique());
    }

    @Test
    void rg11_impossibleDAnnulerApresExpedition() {
        Offre o = publier(new BigDecimal("5000"), 10);
        Commande cmd = commanderEtPayer(o, 1);
        long sc = cmd.getSousCommandes().get(0).getId();
        connecter(vendeur);
        livraisonService.creerExpedition(sc);
        livraisonService.avancerSuivi(sc);
        connecter(client);
        assertThrows(DonneeInvalideException.class, () -> commandeService.annuler(cmd.getId()));
    }

    @Test
    void rg12_commandeLivreeQuandToutesLesSousCommandesLeSont() {
        Offre o1 = publier(new BigDecimal("5000"), 10);
        var v2 = compteService.inscrire("Vendeur 2", "v2@test.sn", "passer123", null);
        connecter(v2);
        var b2 = boutiqueService.demanderOuverture("Boutique 2", null, "Wave 770000002");
        connecter(admin);
        boutiqueService.valider(b2.getId());
        v2.setRole(sn.isep.marche.modele.Role.VENDEUR);
        connecter(v2);
        Offre o2 = catalogueService.publierOffre(produit.getId(), new BigDecimal("4500"), 5, 1, EtatOffre.NEUF);
        connecter(client);
        panierService.ajouter(o1.getId(), 1);
        panierService.ajouter(o2.getId(), 1);
        Commande cmd = paiementService.payer(commandeService.validerPanier(adresse.getId()).getId());

        SousCommande sc1 = cmd.getSousCommandes().stream().filter(s -> s.getBoutiqueId().equals(boutique.getId())).findFirst().orElseThrow();
        SousCommande sc2 = cmd.getSousCommandes().stream().filter(s -> !s.getBoutiqueId().equals(boutique.getId())).findFirst().orElseThrow();
        livrer(sc1.getId());
        assertEquals(StatutCommande.PAYEE, commandeService.detail(cmd.getId()).getStatut());
        connecter(v2);
        livraisonService.creerExpedition(sc2.getId());
        livraisonService.avancerSuivi(sc2.getId());
        livraisonService.avancerSuivi(sc2.getId());
        livraisonService.avancerSuivi(sc2.getId());
        connecter(client);
        assertEquals(StatutCommande.LIVREE, commandeService.detail(cmd.getId()).getStatut());
    }

    @Test
    void rg13_transitionsDeStatutOrdonnees() {
        SousCommande sc = new SousCommande();
        assertThrows(TransitionInvalideException.class, () -> sc.changerStatut(StatutSousCommande.EXPEDIEE));
        sc.changerStatut(StatutSousCommande.PAYEE);
        sc.changerStatut(StatutSousCommande.EN_PREPARATION);
        assertThrows(TransitionInvalideException.class, () -> sc.changerStatut(StatutSousCommande.LIVREE));
        sc.changerStatut(StatutSousCommande.EXPEDIEE);
        sc.changerStatut(StatutSousCommande.LIVREE);
        assertThrows(TransitionInvalideException.class, () -> sc.changerStatut(StatutSousCommande.PAYEE));
    }

    @Test
    void rg13_vendeurNePeutPasSauterUneEtape() {
        Offre o = publier(new BigDecimal("5000"), 10);
        Commande cmd = commanderEtPayer(o, 1);
        connecter(vendeur);
        assertThrows(TransitionInvalideException.class,
                () -> commandeService.changerStatutSousCommande(cmd.getSousCommandes().get(0).getId(), StatutSousCommande.LIVREE));
    }

    @Test
    void rg14_avisSeulementApresLivraisonEtUneFois() {
        Offre o = publier(new BigDecimal("5000"), 10);
        Commande cmd = commanderEtPayer(o, 1);
        long ligneId = ligne(cmd).getId();
        assertThrows(DonneeInvalideException.class, () -> avisService.laisserAvis(ligneId, 5, "Top"));
        livrer(cmd.getSousCommandes().get(0).getId());
        avisService.laisserAvis(ligneId, 4, "Bien reçu");
        assertThrows(DonneeInvalideException.class, () -> avisService.laisserAvis(ligneId, 5, "Encore"));
        assertEquals(4.0, offre(o.getId()).getNoteMoyenne(), 0.001);
    }

    @Test
    void ef26_suiviParEvenements() {
        Offre o = publier(new BigDecimal("5000"), 10);
        Commande cmd = commanderEtPayer(o, 1);
        livrer(cmd.getSousCommandes().get(0).getId());
        List<Expedition> suivi = livraisonService.suiviCommande(cmd.getId());
        assertEquals(1, suivi.size());
        assertEquals(4, suivi.get(0).getEvenements().size());
        assertEquals(StatutSuivi.LIVREE, suivi.get(0).dernierStatut());
    }

    @Test
    void ef23_releveVendeur() {
        Offre o = publier(new BigDecimal("10000"), 10);
        commanderEtPayer(o, 2);
        connecter(vendeur);
        Releve r = releveService.releveVendeur(LocalDate.now().minusDays(1), LocalDate.now());
        assertEquals(0, new BigDecimal("20000").compareTo(r.getChiffreAffaires()));
        assertEquals(0, new BigDecimal("2000.00").compareTo(r.getCommissions()));
        assertEquals(0, new BigDecimal("18000.00").compareTo(r.getNetAReverser()));
    }

    @Test
    void ef11_facettesAvecComptage() {
        publier(new BigDecimal("5000"), 10);
        connecter(vendeur);
        Produit bleu = catalogueService.creerProduit("Polo", "Polo coton", "Kaay", categorie.getId(), Map.of("couleur", "bleu"));
        catalogueService.publierOffre(bleu.getId(), new BigDecimal("6000"), 0, 1, EtatOffre.NEUF);
        Produit autre = catalogueService.creerProduit("Pantalon", "Toile", "Autre", categorie.getId(), Map.of("couleur", "rouge"));
        catalogueService.publierOffre(autre.getId(), new BigDecimal("15000"), 3, 1, EtatOffre.NEUF);
        Session.fermer();

        CritereRecherche critere = new CritereRecherche();
        PageRecherche page = rechercheService.rechercher(critere);
        assertEquals(3, page.getTotal());
        assertEquals(2, compte(page, "attr:couleur", "rouge"));
        assertEquals(1, compte(page, "attr:couleur", "bleu"));
        assertEquals(2, compte(page, "marque", "Kaay"));

        critere.getAttributs().put("couleur", Set.of("rouge"));
        page = rechercheService.rechercher(critere);
        assertEquals(2, page.getTotal());
        assertEquals(1, compte(page, "attr:couleur", "bleu"));
        assertEquals(1, compte(page, "marque", "Kaay"));

        critere.setDisponibleSeulement(true);
        critere.setPrixMax(new BigDecimal("10000"));
        page = rechercheService.rechercher(critere);
        assertEquals(1, page.getTotal());
        assertEquals("T-shirt", page.getResultats().get(0).getProduitNom());
    }

    @Test
    void ef09_rechercheTexte() {
        publier(new BigDecimal("5000"), 10);
        CritereRecherche critere = new CritereRecherche();
        critere.setTexte("coton");
        assertEquals(1, rechercheService.rechercher(critere).getTotal());
        critere.setTexte("inexistant");
        assertEquals(0, rechercheService.rechercher(critere).getTotal());
    }

    private int compte(PageRecherche page, String code, String valeur) {
        for (Facette f : page.getFacettes()) {
            if (f.getCode().equals(code)) {
                for (ValeurFacette v : f.getValeurs()) {
                    if (v.getValeur().equals(valeur)) {
                        return v.getNombre();
                    }
                }
            }
        }
        return 0;
    }

    private LigneCommande ligne(Commande cmd) {
        return cmd.getSousCommandes().get(0).getLignes().get(0);
    }
}
