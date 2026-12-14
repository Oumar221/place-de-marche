# Rapport de performance

## 1. Protocole

- **Jeu de données** créé par `sn.isep.marche.perf.Peuplement` (JDBC, `addBatch()` / `executeBatch()`, environ 6 s) :
  50 vendeurs, 1 000 clients, 40 catégories, 20 000 produits, 40 000 attributs, 50 000 offres, 10 000 commandes (environ 20 000 sous-commandes et 20 000 lignes).
- **Injecteur** : `sn.isep.marche.perf.InjecteurCharge` appelle directement la couche service avec un `ExecutorService` de 100 threads pendant 5 minutes.
  Chaque thread joue un client connecté (`Session.ouvrirPourThread`).
  - 70 % de recherches à facettes, tirées parmi 300 critères réalistes (texte, catégorie, marque, prix maximum, couleur, disponibilité, tri, page 1 ou 2) ;
  - 20 % de consultations de fiche produit (80 % parmi les 2 000 produits les plus consultés) ;
  - 10 % de passages de commande (panier de 1 ou 2 offres, validation, puis paiement simulé).
- **Mesures** : `System.nanoTime()` autour de chaque appel. Le programme calcule lui-même la moyenne, p50, p95, p99, le maximum et le taux d'erreur.
  Une erreur est une exception technique. Un refus métier (stock insuffisant, par exemple) est compté à part.
- **Machine de mesure** : MySQL 8.0 et l'injecteur sur la même machine virtuelle (2 cœurs). Les valeurs absolues dépendent de la machine ; ce qui compte, c'est la comparaison.

Commandes pour reproduire :

```bash
mysql -u root -p < sql/schema.sql
mysql -u root -p < sql/data.sql
mvn -q exec:java -Dexec.mainClass=sn.isep.marche.perf.Peuplement

# Campagne « avant »
mysql -u root -p < sql/sans_index.sql
mvn -q exec:java -Dexec.mainClass=sn.isep.marche.perf.InjecteurCharge -Dexec.args="--libelle avant --sans-cache --sans-pool"

# Campagne « après » (base repeuplée, index présents)
mvn -q exec:java -Dexec.mainClass=sn.isep.marche.perf.InjecteurCharge -Dexec.args="--libelle apres --micro"
```

## 2. Résultats

### Campagne « avant » : aucun index d'optimisation, aucun cache, une connexion ouverte à chaque requête

| Opération | Nombre | Moyenne (ms) | p95 (ms) | p99 (ms) | Taux d'erreur |
|---|---:|---:|---:|---:|---:|
| Recherche à facettes | 4 423 | 6 718 | **13 472** | 17 272 | 0 % |
| Fiche produit | 1 306 | 57 | **136** | 578 | 0 % |
| Passage de commande | 640 | 688 | 1 021 | 1 948 | 0 % |

Débit : 21 opérations/s. Survente : 0 cas.

### Campagne « après » : index composites, cache, pool de 40 connexions, requêtes allégées

| Opération | Nombre | Moyenne (ms) | p95 (ms) | p99 (ms) | Taux d'erreur |
|---|---:|---:|---:|---:|---:|
| Recherche à facettes | 1 347 937 | 4,2 | **< 1** | < 1 | 0 % |
| Fiche produit | 384 647 | 8,1 | **46** | 103 | 0 % |
| Passage de commande | 19 356 | 477 | 833 | 1 146 | 0 % |

Débit : 6 419 opérations/s. Survente : 0 cas.
Cache des recherches : 100 % de succès ; fiches produit : 72 %.

### Comparaison avec les cibles

| Indicateur | Cible | Avant | Après |
|---|---|---:|---:|
| p95 recherche à facettes | < 500 ms | 13 472 ms ❌ | < 1 ms ✅ |
| p95 fiche produit | < 200 ms | 136 ms ✅ | 46 ms ✅ |
| Taux d'erreur | < 1 % | 0 % ✅ | 0 % ✅ |
| Survente | 0 | 0 ✅ | 0 ✅ |

**Remarque honnête sur les commandes.** Les commandes de l'injecteur portent sur les 500 premières offres.
Avec le débit de la campagne « après », leur stock s'épuise en quelques secondes. La plupart des tentatives suivantes
finissent donc en refus métier (« stock insuffisant ») et non en commande réussie. C'est le comportement attendu
(RG-03, RG-04, RG-07 : jamais de stock négatif), mais il gonfle le débit global. Les chiffres de recherche et de fiche
produit, eux, sont directement comparables.

### Mesures ciblées (campagne « après »)

| Optimisation | Sans | Avec |
|---|---:|---:|
| Pagination page 1 001 (tri nouveautés) : LIMIT/OFFSET → curseur `id < ?` | 123,9 ms | 1,5 ms |
| Obtenir une connexion + requête simple : nouvelle connexion → pool | 1,29 ms | 0,09 ms |
| Recherche à facettes, même critère : sans cache → avec cache | 107,9 ms | 0,001 ms |

## 3. Optimisations réalisées

