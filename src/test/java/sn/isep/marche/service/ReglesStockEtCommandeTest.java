package sn.isep.marche.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import sn.isep.marche.modele.Commande;
import sn.isep.marche.modele.DonneeInvalideException;
import sn.isep.marche.modele.EtatOffre;
import sn.isep.marche.modele.LigneCommande;
import sn.isep.marche.modele.MetierException;
import sn.isep.marche.modele.Offre;
import sn.isep.marche.modele.StatutCommande;
import sn.isep.marche.modele.StockInsuffisantException;
import sn.isep.marche.modele.TypeMouvement;
import sn.isep.marche.modele.Utilisateur;
import sn.isep.marche.util.MotDePasse;

class ReglesStockEtCommandeTest extends TestBase {

    @Test
    void rg01_boutiqueNonValideeNePeutPasPublier() {
        Utilisateur autre = compteService.inscrire("Autre", "autre@test.sn", "passer123", null);
        connecter(autre);
        boutiqueService.demanderOuverture("Boutique en attente", null, "OM 770000001");
        assertThrows(Exception.class, () -> catalogueService.publierOffre(produit.getId(), new BigDecimal("1000"), 5, 1, EtatOffre.NEUF));
    }

    @Test
    void rg01_suspensionDesactiveLesOffres() {
        Offre o = publier(new BigDecimal("5000"), 10);
        connecter(admin);
        boutiqueService.suspendre(boutique.getId());
        assertFalse(offre(o.getId()).isActive());
    }

    @Test
    void rg02_uneSeuleOffreParProduitEtEtat() {
        publier(new BigDecimal("5000"), 10);
        connecter(vendeur);
        assertThrows(DonneeInvalideException.class,
                () -> catalogueService.publierOffre(produit.getId(), new BigDecimal("4000"), 3, 1, EtatOffre.NEUF));
        Offre occasion = catalogueService.publierOffre(produit.getId(), new BigDecimal("2500"), 3, 1, EtatOffre.OCCASION);
        assertEquals(EtatOffre.OCCASION, occasion.getEtat());
    }

    @Test
    void rg03_stockDisponibleJamaisNegatif() {
        Offre o = publier(new BigDecimal("5000"), 5);
        panierService.ajouter(o.getId(), 4);
        commandeService.validerPanier(adresse.getId());
        Offre apres = offre(o.getId());
        assertEquals(1, apres.getStockDisponible());
        connecter(vendeur);
        assertThrows(DonneeInvalideException.class, () -> stockService.ajuster(o.getId(), TypeMouvement.SORTIE, 2, "casse"));
        stockService.ajuster(o.getId(), TypeMouvement.SORTIE, 1, "casse");
        assertEquals(0, offre(o.getId()).getStockDisponible());
    }

    @Test
    void rg04_quantitePanierLimiteeAuStock() {
        Offre o = publier(new BigDecimal("5000"), 3);
        assertThrows(StockInsuffisantException.class, () -> panierService.ajouter(o.getId(), 4));
        panierService.ajouter(o.getId(), 2);
        assertThrows(StockInsuffisantException.class, () -> panierService.ajouter(o.getId(), 2));
    }

    @Test
    void rg05_prixFigeDansLaCommande() {
        Offre o = publier(new BigDecimal("5000"), 5);
        panierService.ajouter(o.getId(), 2);
        Commande cmd = commandeService.validerPanier(adresse.getId());
        connecter(vendeur);
        catalogueService.modifierPrix(o.getId(), new BigDecimal("9000"));
        connecter(client);
        Commande relue = commandeService.detail(cmd.getId());
        LigneCommande ligne = relue.getSousCommandes().get(0).getLignes().get(0);
        assertEquals(0, new BigDecimal("5000").compareTo(ligne.getPrixUnitaire()));
        assertEquals(0, new BigDecimal("10000").compareTo(relue.getMontantTotal()));
    }

