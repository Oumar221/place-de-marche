package sn.isep.marche.ui;

import java.time.LocalDate;
import sn.isep.marche.modele.Adresse;
import sn.isep.marche.modele.Commande;
import sn.isep.marche.modele.Expedition;
import sn.isep.marche.modele.LigneCommande;
import sn.isep.marche.modele.LigneReleve;
import sn.isep.marche.modele.Releve;
import sn.isep.marche.modele.SousCommande;
import sn.isep.marche.util.Format;

public class Documents {

    private Documents() {
    }

    public static DocumentImprimable facture(Commande cmd, Adresse adresse) {
        DocumentImprimable d = new DocumentImprimable("FACTURE", "F-" + cmd.getId(), Format.date(cmd.getDateCreation()))
                .gauche("*Client", cmd.getClientNom(), adresse == null ? "" : adresse.getRue(),
                        adresse == null ? "" : adresse.getVille() + ", " + adresse.getPays())
                .droite("*Commande n° " + cmd.getId(), "Statut : " + cmd.getStatut(), "Vendeurs : " + cmd.getSousCommandes().size())
                .colonnes(new String[]{"Article", "Vendeur", "Qté", "Prix unitaire", "Total"},
                        new double[]{4, 2.5, 0.8, 1.8, 1.8}, new boolean[]{false, false, true, true, true});
        for (SousCommande sc : cmd.getSousCommandes()) {
            for (LigneCommande l : sc.getLignes()) {
                d.ligne(l.getProduitNom(), sc.getBoutiqueNom(), String.valueOf(l.getQuantite()),
                        Format.montant(l.getPrixUnitaire()), Format.montant(l.getSousTotal()));
            }
        }
        return d.total("*Total TTC", Format.montant(cmd.getMontantTotal()))
                .pied("Merci pour votre achat. Paiement encaissé par la plateforme pour le compte des vendeurs.");
    }

    public static DocumentImprimable bonPreparation(Commande cmd, Adresse adresse) {
        SousCommande sc = cmd.getSousCommandes().get(0);
        DocumentImprimable d = new DocumentImprimable("BON DE PRÉPARATION", "BP-" + sc.getId(), Format.date(LocalDate.now()))
                .gauche("*Vendeur", sc.getBoutiqueNom(), "Sous-commande n° " + sc.getId(), "Commande n° " + cmd.getId())
                .droite("*Livrer à", cmd.getClientNom(), adresse == null ? "" : adresse.getRue(),
                        adresse == null ? "" : adresse.getVille(), adresse == null || adresse.getTelephone() == null ? "" : "Tél. " + adresse.getTelephone())
                .colonnes(new String[]{"Article", "Quantité", "Préparé"}, new double[]{6, 1.5, 1.5}, new boolean[]{false, true, false});
        int total = 0;
        for (LigneCommande l : sc.getLignes()) {
            d.ligne(l.getProduitNom(), String.valueOf(l.getQuantite()), "[   ]");
            total += l.getQuantite();
        }
        return d.total("Nombre d'articles", String.valueOf(total))
                .pied("Vérifier chaque article avant de fermer le colis.");
    }

    public static DocumentImprimable etiquette(Commande cmd, Adresse adresse, Expedition e) {
        SousCommande sc = cmd.getSousCommandes().get(0);
        DocumentImprimable d = new DocumentImprimable(e.getTransporteur(), e.getNumeroSuivi(), Format.date(e.getDateCreation()))
                .etiquette()
                .gauche(sc.getBoutiqueNom(), "via Place de marché", "Sous-commande " + sc.getId())
                .droite(cmd.getClientNom(), adresse == null ? "" : adresse.getRue(), adresse == null ? "" : adresse.getVille(),
                        adresse == null ? "" : adresse.getPays(), adresse == null || adresse.getTelephone() == null ? "" : "Tél. " + adresse.getTelephone());
        int articles = 0;
        for (LigneCommande l : sc.getLignes()) {
            articles += l.getQuantite();
        }
        d.ligne("Contenu : " + articles + " article(s)", "Commande " + cmd.getId());
        return d;
    }

    public static DocumentImprimable releve(Releve r) {
        DocumentImprimable d = new DocumentImprimable("RELEVÉ VENDEUR", "R-" + r.getDebut().toString().replace("-", "") + "-" + r.getFin().toString().replace("-", ""),
                Format.date(LocalDate.now()))
                .gauche("*" + r.getBoutiqueNom(), "Reversement : " + r.getCoordonneesReversement())
                .droite("*Période", "du " + Format.date(r.getDebut()) + " au " + Format.date(r.getFin()), r.getLignes().size() + " ligne(s) vendue(s)")
                .colonnes(new String[]{"Date", "Cde", "Article", "Qté", "Brut", "Commission", "Net"},
                        new double[]{1.4, 0.8, 3.5, 0.7, 1.6, 1.6, 1.6}, new boolean[]{false, true, false, true, true, true, true});
        for (LigneReleve l : r.getLignes()) {
            d.ligne(Format.date(l.getDate()), String.valueOf(l.getCommandeId()), l.getProduitNom(), String.valueOf(l.getQuantite()),
                    Format.montant(l.getMontantBrut()), Format.montant(l.getCommission()), Format.montant(l.getMontantNet()));
        }
        return d.total("Chiffre d'affaires brut", Format.montant(r.getChiffreAffaires()))
                .total("Commissions plateforme", "- " + Format.montant(r.getCommissions()))
                .total("*Net à reverser", Format.montant(r.getNetAReverser()))
                .pied("Le montant net sera versé sur les coordonnées de reversement indiquées.");
    }
}
