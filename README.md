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

## Structure

```
src/main/java/sn/isep/marche
  modele   classes métier et énumérations
  dao      accès aux données (JDBC)
  service  règles de gestion et transactions
  ui       écrans Swing et impression
  util     configuration, pool de connexions, cache, hachage
sql/       scripts de création et de peuplement
docs/      diagrammes UML et rapports
```

## Jalons

| Jalon | Contenu | Tag |
|---|---|---|
| J1 | Conception : UML, schéma MySQL, projet Maven | `J1` |
| J2 | Comptes, catalogue, stocks, panier, commandes | `J2` |
| J3 | Recherche, paiement, commissions, livraison, impression | `J3` |
| J4 | Performance | `J4` |
| J5 | Rapport et soutenance | `J5` |
