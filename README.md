# Place de marché multi-vendeurs

Application de bureau Java (Swing) avec MySQL : plusieurs vendeurs, un panier commun, un seul paiement, une sous-commande par vendeur.

Projet ISEP Diamniadio — Département Informatique.

## Prérequis

- JDK 17 ou plus
- Maven 3.8 ou plus
- MySQL 8

## Base de données

```bash
mysql -u root -p < sql/schema.sql
mysql -u root -p < sql/data.sql
```

Les tests (`mvn test`) créent et vident automatiquement une base séparée `place_de_marche_test`.
Ils utilisent `src/test/resources/config.properties` (utilisateur `root`, mot de passe vide par défaut).
On peut passer d'autres identifiants : `mvn test -Ddb.utilisateur=moi -Ddb.motdepasse=secret`.

## Configuration

Modifier `src/main/resources/config.properties` (ou placer un `config.properties` à côté du JAR) :

```
db.url=jdbc:mysql://localhost:3306/place_de_marche
db.utilisateur=root
db.motdepasse=
```

### Paiement

Par défaut le paiement passe par un simulateur (`paiement.passerelle=simulee`).
Pour utiliser Stripe en mode test : `paiement.passerelle=stripe` et `stripe.cle=sk_test_...`.
Les appels se font avec `java.net.http.HttpClient` ; aucun paiement réel n'est possible.

Les notifications (e-mails, alertes de stock, suivi) sont écrites dans le fichier `marche.log`.

## Commandes Maven

```bash
mvn clean compile
mvn test
mvn package
mvn exec:java
```

## Comptes de test

Mot de passe pour tous les comptes : `passer123`

| Rôle | E-mail | Remarque |
|---|---|---|
| Administrateur | admin@marche.sn | |
| Vendeur | awa@marche.sn | boutique Kaay Mode |
| Vendeur | moussa@marche.sn | boutique Teranga Tech (taux propre 8 %) |
| Client | fatou@marche.sn | boutique Dakar Déco en attente de validation |
| Client | client@marche.sn | deux adresses |
| Client | ibrahima@marche.sn | |

## Scénario de démonstration

1. `fatou@marche.sn` : la boutique « Dakar Déco » est en attente.
2. `admin@marche.sn` : Boutiques → valider « Dakar Déco ».
3. `fatou@marche.sn` : Ma boutique → Actualiser mon compte → Mes offres → publier une offre.
4. `client@marche.sn` : Rechercher → ajouter des articles de plusieurs vendeurs → Mon panier → Valider → Mes commandes → Payer → Imprimer la facture.
5. `moussa@marche.sn` : Sous-commandes → Créer l'expédition → Bon de préparation / Étiquette → Expédier / suivi transporteur (jusqu'à LIVREE).
6. `client@marche.sn` : Suivi des colis → Donner un avis.
7. `moussa@marche.sn` : Relevé et commissions → Imprimer le relevé.

## Performance

```bash
mvn -q exec:java -Dexec.mainClass=sn.isep.marche.perf.Peuplement
mvn -q exec:java -Dexec.mainClass=sn.isep.marche.perf.InjecteurCharge -Dexec.args="--libelle apres --micro"
```

Options de l'injecteur : `--threads 100`, `--duree 300`, `--sans-cache`, `--sans-pool`, `--micro`.
Résultats et analyse : `docs/performance/`.

## Structure

```
src/main/java/sn/isep/marche
  modele   classes métier et énumérations
  dao      accès aux données (JDBC)
  service  règles de gestion et transactions
  ui       écrans Swing et impression
  util     configuration, pool de connexions, cache, hachage
  perf     peuplement de la base et injecteur de charge
sql/       scripts de création et de peuplement
docs/      diagrammes UML et rapports
```

## Documents

- Rapport : `docs/rapport/Rapport_Place_de_marche.pdf` (version modifiable : `.docx`, source : `rapport.md`)
- Support de soutenance : `docs/presentation/Presentation_Place_de_marche.pdf`
- Diagrammes : `docs/uml/` — captures d'écran : `docs/captures/` — performance : `docs/performance/`

## Répartition du travail

Projet réalisé seul (pas de binôme disponible) : conception, base de données, code, tests, mesures et rapport.

## Jalons

| Jalon | Contenu | Tag |
|---|---|---|
| J1 | Conception : UML, schéma MySQL, projet Maven | `J1` |
| J2 | Comptes, catalogue, stocks, panier, commandes | `J2` |
| J3 | Recherche, paiement, commissions, livraison, impression | `J3` |
| J4 | Performance | `J4` |
| J5 | Rapport et soutenance | `J5` |
