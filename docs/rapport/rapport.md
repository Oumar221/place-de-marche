---
title: "Place de marché multi-vendeurs"
subtitle: "Application Java desktop (Swing) · JDBC · MySQL · Maven — Rapport de projet"
author: "Oumar Diallo — DBE, ISEP Amadou Trawaré de Diamniadio"
date: "Décembre 2026 — Enseignant : M. Abdoulaye Mbaye"
lang: fr
toc: true
toc-title: "Sommaire"
---

# 1. Introduction

## 1.1 Contexte

Au Sénégal comme ailleurs, beaucoup de petits commerçants et d'artisans n'ont ni le temps ni les moyens techniques d'ouvrir leur propre boutique en ligne. Une **place de marché mutualisée** leur offre une vitrine, un catalogue commun et un encaissement sécurisé : le client achète en une seule fois chez plusieurs vendeurs, la plateforme encaisse, prélève sa commission, puis chaque vendeur prépare et expédie sa part.

## 1.2 Problématique

Il faut gérer dans une même application :

- un **catalogue partagé**, où un même produit peut être vendu par plusieurs vendeurs, chacun avec son prix, son stock et son état (neuf ou occasion) ;
- une **commande unique découpée par vendeur**, payée en une seule fois ;
- des **stocks fiables** même quand plusieurs clients commandent en même temps la dernière unité ;
- le **calcul des commissions** selon une règle de priorité (vendeur, puis catégorie, puis taux par défaut) ;
- une **recherche à facettes** rapide sur plusieurs dizaines de milliers d'offres.

## 1.3 Objectifs

1. Concevoir le domaine métier : catalogue, panier, commandes, paiement, livraison.
2. Implémenter la recherche à facettes, la gestion des stocks par vendeur et le calcul des commissions.
3. Intégrer une passerelle de paiement en mode test et un suivi de livraison.
4. Mesurer la tenue en charge, puis optimiser (cache, pagination, requêtes, index, pool de connexions).

## 1.4 Choix techniques

| Élément | Choix |
|---|---|
| Langage | Java 17 (compilé en `release 17`), sans framework |
| Interface | Swing, impression `java.awt.print` avec aperçu |
| Accès aux données | JDBC, `PreparedStatement` uniquement, passage `ResultSet` → objet écrit à la main |
| Base | MySQL 8, scripts `schema.sql` et `data.sql` |
| Build | Maven (un seul `pom.xml`) : `mvn clean compile`, `mvn test`, `mvn package`, `mvn exec:java` |
| Tests | JUnit 5 (27 tests sur une base MySQL de test recréée à chaque test) |
| Dépendances | `mysql-connector-j` et `junit-jupiter` (test) uniquement |

Swing a été préféré à JavaFX : il est inclus dans le JDK, n'ajoute aucune dépendance et se lance simplement avec `mvn exec:java`.

# 2. Analyse

## 2.1 Acteurs

| Acteur | Type | Rôle |
|---|---|---|
| Visiteur | Humain | Recherche et consulte le catalogue sans compte |
| Client | Humain (spécialise Visiteur) | Panier, commande, paiement, suivi des colis, avis |
| Vendeur | Humain | Boutique, offres, stocks, expédition de ses sous-commandes, relevé |
| Administrateur | Humain | Modération des boutiques, catégories, taux de commission |
| Passerelle de paiement | Système externe | Encaisse en mode test, donne le statut d'une transaction |
| Transporteur | Système externe | Fournit les événements de suivi des colis |

## 2.2 Diagramme de cas d'utilisation

