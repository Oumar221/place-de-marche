package sn.isep.marche.perf;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import sn.isep.marche.util.Config;
import sn.isep.marche.util.MotDePasse;

public class Peuplement {

    static final String[] TYPES = {"Chemise", "Robe", "Pantalon", "Boubou", "Sandales", "Baskets", "Sac", "Montre",
            "Smartphone", "Tablette", "Écouteurs", "Chargeur", "Enceinte", "Télévision", "Ventilateur", "Climatiseur",
            "Marmite", "Théière", "Coussin", "Tapis", "Lampe", "Chaise", "Table", "Parfum", "Crème", "Savon",
            "Ballon", "Maillot", "Livre", "Cahier", "Stylo", "Riz", "Café", "Thé", "Jus", "Mangue"};
    static final String[] ADJECTIFS = {"classique", "moderne", "artisanal", "premium", "léger", "solide", "élégant",
            "pratique", "compact", "traditionnel", "sportif", "naturel", "brodé", "imprimé", "rechargeable", "pliable"};
    static final String[] MARQUES = {"Kaay", "Teranga", "Ndar", "Baobab", "Sahel", "Tecno", "Samsung", "Oraimo",
            "Itel", "Infinix", "Getzner", "Ngaye", "Sotiba", "Touba", "Lion", "Jaambar", "Thiossane", "Yaatal",
            "Diambar", "Xewel", "Sunu", "Jamm", "Nopi", "Dakar Style", "Keur", "Sopi", "Ndiaye & Fils", "Mbolo", "Lamp", "Xam"};
    static final String[] COULEURS = {"rouge", "bleu", "vert", "noir", "blanc", "jaune", "marron", "gris", "rose", "orange"};
    static final String[] TAILLES = {"xs", "s", "m", "l", "xl", "xxl"};
    static final String[] MATIERES = {"coton", "wax", "bazin", "cuir", "plastique", "métal", "bois", "verre"};
    static final String[][] CATEGORIES = {
            {"Mode", "Vêtements homme", "Vêtements femme", "Chaussures", "Accessoires mode"},
            {"Électronique", "Téléphones", "Audio", "Accessoires électroniques", "Télévisions"},
            {"Maison", "Cuisine", "Décoration", "Mobilier", "Électroménager"},
            {"Beauté", "Parfums", "Soins", "Hygiène", "Maquillage"},
            {"Sport", "Football", "Fitness", "Plein air", "Vêtements de sport"},
            {"Papeterie", "Livres", "Fournitures", "Bureau", "Scolaire"},
            {"Alimentation", "Épicerie", "Boissons", "Produits locaux", "Fruits"},
            {"Enfants", "Jouets", "Bébé", "Vêtements enfant", "École"}};

    private final Random hasard = new Random(42);
    private final Connection c;
    private final int nbVendeurs;
    private final int nbClients;
    private final int nbProduits;
    private final int nbOffres;
    private final int nbCommandes;

    public Peuplement(Connection c, int vendeurs, int clients, int produits, int offres, int commandes) {
        this.c = c;
        this.nbVendeurs = vendeurs;
        this.nbClients = clients;
        this.nbProduits = produits;
        this.nbOffres = offres;
        this.nbCommandes = commandes;
    }

    public static void main(String[] args) throws Exception {
        int vendeurs = args.length > 0 ? Integer.parseInt(args[0]) : 50;
        int produits = args.length > 1 ? Integer.parseInt(args[1]) : 20000;
        int offres = args.length > 2 ? Integer.parseInt(args[2]) : 50000;
        int commandes = args.length > 3 ? Integer.parseInt(args[3]) : 10000;
        String url = Config.get("db.url");
        url += (url.contains("?") ? "&" : "?") + "rewriteBatchedStatements=true";
        String mdp = Config.get("db.motdepasse") == null ? "" : Config.get("db.motdepasse");
        long debut = System.nanoTime();
        try (Connection c = DriverManager.getConnection(url, Config.get("db.utilisateur"), mdp)) {
            c.setAutoCommit(false);
            new Peuplement(c, vendeurs, 1000, produits, offres, commandes).executer();
        }
        System.out.printf("Peuplement terminé en %.1f s%n", (System.nanoTime() - debut) / 1e9);
    }

