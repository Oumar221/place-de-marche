package sn.isep.marche.perf;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import sn.isep.marche.dao.RechercheDaoJdbc;
import sn.isep.marche.modele.Categorie;
import sn.isep.marche.modele.Commande;
import sn.isep.marche.modele.CritereRecherche;
import sn.isep.marche.modele.MetierException;
import sn.isep.marche.modele.TriRecherche;
import sn.isep.marche.modele.Utilisateur;
import sn.isep.marche.service.Caches;
import sn.isep.marche.service.CatalogueService;
import sn.isep.marche.service.CommandeService;
import sn.isep.marche.service.PaiementService;
import sn.isep.marche.service.PanierService;
import sn.isep.marche.service.RechercheService;
import sn.isep.marche.service.Session;
import sn.isep.marche.service.Transaction;
import sn.isep.marche.util.BaseDeDonnees;
import sn.isep.marche.util.Cache;

public class InjecteurCharge {

    enum Operation { RECHERCHE, FICHE, COMMANDE }

    static class Mesures {
        final long[][] durees = new long[3][];
        final int[] nombres = new int[3];
        final int[] erreurs = new int[3];
        final int[] refus = new int[3];

        Mesures() {
            for (int i = 0; i < 3; i++) {
                durees[i] = new long[1024];
            }
        }

        void ajouter(Operation op, long nanos) {
            int i = op.ordinal();
            if (nombres[i] == durees[i].length) {
                durees[i] = Arrays.copyOf(durees[i], durees[i].length * 2);
            }
            durees[i][nombres[i]++] = nanos;
        }
    }

    private final RechercheService rechercheService = new RechercheService();
    private final CatalogueService catalogueService = new CatalogueService();
    private final PanierService panierService = new PanierService();
    private final CommandeService commandeService = new CommandeService();
    private final PaiementService paiementService = new PaiementService();

    private final List<CritereRecherche> criteres = new ArrayList<>();
    private final java.util.Map<String, Integer> causesErreurs = new java.util.concurrent.ConcurrentHashMap<>();
    private long[] produits;
    private long[] offres;
    private final List<Utilisateur> clients = new ArrayList<>();
    private final List<Long> adresses = new ArrayList<>();

