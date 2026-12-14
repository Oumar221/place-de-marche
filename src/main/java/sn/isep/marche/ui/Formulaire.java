package sn.isep.marche.ui;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import sn.isep.marche.modele.DonneeInvalideException;

public class Formulaire {

    private final JPanel panneau = new JPanel(new GridBagLayout());
    private final Map<String, JLabel> erreurs = new LinkedHashMap<>();
    private final JLabel erreurGenerale = new JLabel(" ");
    private int ligne;

    public Formulaire() {
        panneau.setOpaque(false);
        erreurGenerale.setForeground(Theme.ERREUR);
        erreurGenerale.setFont(Theme.PETITE);
    }

    public Formulaire ajouter(String champ, String libelle, JComponent composant) {
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 4, 0, 8);
        g.anchor = GridBagConstraints.WEST;
        g.gridx = 0;
        g.gridy = ligne;
        panneau.add(new JLabel(libelle), g);

        g.gridx = 1;
        g.weightx = 1;
        g.fill = GridBagConstraints.HORIZONTAL;
        panneau.add(composant, g);

        JLabel erreur = new JLabel(" ");
        erreur.setForeground(Theme.ERREUR);
        erreur.setFont(Theme.PETITE);
        g.gridy = ligne + 1;
        g.insets = new Insets(0, 4, 2, 8);
        panneau.add(erreur, g);
        erreurs.put(champ, erreur);
        ligne += 2;
        return this;
    }

    public JPanel panneau() {
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.gridy = ligne;
        g.gridwidth = 2;
        g.anchor = GridBagConstraints.WEST;
        g.insets = new Insets(4, 4, 4, 4);
        panneau.add(erreurGenerale, g);
        ligne++;
        return panneau;
    }

    public void effacerErreurs() {
        for (JLabel l : erreurs.values()) {
            l.setText(" ");
        }
        erreurGenerale.setText(" ");
    }

    public void erreur(String champ, String message) {
        JLabel l = erreurs.get(champ);
        if (l != null) {
            l.setText(message);
        } else {
            erreurGenerale.setText(message);
        }
    }

    public boolean afficherErreur(DonneeInvalideException e) {
        if (e.getChamp() != null && erreurs.containsKey(e.getChamp())) {
            erreurs.get(e.getChamp()).setText(e.getMessage());
        } else {
            erreurGenerale.setText(e.getMessage());
        }
        return true;
    }
}
