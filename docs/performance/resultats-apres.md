# Campagne « apres »

- Date : 14/12/2026 21:49
- Threads : 100, durée : 300 s
- Cache : activé, pool de connexions : activé (40)
- Index d'optimisation : présents

| Opération | Nombre | Moyenne (ms) | p50 (ms) | p95 (ms) | p99 (ms) | Max (ms) | Erreurs | Refus métier | Taux d'erreur |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| RECHERCHE | 1347937 | 4.2 | 0.0 | 0.0 | 0.0 | 9319.0 | 0 | 0 | 0.00 % |
| FICHE | 384647 | 8.1 | 0.0 | 46.2 | 103.3 | 5778.3 | 0 | 0 | 0.00 % |
| COMMANDE | 19356 | 476.6 | 435.2 | 833.0 | 1146.3 | 12528.6 | 0 | 173629 | 0.00 % |

Débit : 6418.6 opérations/s — taux d'erreur global : 0.00 %

Survente (offres avec stock négatif) : 0 cas

Caches : Catégories : 1 entrée(s), 347/349 succès (99 %) ; Fiches produit : 302 entrée(s), 278835/384647 succès (72 %) ; Recherches et facettes : 290 entrée(s), 1347067/1347937 succès (100 %)

## Mesures ciblées

| Pagination (page 1001, tri nouveautés) | Moyenne (ms) |
|---|---:|
| LIMIT/OFFSET | 123.87 |
| Curseur (keyset, id < ?) | 1.47 |

| Obtention d'une connexion + requête simple | Moyenne (ms) |
|---|---:|
| Pool (BlockingQueue) | 0.09 |
| Nouvelle connexion à chaque requête | 1.29 |

| Recherche à facettes (même critère) | Moyenne (ms) |
|---|---:|
| Sans cache | 107.94 |
| Avec cache | 0.001 |