    public static void main(String[] args) throws Exception {
        int threads = 100;
        int duree = 300;
        String libelle = "mesure";
        boolean micro = false;
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--threads" -> threads = Integer.parseInt(args[++i]);
                case "--duree" -> duree = Integer.parseInt(args[++i]);
                case "--libelle" -> libelle = args[++i];
                case "--sans-cache" -> Cache.activer(false);
                case "--sans-pool" -> BaseDeDonnees.activerPool(false);
                case "--micro" -> micro = true;
                default -> throw new IllegalArgumentException("Option inconnue : " + args[i]);
            }
        }
        InjecteurCharge injecteur = new InjecteurCharge();
        injecteur.preparer(threads);
        StringBuilder rapport = new StringBuilder();
        rapport.append("# Campagne « ").append(libelle).append(" »\n\n");
        rapport.append("- Date : ").append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))).append('\n');
        rapport.append("- Threads : ").append(threads).append(", durée : ").append(duree).append(" s\n");
        rapport.append("- Cache : ").append(Cache.estActif() ? "activé" : "désactivé")
                .append(", pool de connexions : ").append(BaseDeDonnees.poolActif() ? "activé (" + BaseDeDonnees.pool().getTaille() + ")" : "désactivé (1 connexion par requête)")
                .append('\n');
        rapport.append("- Index d'optimisation : ").append(injecteur.indexPresents() ? "présents" : "absents").append("\n\n");
        rapport.append(injecteur.lancer(threads, duree));
        if (micro) {
            rapport.append(injecteur.microMesures());
        }
        System.out.println(rapport);
        Path dossier = Path.of("docs", "performance");
        Files.createDirectories(dossier);
        Path fichier = dossier.resolve("resultats-" + libelle + ".md");
        Files.writeString(fichier, rapport.toString(), StandardCharsets.UTF_8);
        System.out.println("Résultats écrits dans " + fichier);
        BaseDeDonnees.fermer();
        System.exit(0);
    }

    void preparer(int threads) {
        produits = Transaction.lire(c -> ids(c, "SELECT id FROM produit"));
        offres = Transaction.lire(c -> ids(c, "SELECT id FROM offre WHERE active = TRUE"));
        Transaction.lire(c -> {
            String sql = "SELECT u.id, u.nom, u.email, a.id FROM utilisateur u JOIN adresse a ON a.utilisateur_id = u.id AND a.par_defaut = TRUE "
                    + "WHERE u.role = 'CLIENT' ORDER BY u.id LIMIT ?";
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setInt(1, threads);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Utilisateur u = new Utilisateur();
                        u.setId(rs.getLong(1));
                        u.setNom(rs.getString(2));
                        u.setEmail(rs.getString(3));
                        u.setRole(sn.isep.marche.modele.Role.CLIENT);
                        clients.add(u);
                        adresses.add(rs.getLong(4));
                    }
                }
            }
            return null;
        });
        if (clients.size() < threads) {
            throw new IllegalStateException("Il faut au moins " + threads + " clients avec une adresse (lancer Peuplement)");
        }
        for (Utilisateur u : clients) {
            Session.ouvrirPourThread(u);
            panierService.vider();
        }
        Session.fermer();
        genererCriteres();
        System.out.println("Préparation : " + produits.length + " produits, " + offres.length + " offres, " + criteres.size() + " critères");
    }

    private void genererCriteres() {
        Random r = new Random(7);
        List<Long> categories = new ArrayList<>();
        for (Categorie racine : catalogueService.arbreCategories()) {
            categories.add(racine.getId());
            for (Categorie enfant : racine.getEnfants()) {
                categories.add(enfant.getId());
            }
        }
        for (int i = 0; i < 300; i++) {
            CritereRecherche c = new CritereRecherche();
            c.setTaille(20);
            int type = r.nextInt(10);
            if (type < 3) {
                c.setTexte(Peuplement.TYPES[r.nextInt(Peuplement.TYPES.length)].toLowerCase());
            } else if (type < 7) {
                c.setCategorieId(categories.get(r.nextInt(categories.size())));
            } else {
                c.getMarques().add(Peuplement.MARQUES[r.nextInt(Peuplement.MARQUES.length)]);
            }
            if (r.nextInt(3) == 0) {
                c.setPrixMax(BigDecimal.valueOf(10000L * (1 + r.nextInt(10))));
            }
            if (r.nextInt(4) == 0) {
                c.getAttributs().put("couleur", Set.of(Peuplement.COULEURS[r.nextInt(Peuplement.COULEURS.length)]));
            }
            c.setDisponibleSeulement(r.nextInt(3) == 0);
            c.setTri(TriRecherche.values()[r.nextInt(TriRecherche.values().length)]);
            c.setPage(r.nextInt(4) == 0 ? 1 : 0);
            criteres.add(c);
        }
    }

    String lancer(int nombreThreads, int dureeSecondes) throws InterruptedException {
        Caches.toutVider();
        ExecutorService executeur = Executors.newFixedThreadPool(nombreThreads);
        long fin = System.nanoTime() + dureeSecondes * 1_000_000_000L;
        List<Mesures> toutes = new ArrayList<>();
        for (int t = 0; t < nombreThreads; t++) {
            Mesures m = new Mesures();
            toutes.add(m);
            Utilisateur client = clients.get(t);
            long adresse = adresses.get(t);
            long graine = t;
            executeur.submit(() -> boucle(m, client, adresse, new Random(graine), fin));
        }
        executeur.shutdown();
        executeur.awaitTermination(dureeSecondes + 120, TimeUnit.SECONDS);

        StringBuilder sb = new StringBuilder();
        sb.append("| Opération | Nombre | Moyenne (ms) | p50 (ms) | p95 (ms) | p99 (ms) | Max (ms) | Erreurs | Refus métier | Taux d'erreur |\n");
        sb.append("|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|\n");
        long totalOps = 0;
        long totalErreurs = 0;
        for (Operation op : Operation.values()) {
            int i = op.ordinal();
            int n = 0;
            int erreurs = 0;
            int refus = 0;
            for (Mesures m : toutes) {
                n += m.nombres[i];
                erreurs += m.erreurs[i];
                refus += m.refus[i];
            }
            long[] d = new long[n];
            int k = 0;
            for (Mesures m : toutes) {
                System.arraycopy(m.durees[i], 0, d, k, m.nombres[i]);
                k += m.nombres[i];
            }
            Arrays.sort(d);
            double somme = 0;
            for (long v : d) {
                somme += v;
            }
            int essais = n + erreurs + refus;
            totalOps += essais;
            totalErreurs += erreurs;
            sb.append(String.format("| %s | %d | %.1f | %.1f | %.1f | %.1f | %.1f | %d | %d | %.2f %% |%n",
                    op, n, n == 0 ? 0 : somme / n / 1e6, centile(d, 50), centile(d, 95), centile(d, 99),
                    n == 0 ? 0 : d[n - 1] / 1e6, erreurs, refus, essais == 0 ? 0 : 100.0 * erreurs / essais));
        }
        sb.append(String.format("%nDébit : %.1f opérations/s — taux d'erreur global : %.2f %%%n",
                totalOps / (double) dureeSecondes, totalOps == 0 ? 0 : 100.0 * totalErreurs / totalOps));
        sb.append("\nSurvente (offres avec stock négatif) : ").append(survente()).append(" cas\n");
        if (!causesErreurs.isEmpty()) {
            sb.append("\nCauses des erreurs :\n");
            causesErreurs.forEach((cause, n) -> sb.append("- ").append(n).append(" × ").append(cause).append('\n'));
        }
        sb.append("\nCaches : ").append(Caches.CATEGORIES.statistiques()).append(" ; ")
                .append(Caches.FICHES.statistiques()).append(" ; ").append(Caches.FACETTES.statistiques()).append('\n');
        return sb.toString();
    }

    private void boucle(Mesures m, Utilisateur client, long adresse, Random r, long fin) {
        Session.ouvrirPourThread(client);
        while (System.nanoTime() < fin) {
            int tirage = r.nextInt(100);
            Operation op = tirage < 70 ? Operation.RECHERCHE : tirage < 90 ? Operation.FICHE : Operation.COMMANDE;
            long debut = System.nanoTime();
            try {
                switch (op) {
                    case RECHERCHE -> rechercheService.rechercher(criteres.get(r.nextInt(criteres.size())));
                    case FICHE -> catalogueService.ficheProduit(produitPopulaire(r));
                    case COMMANDE -> commander(r, adresse);
                }
                m.ajouter(op, System.nanoTime() - debut);
            } catch (MetierException e) {
                m.refus[op.ordinal()]++;
                viderPanier();
            } catch (RuntimeException e) {
                m.erreurs[op.ordinal()]++;
                String cause = e.getClass().getSimpleName() + " : " + String.valueOf(e.getMessage());
                causesErreurs.merge(cause.length() > 140 ? cause.substring(0, 140) : cause, 1, Integer::sum);
                viderPanier();
            }
        }
        Session.fermer();
    }

    private long produitPopulaire(Random r) {
        if (r.nextInt(10) < 8) {
            return produits[r.nextInt(Math.min(2000, produits.length))];
        }
        return produits[r.nextInt(produits.length)];
    }

    private void commander(Random r, long adresse) {
        int lignes = 1 + r.nextInt(2);
        for (int i = 0; i < lignes; i++) {
            long offre = offres[r.nextInt(Math.min(500, offres.length))];
            try {
                panierService.ajouter(offre, 1);
            } catch (MetierException e) {
                if (i == lignes - 1 && panierService.contenu().isEmpty()) {
                    throw e;
                }
            }
        }
        Commande cmd = commandeService.validerPanier(adresse);
        paiementService.payer(cmd.getId());
    }

    private void viderPanier() {
        try {
            panierService.vider();
        } catch (RuntimeException ignoree) {
        }
    }

    String microMesures() {
        StringBuilder sb = new StringBuilder("\n## Mesures ciblées\n\n");
        RechercheDaoJdbc dao = new RechercheDaoJdbc();
        boolean cache = Cache.estActif();
        Cache.activer(false);
        int profondeur = Math.min(1000, offres.length / 20 - 1);
        CritereRecherche offset = new CritereRecherche();
        offset.setTri(TriRecherche.NOUVEAUTE);
        offset.setTaille(20);
        offset.setPage(profondeur);
        long apresId = Transaction.lire(c -> {
            try (PreparedStatement ps = c.prepareStatement("SELECT id FROM offre WHERE active = TRUE ORDER BY id DESC LIMIT 1 OFFSET ?")) {
                ps.setInt(1, profondeur * 20 - 1);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    return rs.getLong(1);
                }
            }
        });
        CritereRecherche curseur = new CritereRecherche();
        curseur.setTri(TriRecherche.NOUVEAUTE);
        curseur.setTaille(20);
        curseur.setApresId(apresId);
        double tOffset = moyenne(200, () -> Transaction.lire(c -> dao.rechercher(c, offset, List.of())));
        double tCurseur = moyenne(200, () -> Transaction.lire(c -> dao.rechercher(c, curseur, List.of())));
        sb.append("| Pagination (page ").append(profondeur + 1).append(", tri nouveautés) | Moyenne (ms) |\n|---|---:|\n");
        sb.append(String.format("| LIMIT/OFFSET | %.2f |%n| Curseur (keyset, id < ?) | %.2f |%n%n", tOffset, tCurseur));

        boolean pool = BaseDeDonnees.poolActif();
        BaseDeDonnees.activerPool(true);
        double avecPool = moyenne(500, () -> Transaction.lire(c -> c.isValid(1)));
        BaseDeDonnees.activerPool(false);
        double sansPool = moyenne(500, () -> Transaction.lire(c -> c.isValid(1)));
        BaseDeDonnees.activerPool(pool);
        sb.append("| Obtention d'une connexion + requête simple | Moyenne (ms) |\n|---|---:|\n");
        sb.append(String.format("| Pool (BlockingQueue) | %.2f |%n| Nouvelle connexion à chaque requête | %.2f |%n%n", avecPool, sansPool));

        Cache.activer(true);
        Caches.toutVider();
        CritereRecherche c = criteres.get(0);
        double sansCache = moyenne(50, () -> {
            Caches.FACETTES.vider();
            return rechercheService.rechercher(c);
        });
        rechercheService.rechercher(c);
        double avecCache = moyenne(200, () -> rechercheService.rechercher(c));
        Cache.activer(cache);
        sb.append("| Recherche à facettes (même critère) | Moyenne (ms) |\n|---|---:|\n");
        sb.append(String.format("| Sans cache | %.2f |%n| Avec cache | %.3f |%n", sansCache, avecCache));
        return sb.toString();
    }

    private double moyenne(int n, java.util.function.Supplier<?> action) {
        action.get();
        long debut = System.nanoTime();
        for (int i = 0; i < n; i++) {
            action.get();
        }
        return (System.nanoTime() - debut) / 1e6 / n;
    }

    private boolean indexPresents() {
        return Transaction.lire(c -> {
            try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema = DATABASE() AND index_name = 'idx_attribut'");
                 ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        });
    }

    private int survente() {
        return Transaction.lire(c -> {
            try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM offre WHERE stock_physique < 0 OR stock_reserve < 0 OR stock_reserve > stock_physique");
                 ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        });
    }

    private static double centile(long[] tries, int p) {
        if (tries.length == 0) {
            return 0;
        }
        int rang = (int) Math.ceil(p / 100.0 * tries.length) - 1;
        return tries[Math.max(0, Math.min(rang, tries.length - 1))] / 1e6;
    }

    private static long[] ids(Connection c, String sql) throws SQLException {
        List<Long> liste = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                liste.add(rs.getLong(1));
            }
        }
        long[] t = new long[liste.size()];
        for (int i = 0; i < t.length; i++) {
            t[i] = liste.get(i);
        }
        return t;
    }
}
