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
```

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
