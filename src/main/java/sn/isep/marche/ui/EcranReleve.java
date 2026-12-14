package sn.isep.marche.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import sn.isep.marche.modele.LigneReleve;
import sn.isep.marche.modele.Releve;
import sn.isep.marche.service.ReleveService;
import sn.isep.marche.util.Format;

public class EcranReleve extends Ecran {

    private static final DateTimeFormatter JJ_MM_AAAA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ReleveService releveService = new ReleveService();
    private final Tableau<LigneReleve> tableau = new Tableau<>(
            new String[]{"Date", "Commande", "Article", "Qté", "Brut", "Commission", "Net"},
            l -> new DateAffichee(l.getDate()), LigneReleve::getCommandeId, LigneReleve::getProduitNom, LigneReleve::getQuantite,
            l -> new Montant(l.getMontantBrut()), l -> new Montant(l.getCommission()), l -> new Montant(l.getMontantNet()));
    private final JTextField debut = new JTextField(Format.date(LocalDate.now().withDayOfMonth(1)), 9);
    private final JTextField fin = new JTextField(Format.date(LocalDate.now()), 9);
    private final JLabel totaux = new JLabel(" ");
    private final JLabel erreur = new JLabel(" ");
    private Releve courant;

    public EcranReleve(FenetrePrincipale fenetre) {
        super(fenetre, "Relevé des ventes et commissions");
        JButton afficher = Theme.bouton("Afficher");
        JButton imprimer = Theme.boutonSecondaire("Imprimer le relevé");
        JPanel haut = new JPanel(new FlowLayout(FlowLayout.LEFT));
        haut.setOpaque(false);
        haut.add(new JLabel("Du (jj/mm/aaaa) :"));
        haut.add(debut);
        haut.add(new JLabel("au :"));
        haut.add(fin);
        haut.add(afficher);
        haut.add(imprimer);
        erreur.setForeground(Theme.ERREUR);
        haut.add(erreur);
        totaux.setFont(Theme.POLICE_GRAS);

        JPanel centre = new JPanel(new BorderLayout(0, 8));
        centre.setOpaque(false);
        centre.add(haut, BorderLayout.NORTH);
        centre.add(tableau.defilement(), BorderLayout.CENTER);
        centre.add(totaux, BorderLayout.SOUTH);
        add(centre, BorderLayout.CENTER);

        afficher.addActionListener(e -> rafraichir());
        imprimer.addActionListener(e -> {
            if (courant == null) {
                Messages.info(this, "Affichez d'abord un relevé");
                return;
            }
            ApercuImpression.afficher(this, Documents.releve(courant));
        });
    }

    @Override
    public void rafraichir() {
        erreur.setText(" ");
        LocalDate d;
        LocalDate f;
        try {
            d = LocalDate.parse(debut.getText().trim(), JJ_MM_AAAA);
            f = LocalDate.parse(fin.getText().trim(), JJ_MM_AAAA);
        } catch (DateTimeParseException e) {
            erreur.setText("Dates au format jj/mm/aaaa");
            return;
        }
        Tache.lancer(this, () -> releveService.releveVendeur(d, f), r -> {
            courant = r;
            tableau.remplir(r.getLignes());
            totaux.setText("Chiffre d'affaires : " + Format.montant(r.getChiffreAffaires())
                    + "     Commissions : " + Format.montant(r.getCommissions())
                    + "     Net à reverser : " + Format.montant(r.getNetAReverser()));
        });
    }
}