    @Test
    void rg06_commandeNonPayeeExpireApres15Minutes() {
        Offre o = publier(new BigDecimal("5000"), 5);
        panierService.ajouter(o.getId(), 3);
        Commande cmd = commandeService.validerPanier(adresse.getId());
        assertEquals(3, offre(o.getId()).getStockReserve());
        assertEquals(0, commandeService.expirerCommandes(LocalDateTime.now().plusMinutes(10)));
        assertEquals(1, commandeService.expirerCommandes(LocalDateTime.now().plusMinutes(16)));
        assertEquals(StatutCommande.EXPIREE, commandeService.detail(cmd.getId()).getStatut());
        assertEquals(0, offre(o.getId()).getStockReserve());
    }

    @Test
    void rg07_deuxClientsPourLaDerniereUnite() throws Exception {
        Offre o = publier(new BigDecimal("5000"), 1);
        int nombreClients = 10;
        List<Utilisateur> clients = new ArrayList<>();
        List<Long> adresses = new ArrayList<>();
        for (int i = 0; i < nombreClients; i++) {
            Utilisateur u = compteService.inscrire("Client " + i, "c" + i + "@test.sn", "passer123", null);
            connecter(u);
            adresses.add(compteService.ajouterAdresse("Maison", "Rue " + i, "Dakar", null, null, true).getId());
            panierService.ajouter(o.getId(), 1);
            clients.add(u);
        }
        Session.fermer();

        ExecutorService executeur = Executors.newFixedThreadPool(nombreClients);
        CountDownLatch depart = new CountDownLatch(1);
        AtomicInteger reussites = new AtomicInteger();
        AtomicInteger refus = new AtomicInteger();
        for (int i = 0; i < nombreClients; i++) {
            Utilisateur u = clients.get(i);
            long adresseId = adresses.get(i);
            executeur.submit(() -> {
                Session.ouvrirPourThread(u);
                try {
                    depart.await();
                    commandeService.validerPanier(adresseId);
                    reussites.incrementAndGet();
                } catch (MetierException e) {
                    refus.incrementAndGet();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    Session.fermer();
                }
            });
        }
        depart.countDown();
        executeur.shutdown();
        assertTrue(executeur.awaitTermination(30, TimeUnit.SECONDS));

        assertEquals(1, reussites.get());
        assertEquals(nombreClients - 1, refus.get());
        Offre apres = offre(o.getId());
        assertEquals(1, apres.getStockReserve());
        assertEquals(0, apres.getStockDisponible());
    }

    @Test
    void rg11_annulationLibereLeStock() {
        Offre o = publier(new BigDecimal("5000"), 5);
        panierService.ajouter(o.getId(), 2);
        Commande cmd = commandeService.validerPanier(adresse.getId());
        commandeService.annuler(cmd.getId());
        assertEquals(StatutCommande.ANNULEE, commandeService.detail(cmd.getId()).getStatut());
        assertEquals(5, offre(o.getId()).getStockDisponible());
    }

    @Test
    void rg15_motDePasseHacheAvecSel() {
        assertNotEquals("passer123", client.getMotDePasse());
        assertTrue(MotDePasse.verifier("passer123", client.getSel(), client.getMotDePasse()));
        assertFalse(MotDePasse.verifier("mauvais", client.getSel(), client.getMotDePasse()));
    }

    @Test
    void ef17_commandeDecoupeeParVendeur() {
        Offre o1 = publier(new BigDecimal("5000"), 5);
        Utilisateur v2 = compteService.inscrire("Vendeur 2", "v2@test.sn", "passer123", null);
        connecter(v2);
        var b2 = boutiqueService.demanderOuverture("Boutique 2", null, "Wave 770000002");
        connecter(admin);
        boutiqueService.valider(b2.getId());
        v2.setRole(sn.isep.marche.modele.Role.VENDEUR);
        connecter(v2);
        Offre o2 = catalogueService.publierOffre(produit.getId(), new BigDecimal("4500"), 5, 1, EtatOffre.NEUF);
        connecter(client);
        panierService.ajouter(o1.getId(), 1);
        panierService.ajouter(o2.getId(), 2);
        Commande cmd = commandeService.validerPanier(adresse.getId());
        assertEquals(2, cmd.getSousCommandes().size());
        assertEquals(0, new BigDecimal("14000").compareTo(cmd.getMontantTotal()));
        assertTrue(panierService.contenu().isEmpty());
    }
}