1. **Pagination SQL** : toutes les listes sont en `LIMIT ? OFFSET ?` (50 lignes au plus).
   Pagination par curseur (keyset, `o.id < ?`) pour le tri « nouveautés » : à la page 1 001, elle est 80 fois plus rapide, car MySQL n'a plus à lire puis jeter 20 000 lignes.
2. **Index composites justifiés par EXPLAIN** (voir section 4) : `offre(produit_id, active, prix)`, `offre(active, prix)`,
   `offre(active, note_moyenne)`, `attribut_produit(nom, valeur, produit_id)`, `produit(marque)`. Plus l'index `FULLTEXT(nom, description)` pour la recherche texte.
3. **Requêtes allégées** : les comptages de facettes ne joignent plus que les tables utiles (offre + produit, plus catégorie ou boutique seulement pour leur facette).
   `COUNT(DISTINCT)` est remplacé par `COUNT(*)` (un seul attribut de même nom par produit).
   La note moyenne est stockée dans `offre.note_moyenne` (mise à jour à chaque avis) au lieu d'une sous-requête `AVG` par ligne.
4. **Suppression des N+1** : le détail d'une commande et la liste des sous-commandes d'un vendeur chargent toutes les lignes en **une** requête `IN (...)`,
   au lieu d'une requête par sous-commande.
5. **Écritures groupées** : peuplement et insertion des attributs produit par `addBatch()` / `executeBatch()`.
6. **Pool de connexions** écrit à la main (`ConnexionPool`, `ArrayBlockingQueue<Connection>`, taille dans `pool.taille`).
   Il s'active ou se désactive avec `pool.actif` pour la comparaison.
7. **Cache en mémoire** écrit à la main (`util.Cache` : `ConcurrentHashMap` + durée de vie), avec un seul chargement à la fois par clé, pour éviter que 100 threads recalculent la même chose.
8. **Rejeu des interblocages** : une transaction refusée par MySQL pour interblocage (`deadlock`, code 1213) est rejouée jusqu'à 3 fois.
   Pendant les essais, cela a fait passer le taux d'erreur des commandes de 0,3 % à 0 %.

### Stratégie d'invalidation du cache

| Cache | Contenu | Durée de vie | Invalidé quand… |
|---|---|---|---|
| `CATEGORIES` | arbre des catégories | 10 min | création d'une catégorie, changement de taux |
| `FICHES` | fiche produit + offres actives | `cache.duree.secondes` (120 s) | publication, prix, activation, stock ajusté, réservation, paiement, annulation ou expiration touchant une offre de ce produit |
| `FACETTES` | page de résultats + comptages de facettes, clé = tous les critères | 120 s | publication, prix, activation, nouvel avis, suspension d'une boutique, changement de catégorie |

Les réservations et ventes **ne vident pas** le cache de recherche : la colonne « disponible » d'un résultat peut donc avoir
jusqu'à 120 s de retard. C'est sans risque, car le stock est toujours revérifié au moment d'ajouter au panier (RG-04),
puis sous verrou au moment de commander (RG-07).

## 4. Analyse des plans EXPLAIN

Fichiers complets : `explain-avant.txt` et `explain-apres.txt` (requêtes dans `sql/explain.sql`).

| Requête | Avant | Après |
|---|---|---|
| Facette attributs filtrée par marque | `produit` en **ALL** (19 934 lignes), table temporaire | `produit` par `idx_produit_marque` (722 lignes), `attribut_produit` et `offre` en **index couvrant** (`Using index`) |
| Filtre couleur (`EXISTS` sur attribut) | `attribut_produit` en **ALL** (40 093 lignes) | `idx_attribut` en `LooseScan` (1 969 lignes), index couvrant |
| Facette marque | `offre` en **ALL** (49 920 lignes) | `offre` par `idx_offre_actif_prix` (`ref` sur `active`) |
| Filtre prix + tri par prix | `offre` en **ALL** + `filesort` | `offre` en **range** sur `idx_offre_actif_prix` (11 744 lignes), sans `filesort` |
| Offres d'un produit triées par prix (fiche) | `ref` sur `fk_offre_produit` + `filesort` | `ref` sur `idx_offre_produit (produit_id, active, prix)` sans `filesort` |
| Recherche texte | `fulltext` sur `ft_produit` | identique (l'index FULLTEXT est indispensable dans les deux cas) |

L'ordre des colonnes des index composites suit l'ordre des filtres : égalité d'abord (`produit_id`, `active`, `nom`, `valeur`),
puis intervalle ou tri (`prix`, `note_moyenne`). Les colonnes de jointure sont mises en dernier pour que l'index soit couvrant.

## 5. Conclusion

Sans optimisation, la recherche à facettes ne tient pas la charge : 7 requêtes d'agrégation sur 50 000 offres par recherche,
une nouvelle connexion à chaque fois, et des parcours complets de tables. Les index, l'allègement des jointures et surtout
le cache des comptages de facettes ramènent le p95 très en dessous de la cible de 500 ms. Les règles de stock restent
respectées sous 100 threads : aucune survente, aucune erreur.