![Diagramme de cas d'utilisation (6 acteurs, 18 cas)](../uml/cas-utilisation.png){width=88%}

Le Client hérite des cas du Visiteur. « Payer la commande » est **inclus** dans « Passer une commande » : une commande qui n'est pas payée dans les 15 minutes expire.

## 2.3 Cas « Passer une commande »

| Rubrique | Description |
|---|---|
| Acteur principal | Client |
| Préconditions | Le client est connecté ; son panier contient au moins une offre ; il a au moins une adresse de livraison |
| Postconditions | Une commande `EN_ATTENTE` existe, découpée en une sous-commande par vendeur ; le stock des offres est **réservé** ; le panier est vidé |

**Scénario nominal**

1. Le client ouvre « Mon panier » : le système affiche les lignes (produit, vendeur, prix, quantité, sous-total) et le total.
2. Le client choisit l'adresse de livraison et clique sur « Valider la commande ».
3. Le système ouvre une transaction JDBC et, pour chaque ligne (dans l'ordre des identifiants d'offre), **verrouille** l'offre (`SELECT … FOR UPDATE`), vérifie le stock disponible et le réserve (RG-03, RG-07).
4. Le système fige le prix unitaire dans la ligne de commande (RG-05) et calcule la commission avec le taux applicable (RG-08, RG-09).
5. Le système regroupe les lignes par boutique, crée la commande, les sous-commandes et les lignes, vide le panier, puis valide la transaction.
6. Le système affiche le numéro de commande et rappelle le délai de paiement de 15 minutes. L'écran « Mes commandes » s'ouvre.

**Scénarios alternatifs**

- *3a. Stock insuffisant* (un autre client a pris la dernière unité) : la transaction est annulée (`rollback`), aucun stock n'est réservé, le message « Stock insuffisant pour … » s'affiche ; le panier est conservé.
- *3b. Offre désactivée* entre-temps (boutique suspendue) : annulation, message « L'offre … n'est plus disponible ».
- *2a. Aucune adresse* : le système redirige vers « Mes adresses ».
- *5a. Interblocage MySQL* entre deux commandes simultanées : la transaction est rejouée automatiquement (jusqu'à 3 fois) sans que le client le voie.
- *Extension.* Sans paiement après 15 minutes, une tâche planifiée passe la commande à `EXPIREE` et libère le stock réservé (RG-06).

## 2.4 Cas « Payer la commande »

| Rubrique | Description |
|---|---|
| Acteurs | Client (principal), Passerelle de paiement (secondaire) |
| Préconditions | Commande du client au statut `EN_ATTENTE`, créée il y a moins de 15 minutes |
| Postconditions | Paiement `REUSSI` ; commande et sous-commandes `PAYEE` ; stock physique **décrémenté** et réservation levée (EF-14) |

**Scénario nominal**

1. Dans « Mes commandes », le client sélectionne la commande et clique sur « Payer », puis confirme le montant.
2. Le système appelle la passerelle (`PasserellePaiement.payer`) et reçoit un identifiant de transaction.
3. Le système enregistre un paiement `INITIE`, puis **vérifie le statut** auprès de la passerelle (EF-21).
4. Dans une transaction, le système verrouille le paiement et la commande, décrémente le stock de chaque offre, trace un mouvement `SORTIE`, passe les sous-commandes et la commande à `PAYEE`, puis valide.
5. Les vendeurs sont notifiés (trace dans `marche.log`) et le client voit « Paiement accepté ».

**Scénarios alternatifs**

- *3a. Paiement refusé* : le paiement passe à `ECHOUE`, la commande reste `EN_ATTENTE` et le client peut réessayer tant que le délai n'est pas écoulé.
- *1a. Délai dépassé* : la commande est expirée, le stock libéré, et le message « Le délai de paiement de 15 minutes est dépassé » s'affiche.
- *4a. Confirmation reçue deux fois* (même identifiant de transaction) : le second traitement ne produit aucun effet (RG-10).
- *4b. Commande expirée ou annulée entre-temps* : le paiement est remboursé immédiatement et marqué `REMBOURSE`.

# 3. Conception

## 3.1 Diagramme de classes

![Diagramme de classes du domaine](../uml/classes.png){width=100%}

Points importants :

- **Produit / Offre / Boutique** : un produit (fiche commune) a plusieurs offres, une par boutique et par état. C'est ce qui permet à plusieurs vendeurs de vendre le même produit (EF-07).
- **Commande → SousCommande → LigneCommande** : une commande se découpe en une sous-commande par boutique (EF-17).
- **Compositions** (losange plein) : `Commande ◆— SousCommande ◆— LigneCommande`, `Produit ◆— AttributProduit`, `Offre ◆— MouvementStock`, `Expedition ◆— EvenementSuivi`, `Utilisateur ◆— Adresse` et `Utilisateur ◆— LignePanier`. La partie n'a pas de sens sans le tout et disparaît avec lui (suppression en cascade en base).
- **Agrégation** : `Categorie ◇— Categorie` (sous-catégories). Une sous-catégorie peut être rattachée ailleurs sans disparaître.
- **Associations simples** : `LigneCommande → Offre`, `SousCommande → Boutique`, `Commande → Adresse` (l'adresse existe indépendamment de la commande).
- **Énumérations** pour tous les statuts : `Role`, `StatutBoutique`, `EtatOffre`, `TypeMouvement`, `StatutCommande`, `StatutSousCommande`, `StatutPaiement`, `StatutSuivi`.
- **Méthodes métier** dans les classes : `Offre.reserver / liberer / decrementer / getStockDisponible`, `LigneCommande.calculerCommission`, `SousCommande.changerStatut` (s'appuie sur `StatutSousCommande.peutPasserA`), `Commande.calculerTotal / estExpiree / peutEtreAnnulee`.
- **Interfaces vers les systèmes externes** : `PasserellePaiement` (implémentations `PasserelleSimulee` et `PasserelleStripe`) et `Transporteur` (`TransporteurSimule`).

### Correspondance classes ↔ exigences ↔ règles

| Classe | Exigences | Règles |
|---|---|---|
| Utilisateur, Adresse | EF-01, EF-04, EF-29 | RG-15 |
| Boutique | EF-02, EF-03 | RG-01, RG-08 |
| Categorie | EF-05 | RG-08 |
| Produit, AttributProduit | EF-06, EF-09, EF-10, EF-11 | — |
| Offre | EF-07, EF-08, EF-13 à EF-15 | RG-01 à RG-04, RG-07 |
| MouvementStock | EF-13 | RG-03 |
| LignePanier | EF-16 | RG-04 |
| Commande | EF-17 à EF-19 | RG-06, RG-11, RG-12 |
| SousCommande | EF-17, EF-18, EF-25 | RG-12, RG-13 |
| LigneCommande | EF-22, EF-23 | RG-05, RG-09 |
| Paiement, PasserellePaiement | EF-20, EF-21, EF-24 | RG-10, RG-11 |
| Expedition, EvenementSuivi, Transporteur | EF-25 à EF-27 | RG-13 |
| Avis | EF-28 | RG-14 |
| Releve, LigneReleve | EF-23, EF-32 | RG-09 |
| CritereRecherche, Facette, PageRecherche | EF-09 à EF-12, EF-30 | — |

## 3.2 Modèle relationnel MySQL

![Modèle relationnel (17 tables)](../uml/relationnel.png){width=95%}

**Choix du passage objet → relationnel**

- **Énumérations** : colonnes `ENUM` MySQL (`role`, `statut`, `etat`, `type`). Côté Java, conversion avec `Enum.valueOf`.
- **Montants** : `DECIMAL(12,2)`, et `DECIMAL(5,4)` pour les taux. Côté Java, tous les calculs utilisent `BigDecimal` (RG-09).
- **Auto-association** : `categorie.parent_id` → `categorie.id` (arbre de catégories).
- **Plusieurs-à-plusieurs Produit ↔ Boutique** : réalisée par la table `offre`, qui porte les attributs de l'association (prix, stock, état). Contrainte `UNIQUE(boutique_id, produit_id, etat)` pour RG-02.
- **Compositions** : `ON DELETE CASCADE` (adresse, attributs, panier, sous-commandes, lignes, événements).
- **Contrôles** : `CHECK (stock_reserve <= stock_physique)`, `CHECK (note BETWEEN 1 AND 5)`. Unicité de `transaction_id` (RG-10) et de `ligne_commande_id` dans `avis` (RG-14).
- **Concurrence** : colonne `offre.version`, incrémentée à chaque mise à jour du stock (verrouillage optimiste), **en plus** du `SELECT … FOR UPDATE` (verrouillage pessimiste).
- **Index** : clés primaires et étrangères, `FULLTEXT(nom, description)` sur `produit`, et des index composites pour les filtres (section 6).

## 3.3 Architecture en couches

![Architecture en couches et packages](../uml/architecture.png){width=100%}

| Package | Contenu | Peut appeler |
|---|---|---|
| `ui` | 29 classes : fenêtre principale, un écran par fonctionnalité, dialogues, aperçu et documents imprimés | `service` |
| `service` | règles de gestion, transactions (`Transaction`), session et rôles (`Session`), caches, interfaces de paiement et de transport | `dao` |
| `dao` | une interface par entité (`OffreDao`…) et son implémentation (`OffreDaoJdbc`…) | JDBC |
| `modele` | POJO, énumérations, exceptions métier (`StockInsuffisantException`…) | — |
| `util` | `Config`, `ConnexionPool`, `BaseDeDonnees`, `Cache`, `MotDePasse` (PBKDF2), `Journal`, `Format` | — |
| `perf` | outils de mesure : `Peuplement`, `InjecteurCharge` | `service`, `dao` |

L'interface ne contient **aucune requête SQL ni règle métier**. Elle appelle les services dans un `SwingWorker` (classe `Tache`), pour que l'écran ne se fige jamais.

# 4. Réalisation

## 4.1 Transactions JDBC explicites

Toutes les écritures passent par `Transaction.executer`. Le travail reçoit la connexion et appelle plusieurs DAO dans la même transaction :

```java
public static <T> T executer(Travail<T> travail) {
    for (int essai = 1; ; essai++) {
        Connection c = BaseDeDonnees.connexion();
        try {
            c.setAutoCommit(false);
            T resultat = travail.executer(c);
            c.commit();
            return resultat;
        } catch (SQLException e) {
            annuler(c);                       // rollback
            if (!interblocage(e) || essai == ESSAIS_MAX) {
                throw new ErreurBaseException(e);
            }
        } catch (RuntimeException e) {        // exception métier
            annuler(c);
            throw e;
        } finally {
            remettre(c);
            BaseDeDonnees.liberer(c);
        }
        attendre(essai);
    }
}
```

Une exception métier (par exemple `StockInsuffisantException`) annule **toute** la transaction : on ne garde jamais une commande à moitié créée. Les interblocages MySQL (code 1213) sont rejoués, comme le recommande MySQL.

## 4.2 Gestion de la concurrence (RG-07)

Deux protections se complètent :

1. **Verrou pessimiste** : `SELECT … FROM offre WHERE id = ? FOR UPDATE`. Le second client attend que le premier ait validé, puis relit le stock à jour. Les offres sont toujours verrouillées dans l'ordre croissant des identifiants, pour limiter les interblocages.
2. **Verrou optimiste** : la mise à jour vérifie la version lue.

```java
String sql = "UPDATE offre SET stock_physique = ?, stock_reserve = ?, version = version + 1 "
           + "WHERE id = ? AND version = ?";
if (ps.executeUpdate() == 0) {
    throw new ConflitException("L'offre a été modifiée entre-temps, veuillez réessayer");
}
```

Le test `rg07_deuxClientsPourLaDerniereUnite` lance **10 clients en parallèle** sur une offre qui n'a qu'**une** unité : exactement 1 commande réussit, les 9 autres reçoivent « stock insuffisant », et le stock réservé vaut 1.

## 4.3 Pool de connexions et cache

- `ConnexionPool` : `ArrayBlockingQueue<Connection>` de taille paramétrable (`pool.taille`). `prendre()` attend au plus 30 s et remplace une connexion invalide ; `rendre()` la remet dans la file. Le pool peut être désactivé (`pool.actif=false`) pour la comparaison.
- `Cache<K,V>` : `ConcurrentHashMap` d'entrées avec date d'expiration. Un **seul chargement à la fois par clé** évite que 100 threads recalculent la même recherche. Trois caches : arbre des catégories, fiches produit, recherches avec comptages de facettes. La stratégie d'invalidation est détaillée en section 6.

## 4.4 Recherche à facettes

`RechercheDaoJdbc` construit dynamiquement une clause `WHERE` paramétrée : texte avec `MATCH … AGAINST` en mode booléen, catégorie et ses sous-catégories, bornes de prix, vendeurs, marques, attributs (`EXISTS` sur `attribut_produit`), disponibilité, note minimale.

Pour chaque facette, le comptage reprend **tous les filtres sauf celui de la facette elle-même**. Ainsi, cocher « Teranga Tech » laisse voir combien d'offres ont les autres vendeurs : c'est le comportement des sites marchands. Le tri (pertinence, prix croissant ou décroissant, nouveautés) et la pagination sont faits en SQL (`LIMIT/OFFSET`, au plus 50 lignes). Le tri « nouveautés » accepte aussi une pagination par curseur (`id < ?`).

## 4.5 Paiement, commissions et livraison

- **Paiement** : l'interface `PasserellePaiement` a deux implémentations. `PasserelleSimulee` est utilisée par défaut et dans les tests. `PasserelleStripe` appelle l'API de **Stripe en mode test** avec `java.net.http.HttpClient` (`payment_intents`, `refunds`) ; on l'active avec `paiement.passerelle=stripe` et une clé `sk_test_…`.
- **Commission (RG-08)** : taux de la boutique s'il existe, sinon taux de la catégorie (en remontant les catégories parentes), sinon taux par défaut de la plateforme (10 %, modifiable par l'administrateur).
- **Relevé vendeur (EF-23)** : chiffre d'affaires brut, commissions et net à reverser sur une période, calculés à partir des lignes de commande payées.
- **Livraison** : `TransporteurSimule` produit les événements PRÉPARÉE → EXPÉDIÉE → EN TRANSIT → LIVRÉE (ou ÉCHEC). Chaque événement fait avancer la sous-commande selon RG-13, et la commande passe à `LIVREE` quand toutes ses sous-commandes le sont (RG-12).

## 4.6 Sécurité

- Mots de passe hachés avec **PBKDF2WithHmacSHA256**, sel aléatoire de 16 octets et 65 536 itérations ; comparaison en temps constant.
- L'utilisateur connecté est gardé dans `Session`. Chaque méthode de service commence par `Session.exiger(Role…)`.
- Un vendeur n'accède qu'à ses propres offres, stocks et sous-commandes : chaque méthode vérifie que la boutique de l'objet est celle du vendeur connecté.
- Requêtes 100 % `PreparedStatement`, ressources fermées par `try-with-resources`.

## 4.7 Interface graphique

L'application a un menu latéral identique sur tous les écrans, dont le contenu dépend du rôle. Les actions fréquentes sont accessibles en 3 clics au plus. Les montants sont formatés « 12 500 FCFA » et les dates « jj/mm/aaaa ». Les tableaux sont triables (les montants et les dates sont triés comme des nombres et des dates, pas comme du texte).

![Recherche à facettes (visiteur) : filtres à gauche avec le nombre de résultats par valeur, résultats paginés](../captures/01-recherche-visiteur.png){width=92%}

![Espace client — « Mes commandes » : détail par vendeur ; paiement, suivi des colis, avis, facture et annulation](../captures/03-commandes.png){width=92%}

![Tableau de bord vendeur : sous-commandes à traiter, chiffre d'affaires du mois, offres sous le seuil d'alerte](../captures/04-tableau-vendeur.png){width=92%}

![Sous-commandes du vendeur : expédition, suivi transporteur, bon de préparation et étiquette](../captures/05-sous-commandes.png){width=92%}

![Gestion des stocks : mouvements historisés (entrée, sortie, ajustement, réservation, libération)](../captures/06-stocks.png){width=92%}

![Tableau de bord administrateur : boutiques à valider et commissions perçues](../captures/08-tableau-admin.png){width=92%}

![Arbre des catégories et taux de commission](../captures/10-categories.png){width=92%}

Les formulaires affichent les erreurs **sous le champ concerné**, en français. Toute action irréversible (annuler une commande, suspendre une boutique, payer) demande une confirmation.

## 4.8 Documents imprimés

`DocumentImprimable` (implémentation de `java.awt.print.Printable`) dessine les quatre documents : **facture client**, **bon de préparation**, **étiquette d'expédition** (avec code-barres du numéro de suivi) et **relevé vendeur**. Chaque document a l'en-tête de la plateforme, un numéro, une date, le tableau des lignes et les totaux. Les longs tableaux continuent sur plusieurs pages. `ApercuImpression` affiche l'aperçu page par page avant d'ouvrir la boîte d'impression du système : on peut choisir « Microsoft Print to PDF » ou CUPS-PDF.

![Aperçu avant impression de la facture](../captures/11-apercu-facture.png){width=80%}

![Aperçu du relevé vendeur sur une période](../captures/12-apercu-releve.png){width=80%}

# 5. Tests

## 5.1 Stratégie

- Tests JUnit 5 de la **couche service**, lancés par `mvn test`.
- Chaque test part d'une base MySQL **propre** : `place_de_marche_test` est recréée à partir de `sql/schema.sql` avant chaque test. Un jeu minimal est ensuite créé par les services eux-mêmes : un administrateur, un vendeur avec une boutique validée, un client avec une adresse, une catégorie et un produit.
- La passerelle de paiement et le transporteur sont remplacés par leurs **simulateurs**. Le simulateur de paiement peut refuser le paiement suivant, pour tester le scénario d'échec.

## 5.2 Couverture des règles de gestion

| Règle | Test(s) |
|---|---|
| RG-01 | `rg01_boutiqueNonValideeNePeutPasPublier`, `rg01_suspensionDesactiveLesOffres` |
| RG-02 | `rg02_uneSeuleOffreParProduitEtEtat` |
| RG-03 | `rg03_stockDisponibleJamaisNegatif` |
| RG-04 | `rg04_quantitePanierLimiteeAuStock` |
| RG-05 | `rg05_prixFigeDansLaCommande` |
| RG-06 | `rg06_commandeNonPayeeExpireApres15Minutes` |
| RG-07 | `rg07_deuxClientsPourLaDerniereUnite` (10 threads) |
| RG-08 | `rg08_tauxVendeurPuisCategoriePuisDefaut`, `rg08_tauxDeLaCategorieParente` |
| RG-09 | `rg09_calculCommissionEtNet` |
| RG-10 | `rg10_confirmationIdempotente` |
| RG-11 | `rg11_annulationLibereLeStock`, `rg11_annulationCommandePayeeRembourse`, `rg11_impossibleDAnnulerApresExpedition` |
| RG-12 | `rg12_commandeLivreeQuandToutesLesSousCommandesLeSont` |
| RG-13 | `rg13_transitionsDeStatutOrdonnees`, `rg13_vendeurNePeutPasSauterUneEtape` |
| RG-14 | `rg14_avisSeulementApresLivraisonEtUneFois` |
| RG-15 | `rg15_motDePasseHacheAvecSel` |

Tests d'exigences complémentaires : `ef09_rechercheTexte`, `ef11_facettesAvecComptage`, `ef14_paiementDecrementeLeStock`, `ef17_commandeDecoupeeParVendeur`, `ef20_paiementRefuseLaisseLaCommandeEnAttente`, `ef23_releveVendeur`, `ef26_suiviParEvenements`.

## 5.3 Résultats

**27 tests, 27 réussis, 0 échec** (environ 15 s). Chaque règle de gestion RG-01 à RG-15 est couverte par au moins un test, et la concurrence par un test multi-thread. Le rapport de couverture JaCoCo est produit dans `target/site/jacoco/` par `mvn test`.

# 6. Performance

## 6.1 Protocole

- **Peuplement** (`perf.Peuplement`, JDBC `executeBatch()`, environ 6 s) : 50 vendeurs, 1 000 clients, 40 catégories, 20 000 produits, 40 000 attributs, **50 000 offres**, **10 000 commandes**.
- **Injecteur** (`perf.InjecteurCharge`) : `ExecutorService` de **100 threads pendant 5 minutes**, qui appellent directement la couche service : **70 %** de recherches à facettes (300 critères réalistes), **20 %** de fiches produit, **10 %** de commandes (panier, validation, paiement).
- Temps mesurés avec `System.nanoTime()`. Le programme calcule lui-même la moyenne, p50, p95, p99 et le taux d'erreur, puis vérifie qu'aucune offre n'a un stock négatif.
- **Campagne « avant »** : sans index d'optimisation (`sql/sans_index.sql`), sans cache, avec une connexion ouverte à chaque requête.
- **Campagne « après »** : index composites, cache, pool de 40 connexions, requêtes de facettes allégées, N+1 supprimés.
- Mesures faites sur une machine virtuelle à 2 cœurs, MySQL sur la même machine.

## 6.2 Résultats

![Comparaison avant / après : temps de réponse p95 (échelle logarithmique) et débit](../performance/graphique-performance.png){width=100%}

| Indicateur | Cible | Avant | Après |
|---|---|---:|---:|
| p95 recherche à facettes | < 500 ms | 13 472 ms | **< 1 ms** |
| p95 fiche produit | < 200 ms | 136 ms | **46 ms** |
| p95 passage de commande | — | 1 021 ms | 833 ms |
| Taux d'erreur | < 1 % | 0 % | **0 %** |
| Survente | 0 | 0 | **0** |
| Débit | — | 21 op/s | 6 419 op/s |

Les quatre cibles sont atteintes après optimisation. Avant optimisation, la recherche à facettes est 27 fois au-dessus de la cible.

*Limite des mesures.* Les commandes de l'injecteur portent sur les 500 offres les plus demandées. Avec le débit de la campagne « après », leur stock s'épuise vite : la plupart des tentatives suivantes deviennent des refus métier (« stock insuffisant »), comptés à part des erreurs. Cela gonfle le débit global. Les chiffres de recherche et de fiche produit restent, eux, directement comparables.

**Mesures ciblées**

| Optimisation | Sans | Avec |
|---|---:|---:|
| Pagination page 1 001 : `LIMIT/OFFSET` → curseur `id < ?` | 123,9 ms | 1,5 ms |
| Connexion + requête simple : nouvelle connexion → pool | 1,29 ms | 0,09 ms |
| Recherche à facettes identique : sans cache → avec cache | 107,9 ms | 0,001 ms |

## 6.3 Optimisations et analyse EXPLAIN

| Requête | Plan avant | Plan après |
|---|---|---|
| Facette attributs filtrée par marque | `produit` **ALL** (19 934 lignes) + table temporaire | `idx_produit_marque` (722 lignes) ; `attribut_produit` et `offre` en index couvrant |
| Filtre couleur (`EXISTS`) | `attribut_produit` **ALL** (40 093 lignes) | `idx_attribut (nom, valeur, produit_id)` en `LooseScan` (1 969 lignes) |
| Filtre prix + tri par prix | `offre` **ALL** + `filesort` | **range** sur `idx_offre_actif_prix`, sans `filesort` |
| Offres d'un produit triées par prix | `ref` + `filesort` | `idx_offre_produit (produit_id, active, prix)`, sans `filesort` |
| Recherche texte | `fulltext` | `fulltext` (index obligatoire dans les deux cas) |

Autres optimisations :

- **Facettes** : les comptages ne joignent plus que `offre` et `produit`, plus `categorie` ou `boutique` uniquement pour leur facette. `COUNT(DISTINCT)` est remplacé par `COUNT(*)`. La note moyenne est stockée dans `offre` au lieu d'être recalculée par une sous-requête à chaque ligne.
- **N+1** : le détail d'une commande et la liste des sous-commandes d'un vendeur chargent toutes les lignes en une seule requête `IN (…)`.
- **Écritures groupées** : `addBatch()` / `executeBatch()` (peuplement et attributs des produits).
- **Stratégie d'invalidation du cache** : l'arbre des catégories est vidé à chaque modification de catégorie. Une fiche produit est invalidée dès qu'une de ses offres change (publication, prix, activation, stock, réservation, paiement, annulation). Les recherches sont vidées à chaque changement de catalogue (publication, prix, activation, avis, suspension de boutique). Les réservations ne vident pas le cache de recherche : la disponibilité affichée peut avoir 120 s de retard, sans risque, car le stock est revérifié au panier (RG-04) puis sous verrou à la commande (RG-07).

# 7. Bilan

## 7.1 Ce qui est livré

- Les **33 exigences** EF-01 à EF-33 et les **15 règles** RG-01 à RG-15 sont implémentées. Les règles sont testées (27 tests).
- Une application Swing complète pour les 4 rôles, avec les 4 documents imprimables et leur aperçu.
- Un programme de peuplement, un injecteur de charge et deux campagnes de mesure documentées : les cibles de performance sont atteintes.
- Un dépôt Git avec un tag par jalon (J1 à J5), un `README.md` et un dossier `docs/` (UML, performance, captures, rapport).

## 7.2 Difficultés rencontrées

- **Concurrence** : sous 100 threads, MySQL produisait quelques interblocages entre commandes simultanées (environ 0,3 % des commandes). Solution : ordre de verrouillage fixe, puis rejeu automatique des transactions interbloquées. Taux d'erreur ramené à 0 %.
- **Facettes** : sans cache, une recherche lance 7 agrégations sur 50 000 offres. Il a fallu combiner les index, l'allègement des jointures et un cache avec un seul chargement par clé, pour éviter que tous les threads recalculent la même chose en même temps.
- **Cohérence du cache** : il fallait choisir ce qui peut être un peu en retard (disponibilité affichée dans les résultats) et ce qui ne le peut pas (stock au moment de commander, toujours relu sous verrou).

## 7.3 Répartition du travail

Le projet a été réalisé **seul**, faute de binôme disponible. L'historique Git ne montre donc qu'un contributeur : modélisation, base de données, code, tests, mesures et rapport.

## 7.4 Améliorations possibles

- Mettre à jour les comptages de facettes de façon incrémentale au lieu de les recalculer à l'expiration du cache.
- Vérifier les paiements par webhook plutôt que par interrogation de la passerelle.
- Ajouter des images de produits et un module de messagerie client ↔ vendeur.
- Déploiement (bonus) : JAR exécutable produit par `mvn package` (maven-shade-plugin), base MySQL sur une machine distante avec un utilisateur aux droits limités, script de déploiement.

# Annexe — Commandes utiles

```bash
mysql -u root -p < sql/schema.sql
mysql -u root -p < sql/data.sql
mvn clean compile
mvn test -Ddb.motdepasse=MOT_DE_PASSE
mvn package
mvn exec:java
java -jar target/place-de-marche-1.0.jar
mvn -q exec:java -Dexec.mainClass=sn.isep.marche.perf.Peuplement
mvn -q exec:java -Dexec.mainClass=sn.isep.marche.perf.InjecteurCharge -Dexec.args="--libelle apres --micro"
```

Comptes de test (mot de passe `passer123`) : `admin@marche.sn`, `awa@marche.sn` et `moussa@marche.sn` (vendeurs), `fatou@marche.sn` (boutique en attente), `client@marche.sn`.
