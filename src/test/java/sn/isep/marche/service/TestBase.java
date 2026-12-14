package sn.isep.marche.service;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import sn.isep.marche.modele.Adresse;
import sn.isep.marche.modele.Boutique;
import sn.isep.marche.modele.Categorie;
import sn.isep.marche.modele.Commande;
import sn.isep.marche.modele.EtatOffre;
import sn.isep.marche.modele.Offre;
import sn.isep.marche.modele.Produit;
import sn.isep.marche.modele.Role;
import sn.isep.marche.modele.Utilisateur;
import sn.isep.marche.util.BaseDeDonnees;
import sn.isep.marche.util.Config;

public abstract class TestBase {

    protected final CompteService compteService = new CompteService();
    protected final BoutiqueService boutiqueService = new BoutiqueService();
    protected final CatalogueService catalogueService = new CatalogueService();
    protected final StockService stockService = new StockService();
    protected final PanierService panierService = new PanierService();
    protected final CommandeService commandeService = new CommandeService();
    protected final PaiementService paiementService = new PaiementService();
    protected final LivraisonService livraisonService = new LivraisonService();
    protected final AvisService avisService = new AvisService();
    protected final ReleveService releveService = new ReleveService();
    protected final RechercheService rechercheService = new RechercheService();
    protected PasserelleSimulee passerelle;
    protected TransporteurSimule transporteur;

    protected Utilisateur admin;
    protected Utilisateur vendeur;
    protected Utilisateur client;
    protected Boutique boutique;
    protected Categorie categorie;
    protected Produit produit;
    protected Adresse adresse;

    @BeforeEach
    void preparerBase() throws Exception {
        BaseDeDonnees.fermer();
        recreerSchema();
        Session.fermer();
        Caches.toutVider();
        passerelle = new PasserelleSimulee();
        transporteur = new TransporteurSimule("Transporteur test");
        Passerelles.utiliser(passerelle, transporteur);
        admin = compteService.creerCompte("Admin", "admin@test.sn", "passer123", null, Role.ADMIN);
        vendeur = compteService.inscrire("Vendeur", "vendeur@test.sn", "passer123", null);
        client = compteService.inscrire("Client", "client@test.sn", "passer123", null);

        connecter(vendeur);
        boutique = boutiqueService.demanderOuverture("Boutique Test", "desc", "Wave 770000000");
        connecter(admin);
        boutiqueService.valider(boutique.getId());
        vendeur.setRole(Role.VENDEUR);
        categorie = catalogueService.creerCategorie("Mode", null, null);
        produit = catalogueService.creerProduit("T-shirt", "Coton", "Kaay", categorie.getId(), Map.of("couleur", "rouge"));

        connecter(client);
        adresse = compteService.ajouterAdresse("Maison", "Rue 10", "Dakar", "Sénégal", null, true);
    }

    @AfterEach
    void nettoyer() {
        Session.fermer();
    }

    protected void connecter(Utilisateur u) {
        Session.fermer();
        Session.ouvrir(u);
    }

    protected Offre publier(BigDecimal prix, int stock) {
        connecter(vendeur);
        Offre o = catalogueService.publierOffre(produit.getId(), prix, stock, 2, EtatOffre.NEUF);
        connecter(client);
        return o;
    }

    protected Commande commanderEtPayer(Offre o, int quantite) {
        connecter(client);
        panierService.ajouter(o.getId(), quantite);
        Commande cmd = commandeService.validerPanier(adresse.getId());
        return paiementService.payer(cmd.getId());
    }

    protected void livrer(long sousCommandeId) {
        connecter(vendeur);
        livraisonService.creerExpedition(sousCommandeId);
        livraisonService.avancerSuivi(sousCommandeId);
        livraisonService.avancerSuivi(sousCommandeId);
        livraisonService.avancerSuivi(sousCommandeId);
        connecter(client);
    }

    protected Offre offre(long id) {
        return Transaction.lire(c -> new sn.isep.marche.dao.OffreDaoJdbc().trouverParId(c, id));
    }

    private void recreerSchema() throws Exception {
        String url = Config.get("db.url");
        String base = url.substring(url.lastIndexOf('/') + 1, url.contains("?") ? url.indexOf('?') : url.length());
        String serveur = url.substring(0, url.lastIndexOf('/') + 1) + (url.contains("?") ? url.substring(url.indexOf('?')) : "");
        String script = Files.readString(Path.of("sql", "schema.sql"), StandardCharsets.UTF_8).replace("place_de_marche", base);
        String mdp = Config.get("db.motdepasse") == null ? "" : Config.get("db.motdepasse");
        try (Connection c = DriverManager.getConnection(serveur, Config.get("db.utilisateur"), mdp);
             Statement st = c.createStatement()) {
            for (String requete : script.split(";\\s*\\n")) {
                if (!requete.isBlank()) {
                    st.execute(requete);
                }
            }
        }
    }
}