    public void executer() throws SQLException {
        long baseUtilisateur = max("utilisateur");
        long baseBoutique = max("boutique");
        long baseCategorie = max("categorie");
        long baseProduit = max("produit");
        long baseOffre = max("offre");
        long baseCommande = max("commande");
        long baseSousCommande = max("sous_commande");

        List<Long> feuilles = categories(baseCategorie);
        long[] vendeurs = utilisateurs(baseUtilisateur, nbVendeurs, "vendeur", "VENDEUR");
        long[] clients = utilisateurs(baseUtilisateur + nbVendeurs, nbClients, "client", "CLIENT");
        long[] adresses = adresses(clients);
        long[] boutiques = boutiques(baseBoutique, vendeurs);
        produits(baseProduit, feuilles);
        long[][] offres = offres(baseOffre, baseProduit, boutiques);
        commandes(baseCommande, baseSousCommande, clients, adresses, offres);
        try (Statement st = c.createStatement()) {
            st.execute("ANALYZE TABLE utilisateur, boutique, categorie, produit, attribut_produit, offre, commande, sous_commande, ligne_commande");
        }
        c.commit();
    }

    private List<Long> categories(long base) throws SQLException {
        List<Long> feuilles = new ArrayList<>();
        long id = base;
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO categorie (id, nom, parent_id, taux_commission) VALUES (?, ?, ?, ?)")) {
            for (String[] groupe : CATEGORIES) {
                long parent = ++id;
                ps.setLong(1, parent);
                ps.setString(2, groupe[0] + " (gén.)");
                ps.setNull(3, java.sql.Types.BIGINT);
                ps.setBigDecimal(4, hasard.nextBoolean() ? new BigDecimal("0.0" + (7 + hasard.nextInt(3))) : null);
                ps.addBatch();
                for (int i = 1; i < groupe.length; i++) {
                    ps.setLong(1, ++id);
                    ps.setString(2, groupe[i] + " (gén.)");
                    ps.setLong(3, parent);
                    ps.setBigDecimal(4, hasard.nextInt(4) == 0 ? new BigDecimal("0.12") : null);
                    ps.addBatch();
                    feuilles.add(id);
                }
            }
            ps.executeBatch();
        }
        c.commit();
        System.out.println("Catégories : " + (id - base));
        return feuilles;
    }

    private long[] utilisateurs(long base, int nombre, String prefixe, String role) throws SQLException {
        String sel = MotDePasse.genererSel();
        String hache = MotDePasse.hacher("passer123", sel);
        long[] ids = new long[nombre];
        String sql = "INSERT INTO utilisateur (id, nom, email, mot_de_passe, sel, telephone, role) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < nombre; i++) {
                ids[i] = base + i + 1;
                ps.setLong(1, ids[i]);
                ps.setString(2, Character.toUpperCase(prefixe.charAt(0)) + prefixe.substring(1) + " " + (i + 1));
                ps.setString(3, prefixe + (i + 1) + "@perf.sn");
                ps.setString(4, hache);
                ps.setString(5, sel);
                ps.setString(6, "77" + (1000000 + hasard.nextInt(8999999)));
                ps.setString(7, role);
                ps.addBatch();
            }
            ps.executeBatch();
        }
        c.commit();
        System.out.println("Utilisateurs " + role + " : " + nombre);
        return ids;
    }

    private long[] adresses(long[] clients) throws SQLException {
        long base = max("adresse");
        long[] ids = new long[clients.length];
        String sql = "INSERT INTO adresse (id, utilisateur_id, libelle, rue, ville, pays, par_defaut) VALUES (?, ?, 'Maison', ?, ?, 'Sénégal', TRUE)";
        String[] villes = {"Dakar", "Thiès", "Saint-Louis", "Rufisque", "Diamniadio", "Mbour", "Kaolack", "Ziguinchor"};
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < clients.length; i++) {
                ids[i] = base + i + 1;
                ps.setLong(1, ids[i]);
                ps.setLong(2, clients[i]);
                ps.setString(3, "Rue " + (1 + hasard.nextInt(200)));
                ps.setString(4, villes[hasard.nextInt(villes.length)]);
                ps.addBatch();
            }
            ps.executeBatch();
        }
        c.commit();
        return ids;
    }

    private long[] boutiques(long base, long[] vendeurs) throws SQLException {
        long[] ids = new long[vendeurs.length];
        String sql = "INSERT INTO boutique (id, vendeur_id, nom, description, coordonnees_reversement, statut, taux_commission) VALUES (?, ?, ?, ?, ?, 'VALIDEE', ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < vendeurs.length; i++) {
                ids[i] = base + i + 1;
                ps.setLong(1, ids[i]);
                ps.setLong(2, vendeurs[i]);
                ps.setString(3, "Boutique " + MARQUES[i % MARQUES.length] + " " + (i + 1));
                ps.setString(4, "Boutique générée pour les tests de charge");
                ps.setString(5, "Wave 77" + (1000000 + i));
                ps.setBigDecimal(6, i % 10 == 0 ? new BigDecimal("0.0800") : null);
                ps.addBatch();
            }
            ps.executeBatch();
        }
        c.commit();
        System.out.println("Boutiques : " + vendeurs.length);
        return ids;
    }

    private void produits(long base, List<Long> feuilles) throws SQLException {
        String sqlP = "INSERT INTO produit (id, nom, description, marque, categorie_id, date_creation) VALUES (?, ?, ?, ?, ?, ?)";
        String sqlA = "INSERT INTO attribut_produit (produit_id, nom, valeur) VALUES (?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sqlP); PreparedStatement pa = c.prepareStatement(sqlA)) {
            for (int i = 1; i <= nbProduits; i++) {
                long id = base + i;
                String type = TYPES[hasard.nextInt(TYPES.length)];
                String adjectif = ADJECTIFS[hasard.nextInt(ADJECTIFS.length)];
                String marque = MARQUES[hasard.nextInt(MARQUES.length)];
                ps.setLong(1, id);
                ps.setString(2, type + " " + adjectif + " " + marque + " " + i);
                ps.setString(3, type + " " + adjectif + " de qualité, idéal au quotidien. Référence " + i + ".");
                ps.setString(4, marque);
                ps.setLong(5, feuilles.get(hasard.nextInt(feuilles.size())));
                ps.setTimestamp(6, Timestamp.valueOf(LocalDateTime.now().minusDays(hasard.nextInt(365))));
                ps.addBatch();
                ajouterAttribut(pa, id, "couleur", COULEURS[hasard.nextInt(COULEURS.length)]);
                if (hasard.nextBoolean()) {
                    ajouterAttribut(pa, id, "taille", TAILLES[hasard.nextInt(TAILLES.length)]);
                } else {
                    ajouterAttribut(pa, id, "matiere", MATIERES[hasard.nextInt(MATIERES.length)]);
                }
                if (i % 1000 == 0) {
                    ps.executeBatch();
                    pa.executeBatch();
                    c.commit();
                }
            }
            ps.executeBatch();
            pa.executeBatch();
        }
        c.commit();
        System.out.println("Produits : " + nbProduits);
    }

    private void ajouterAttribut(PreparedStatement pa, long produit, String nom, String valeur) throws SQLException {
        pa.setLong(1, produit);
        pa.setString(2, nom);
        pa.setString(3, valeur);
        pa.addBatch();
    }

    private long[][] offres(long base, long baseProduit, long[] boutiques) throws SQLException {
        long[][] offres = new long[nbOffres][3];
        String sql = "INSERT INTO offre (id, produit_id, boutique_id, prix, stock_physique, stock_reserve, seuil_alerte, etat, active, note_moyenne, nb_avis, date_creation) "
                + "VALUES (?, ?, ?, ?, ?, 0, 5, ?, TRUE, ?, ?, ?)";
        String sqlM = "INSERT INTO mouvement_stock (offre_id, type, quantite, commentaire) VALUES (?, 'ENTREE', ?, 'Stock initial')";
        int n = 0;
        try (PreparedStatement ps = c.prepareStatement(sql); PreparedStatement pm = c.prepareStatement(sqlM)) {
            for (long produit = 1; produit <= nbProduits && n < nbOffres; produit++) {
                int parProduit = nbOffres / nbProduits + (produit <= nbOffres % nbProduits ? 1 : 0);
                Set<Integer> choisies = new LinkedHashSet<>();
                while (choisies.size() < Math.min(parProduit, boutiques.length)) {
                    choisies.add(hasard.nextInt(boutiques.length));
                }
                int prixBase = 1000 + hasard.nextInt(150) * 1000;
                for (int b : choisies) {
                    if (n >= nbOffres) {
                        break;
                    }
                    long id = base + n + 1;
                    int stock = hasard.nextInt(10) == 0 ? hasard.nextInt(3) : 5 + hasard.nextInt(100);
                    BigDecimal prix = BigDecimal.valueOf(prixBase * (0.85 + hasard.nextDouble() * 0.3)).setScale(0, RoundingMode.HALF_UP);
                    boolean note = hasard.nextInt(3) == 0;
                    ps.setLong(1, id);
                    ps.setLong(2, baseProduit + produit);
                    ps.setLong(3, boutiques[b]);
                    ps.setBigDecimal(4, prix);
                    ps.setInt(5, stock);
                    ps.setString(6, hasard.nextInt(10) == 0 ? "OCCASION" : "NEUF");
                    ps.setBigDecimal(7, note ? BigDecimal.valueOf(1 + hasard.nextDouble() * 4).setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO);
                    ps.setInt(8, note ? 1 + hasard.nextInt(30) : 0);
                    ps.setTimestamp(9, Timestamp.valueOf(LocalDateTime.now().minusDays(hasard.nextInt(300))));
                    ps.addBatch();
                    pm.setLong(1, id);
                    pm.setInt(2, stock);
                    pm.addBatch();
                    offres[n][0] = id;
                    offres[n][1] = boutiques[b];
                    offres[n][2] = prix.longValue();
                    n++;
                    if (n % 2000 == 0) {
                        ps.executeBatch();
                        pm.executeBatch();
                        c.commit();
                    }
                }
            }
            ps.executeBatch();
            pm.executeBatch();
        }
        c.commit();
        System.out.println("Offres : " + n);
        return offres;
    }

    private void commandes(long baseCommande, long baseSousCommande, long[] clients, long[] adresses, long[][] offres) throws SQLException {
        String sqlC = "INSERT INTO commande (id, client_id, adresse_id, statut, montant_total, date_creation) VALUES (?, ?, ?, ?, ?, ?)";
        String sqlS = "INSERT INTO sous_commande (id, commande_id, boutique_id, statut, montant) VALUES (?, ?, ?, ?, ?)";
        String sqlL = "INSERT INTO ligne_commande (sous_commande_id, offre_id, quantite, prix_unitaire, taux_commission, commission, montant_net) VALUES (?, ?, ?, ?, 0.1000, ?, ?)";
        String sqlP = "INSERT INTO paiement (commande_id, transaction_id, montant, statut, passerelle, date_paiement) VALUES (?, ?, ?, ?, 'SIMULEE', ?)";
        long sc = baseSousCommande;
        try (PreparedStatement pc = c.prepareStatement(sqlC); PreparedStatement psc = c.prepareStatement(sqlS);
             PreparedStatement pl = c.prepareStatement(sqlL); PreparedStatement pp = c.prepareStatement(sqlP)) {
            for (int i = 1; i <= nbCommandes; i++) {
                long id = baseCommande + i;
                int k = hasard.nextInt(clients.length);
                int tirage = hasard.nextInt(10);
                String statut = tirage < 6 ? "LIVREE" : tirage < 8 ? "PAYEE" : tirage < 9 ? "ANNULEE" : "EXPIREE";
                String statutSc = switch (statut) {
                    case "LIVREE" -> "LIVREE";
                    case "PAYEE" -> "PAYEE";
                    default -> "ANNULEE";
                };
                LocalDateTime date = LocalDateTime.now().minusDays(hasard.nextInt(180)).minusMinutes(hasard.nextInt(1440));
                int nbLignes = 1 + hasard.nextInt(3);
                java.util.Map<Long, List<long[]>> parBoutique = new java.util.LinkedHashMap<>();
                Set<Integer> dejaPrises = new LinkedHashSet<>();
                for (int j = 0; j < nbLignes; j++) {
                    int o = hasard.nextInt(offres.length);
                    if (dejaPrises.add(o)) {
                        parBoutique.computeIfAbsent(offres[o][1], b -> new ArrayList<>()).add(new long[]{offres[o][0], 1 + hasard.nextInt(3), offres[o][2]});
                    }
                }
                long total = 0;
                for (List<long[]> lignes : parBoutique.values()) {
                    for (long[] l : lignes) {
                        total += l[1] * l[2];
                    }
                }
                pc.setLong(1, id);
                pc.setLong(2, clients[k]);
                pc.setLong(3, adresses[k]);
                pc.setString(4, statut);
                pc.setBigDecimal(5, BigDecimal.valueOf(total));
                pc.setTimestamp(6, Timestamp.valueOf(date));
                pc.addBatch();
                for (java.util.Map.Entry<Long, List<long[]>> e : parBoutique.entrySet()) {
                    sc++;
                    long montant = 0;
                    for (long[] l : e.getValue()) {
                        long sousTotal = l[1] * l[2];
                        montant += sousTotal;
                        BigDecimal commission = BigDecimal.valueOf(sousTotal).multiply(new BigDecimal("0.10")).setScale(2, RoundingMode.HALF_UP);
                        pl.setLong(1, sc);
                        pl.setLong(2, l[0]);
                        pl.setInt(3, (int) l[1]);
                        pl.setBigDecimal(4, BigDecimal.valueOf(l[2]));
                        pl.setBigDecimal(5, commission);
                        pl.setBigDecimal(6, BigDecimal.valueOf(sousTotal).subtract(commission));
                        pl.addBatch();
                    }
                    psc.setLong(1, sc);
                    psc.setLong(2, id);
                    psc.setLong(3, e.getKey());
                    psc.setString(4, statutSc);
                    psc.setBigDecimal(5, BigDecimal.valueOf(montant));
                    psc.addBatch();
                }
                if (!"EXPIREE".equals(statut)) {
                    pp.setLong(1, id);
                    pp.setString(2, "PERF-" + id);
                    pp.setBigDecimal(3, BigDecimal.valueOf(total));
                    pp.setString(4, "ANNULEE".equals(statut) ? "REMBOURSE" : "REUSSI");
                    pp.setTimestamp(5, Timestamp.valueOf(date.plusMinutes(3)));
                    pp.addBatch();
                }
                if (i % 1000 == 0) {
                    pc.executeBatch();
                    psc.executeBatch();
                    pl.executeBatch();
                    pp.executeBatch();
                    c.commit();
                }
            }
            pc.executeBatch();
            psc.executeBatch();
            pl.executeBatch();
            pp.executeBatch();
        }
        c.commit();
        System.out.println("Commandes : " + nbCommandes + " (" + (sc - baseSousCommande) + " sous-commandes)");
    }

    private long max(String table) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT COALESCE(MAX(id), 0) FROM " + table);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getLong(1);
        }
    }
}
